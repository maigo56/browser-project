package com.brokendream.uniappxpack

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.URLUtil
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var rootView: FrameLayout
    private lateinit var tabContainer: FrameLayout
    private lateinit var uiWebView: WebView

    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private val topBarHeightDp = 50
    private val bottomDockHeightDp = 56

    private val logBuffer = java.util.concurrent.CopyOnWriteArrayList<String>()
    private val logTimeFmt = java.text.SimpleDateFormat("HH:mm:ss.SSS", java.util.Locale.US)
    private fun bLog(msg: String) {
        try { Log.d("BrowserBridge", msg) } catch (e: Exception) {}
        try {
            val t = logTimeFmt.format(java.util.Date())
            logBuffer.add(t + " " + msg)
            while (logBuffer.size > 500) logBuffer.removeAt(0)
        } catch (e: Exception) {}
    }
    private val ttsBarHeightDp = 36

    private class Tab(val id: Int, var title: String, var url: String, val webView: WebView) {
        var pendingUrl: String = ""
    }

    private val tabs = mutableListOf<Tab>()
    private var activeTabId: Int = -1
    private var nextTabId: Int = 1
    private val MAX_CLOSED_TABS = 10
    private var nextBookmarkId = 1
    private var nextFolderId = 1

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var ttsRate: Float = 1.0f
    private var lastUtteranceSource: WebView? = null
    @Volatile private var uiOverlayActive = false
    @Volatile private var ttsBarActive = false

    private val prefs by lazy { getSharedPreferences("browser", MODE_PRIVATE) }
    private var pendingFloatStart = false
    private val pendingDownloads = java.util.concurrent.ConcurrentHashMap<Long, String>()

    private val downloadReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != DownloadManager.ACTION_DOWNLOAD_COMPLETE) return
            val id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
            val name = pendingDownloads.remove(id) ?: return
            val nameJson = JSONObject.quote(name)
            evalUi("window.__androidDownloadDone && window.__androidDownloadDone($nameJson);")
        }
    }

    private fun getActiveTab(): Tab? = tabs.find { it.id == activeTabId }
    private fun getActiveWebView(): WebView? = getActiveTab()?.webView
    private fun findTabByWebView(wv: WebView): Tab? = tabs.find { it.webView == wv }

    @SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        rootView = FrameLayout(this)

        tabContainer = FrameLayout(this)
        val containerParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        )
        containerParams.topMargin = dp(topBarHeightDp)
        containerParams.bottomMargin = dp(bottomDockHeightDp)
        rootView.addView(tabContainer, containerParams)

        uiWebView = WebView(this)
        val us: WebSettings = uiWebView.settings
        us.javaScriptEnabled = true
        us.domStorageEnabled = true
        us.allowFileAccess = true
        us.allowContentAccess = true
        uiWebView.setBackgroundColor(Color.TRANSPARENT)
        uiWebView.setLayerType(View.LAYER_TYPE_SOFTWARE, null)
        uiWebView.addJavascriptInterface(AndroidBridge(), "AndroidBridge")
        uiWebView.webChromeClient = object : WebChromeClient() {
            override fun onConsoleMessage(msg: ConsoleMessage): Boolean {
                bLog("[ui] " + msg.message())
                return true
            }
        }
        uiWebView.webViewClient = WebViewClient()
        uiWebView.loadUrl("file:///android_asset/shared/ui/index.html")

        rootView.addView(uiWebView, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ))

        setContentView(rootView)

        uiWebView.setOnTouchListener { v, event ->
            if (uiOverlayActive) {
                v.onTouchEvent(event)
                return@setOnTouchListener true
            }
            val topPx = dp(topBarHeightDp).toFloat()
            val dockPx = dp(bottomDockHeightDp).toFloat()
            val ttsBarPx = if (ttsBarActive) dp(ttsBarHeightDp).toFloat() else 0f
            val y = event.y
            val h = v.height.toFloat()
            if (y <= topPx || y >= h - dockPx - ttsBarPx) {
                v.onTouchEvent(event)
                true
            } else {
                val wv = getActiveWebView()
                if (wv != null) {
                    val forwarded = MotionEvent.obtain(event)
                    forwarded.offsetLocation(0f, -topPx)
                    wv.dispatchTouchEvent(forwarded)
                    forwarded.recycle()
                }
                true
            }
        }

        try {
            val filter = IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(downloadReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                registerReceiver(downloadReceiver, filter)
            }
        } catch (e: Exception) {
            Log.e("BrowserBridge", "register download receiver failed", e)
        }

        val savedTabs = loadTabsState()
        if (savedTabs != null) {
            val nId = savedTabs.optInt("nextTabId", 0)
            if (nId > 0) nextTabId = nId
            val arr = savedTabs.getJSONArray("tabs")
            for (i in 0 until arr.length()) {
                val e = arr.getJSONObject(i)
                val eid = e.optInt("id", 0)
                createTab(e.optString("url", ""), deferLoad = true, initialTitle = e.optString("title", ""), explicitId = eid)
            }
            val idx = savedTabs.optInt("activeIndex", 0)
            if (idx >= 0 && idx < tabs.size) switchTab(tabs[idx].id)
        } else {
            createTab("")
        }
        initTts(null)
        startPeriodicSync()
        setupWebdavUploaders()

        try {
            val lanCfg = readLanConfig()
            if (lanCfg.optBoolean("serverAutoStart", false)) {
                val port = lanCfg.optInt("serverPort", 18080)
                Thread {
                    val r = lanStartServerSync(port)
                    if (!r.optBoolean("ok", false)) Log.w("BrowserBridge", "[lan auto-start] failed: " + r.optString("error", ""))
                }.start()
            }
        } catch (e: Exception) {}
    }

    @SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
    private fun createWebView(): WebView {
        val wv = WebView(this)
        val cs = wv.settings
        cs.javaScriptEnabled = true
        cs.domStorageEnabled = true
        cs.useWideViewPort = true
        cs.loadWithOverviewMode = true
        cs.setSupportZoom(false)
        cs.builtInZoomControls = false
        cs.allowFileAccess = true
        cs.allowContentAccess = true
        cs.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        wv.setBackgroundColor(Color.WHITE)
        wv.addJavascriptInterface(TtsBridge(wv), "TtsBridge")

        wv.webChromeClient = object : WebChromeClient() {
            override fun onReceivedTitle(view: WebView, title: String?) {
                super.onReceivedTitle(view, title)
                val tab = findTabByWebView(view) ?: return
                if (tab.pendingUrl.isNotBlank()) return
                tab.title = title ?: ""
                if (view == getActiveWebView()) pushPageInfo(view)
                notifyTabs()
                val u = view.url
                if (!u.isNullOrBlank() && !title.isNullOrBlank()) updateLastHistoryTitle(u, title)
            }
            override fun onConsoleMessage(msg: ConsoleMessage): Boolean {
                bLog("[content] " + msg.message())
                return true
            }
        }
        wv.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                val tab = findTabByWebView(view) ?: return
                if (tab.pendingUrl.isBlank() && !url.isNullOrBlank()) tab.url = url
                if (view == getActiveWebView()) {
                    pushNavState(view)
                    pushPageInfo(view)
                    view.evaluateJavascript("window.__ttsStop && window.__ttsStop();", null)
                }
                notifyTabs()
            }
            override fun onPageFinished(view: WebView, url: String?) {
                super.onPageFinished(view, url)
                val tab = findTabByWebView(view) ?: return
                if (tab.pendingUrl.isBlank() && !url.isNullOrBlank()) tab.url = url
                if (view == getActiveWebView()) {
                    pushNavState(view)
                    pushPageInfo(view)
                }
                injectTtsScript(view)
                notifyTabs()
            }
            override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
                super.doUpdateVisitedHistory(view, url, isReload)
                val tab = findTabByWebView(view) ?: return
                if (tab.pendingUrl.isBlank() && !url.isNullOrBlank()) tab.url = url
                if (view == getActiveWebView()) {
                    pushNavState(view)
                    pushPageInfo(view)
                }
                if (!isReload) recordVisit(url, view.title)
                notifyTabs()
                saveTabsState()
            }
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean = false
        }
        wv.setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
            onDownloadRequested(url, userAgent, contentDisposition, mimetype)
        }
        wv.setOnTouchListener { _, e ->
            if (e.action == MotionEvent.ACTION_DOWN) {
                lastTouchX = e.x
                lastTouchY = e.y
            }
            false
        }
        wv.setOnLongClickListener { view ->
            val wv2 = view as WebView
            val result = wv2.hitTestResult
            val type = result.type
            when (type) {
                android.webkit.WebView.HitTestResult.SRC_ANCHOR_TYPE -> {
                    val url = result.extra
                    if (!url.isNullOrBlank()) {
                        evalUi("window.__androidWebContextMenu && window.__androidWebContextMenu(" + JSONObject.quote(url) + "," + wv2.width / 2 + "," + wv2.height / 2 + ");")
                        true
                    } else false
                }
                android.webkit.WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE -> {
                    val density = resources.displayMetrics.density
                    val cssX = lastTouchX / density
                    val cssY = lastTouchY / density
                    wv2.evaluateJavascript("(function(){ var el = document.elementFromPoint(" + cssX + ", " + cssY + "); while (el && el.tagName !== 'A') el = el.parentElement; return el ? el.href : ''; })()") { href ->
                        val cleaned = try {
                            if (href.isNullOrBlank() || href == "null") ""
                            else org.json.JSONTokener(href).nextValue() as? String ?: ""
                        } catch (e: Exception) { "" }
                        if (cleaned.isNotBlank()) {
                            evalUi("window.__androidWebContextMenu && window.__androidWebContextMenu(" + JSONObject.quote(cleaned) + "," + wv2.width / 2 + "," + wv2.height / 2 + ");")
                        }
                    }
                    true
                }
                else -> false
            }
        }
        return wv
    }

    private fun onDownloadRequested(url: String?, userAgent: String?, contentDisposition: String?, mimetype: String?) {
        Log.d("BrowserBridge", "download start: " + url)
        if (url.isNullOrBlank()) return
        if (url.startsWith("blob:") || url.startsWith("data:")) {
            val kind = if (url.startsWith("blob:")) "blob" else "data"
            val kindJson = JSONObject.quote(kind)
            evalUi("window.__androidDownloadBlocked && window.__androidDownloadBlocked($kindJson);")
            return
        }
        try {
            val fileName = URLUtil.guessFileName(url, contentDisposition, mimetype)
            val request = DownloadManager.Request(Uri.parse(url))
            if (!mimetype.isNullOrBlank()) request.setMimeType(mimetype)
            if (!userAgent.isNullOrBlank()) request.addRequestHeader("User-Agent", userAgent)
            request.setTitle(fileName)
            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            val dm = getSystemService(DOWNLOAD_SERVICE) as DownloadManager
            val id = dm.enqueue(request)
            pendingDownloads[id] = fileName
            Log.d("BrowserBridge", "download enqueued: " + fileName)
        } catch (e: Exception) {
            Log.e("BrowserBridge", "download failed", e)
        }
    }

    private fun createTab(url: String?, deferLoad: Boolean = false, initialTitle: String? = null, background: Boolean = false, explicitId: Int = 0, linkTo: JSONObject? = null): Int {
        if (android.os.Looper.myLooper() != android.os.Looper.getMainLooper()) {
            runOnUiThread { createTab(url, deferLoad, initialTitle, background, explicitId, linkTo) }
            return -1
        }
        val id = if (explicitId > 0) explicitId else nextTabId++
        if (explicitId >= nextTabId) nextTabId = explicitId + 1
        val wv = createWebView()
        wv.visibility = View.GONE
        tabContainer.addView(wv, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ))
        val title = if (initialTitle.isNullOrBlank()) "新标签页" else initialTitle
        val tab = Tab(id, title, if (deferLoad) "" else (url ?: ""), wv)
        if (deferLoad) tab.pendingUrl = url ?: ""
        tabs.add(tab)
        if (deferLoad) {
            wv.loadUrl("about:blank")
        } else {
            wv.loadUrl(url?.takeIf { it.isNotBlank() } ?: "about:blank")
        }
        if (linkTo != null) addTabLink(id, linkTo)
        if (!deferLoad && !background) switchTab(id)
        saveTabsState()
        return id
    }

    private fun switchTab(id: Int) {
        if (android.os.Looper.myLooper() != android.os.Looper.getMainLooper()) {
            runOnUiThread { switchTab(id) }
            return
        }
        if (id == activeTabId) return
        getActiveWebView()?.let { wv ->
            wv.visibility = View.GONE
            wv.evaluateJavascript("window.__ttsPause && window.__ttsPause();", null)
        }
        activeTabId = id
        val tab = getActiveTab()
        if (tab != null) {
            tab.webView.visibility = View.VISIBLE
            if (tab.pendingUrl.isNotBlank()) {
                val u = tab.pendingUrl
                tab.pendingUrl = ""
                tab.url = u
                tab.webView.loadUrl(u)
                evalUi("window.__androidUrlChanged && window.__androidUrlChanged(" + JSONObject.quote(u) + ");")
            }
            pushNavState(tab.webView)
            pushPageInfo(tab.webView)
        } else {
            evalUi("window.__androidNavState && window.__androidNavState(false,false);")
            evalUi("window.__androidUrlChanged && window.__androidUrlChanged('');")
            evalUi("window.__androidTitleChanged && window.__androidTitleChanged('');")
        }
        notifyTabs()
        saveTabsState()
    }

    private fun closeTab(id: Int) {
        if (android.os.Looper.myLooper() != android.os.Looper.getMainLooper()) {
            runOnUiThread { closeTab(id) }
            return
        }
        doCloseTab(id)
    }

    private fun closeTabWithCheck(id: Int): JSONObject {
        if (android.os.Looper.myLooper() != android.os.Looper.getMainLooper()) {
            runOnUiThread { closeTabWithCheck(id) }
            return JSONObject().put("ok", true)
        }
        val link = getTabLinkByLocalId(id)
        if (link != null) {
            val r = JSONObject()
            r.put("ok", false)
            r.put("needConfirm", true)
            r.put("link", link)
            return r
        }
        doCloseTab(id)
        return JSONObject().put("ok", true)
    }

    private fun doCloseTab(id: Int) {
        val idx = tabs.indexOfFirst { it.id == id }
        if (idx < 0) return
        val tab = tabs[idx]
        val closedUrl = if (tab.pendingUrl.isNotBlank()) tab.pendingUrl else tab.url
        recordClosedTab(closedUrl, tab.title)
        try { tabContainer.removeView(tab.webView) } catch (e: Exception) {}
        try { tab.webView.destroy() } catch (e: Exception) {}
        tabs.removeAt(idx)
        try { removeTabLink(id) } catch (e: Exception) {}
        if (activeTabId == id) {
            if (tabs.isEmpty()) {
                activeTabId = -1
                evalUi("window.__androidNavState && window.__androidNavState(false,false);")
                evalUi("window.__androidUrlChanged && window.__androidUrlChanged('');")
                evalUi("window.__androidTitleChanged && window.__androidTitleChanged('');")
            } else {
                val nextIdx = minOf(idx, tabs.size - 1)
                activeTabId = -1
                switchTab(tabs[nextIdx].id)
            }
        }
        notifyTabs()
        saveTabsState()
    }

    private fun closeTabWithRemote(id: Int, closeRemote: Boolean): JSONObject {
        val r = JSONObject()
        try {
            val link = getTabLinkByLocalId(id)
            if (link == null) {
                runOnUiThread { doCloseTab(id) }
                r.put("ok", true)
                r.put("remoteClosed", false)
                return r
            }
            var remoteOk = false
            var remoteErr = ""
            if (closeRemote) {
                val remoteDeviceId = link.optString("remoteDeviceId", "")
                val remoteTabId = link.optInt("remoteTabId", 0)
                val cr = lanCloseTabSync(remoteDeviceId, remoteTabId)
                if (cr.optBoolean("ok", false)) remoteOk = true
                else remoteErr = cr.optString("error", "未知错误")
            }
            runOnUiThread {
                try { removeTabLink(id) } catch (e: Exception) {}
                doCloseTab(id)
            }
            r.put("ok", true)
            r.put("remoteClosed", remoteOk)
            if (!remoteOk && closeRemote && remoteErr.isNotEmpty()) r.put("error", remoteErr)
            return r
        } catch (e: Exception) {
            r.put("ok", false)
            r.put("error", e.message ?: "关闭失败")
            return r
        }
    }

    private fun notifyTabs() {
        val json = getTabListJson()
        evalUi("window.__androidTabsUpdated && window.__androidTabsUpdated(" + JSONObject.quote(json) + ");")
    }

    private fun getTabListJson(): String {
        val arr = JSONArray()
        for (tab in tabs) {
            val obj = JSONObject()
            obj.put("id", tab.id)
            obj.put("title", if (tab.title.isBlank()) "新标签页" else tab.title)
            obj.put("url", if (tab.pendingUrl.isNotBlank()) tab.pendingUrl else tab.url)
            obj.put("active", tab.id == activeTabId)
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun serializeTabsState(): JSONObject {
        val obj = JSONObject()
        obj.put("activeIndex", tabs.indexOfFirst { it.id == activeTabId })
        obj.put("nextTabId", nextTabId)
        val arr = JSONArray()
        for (t in tabs) {
            val e = JSONObject()
            e.put("id", t.id)
            e.put("url", if (t.pendingUrl.isNotBlank()) t.pendingUrl else t.url)
            e.put("title", t.title)
            arr.put(e)
        }
        obj.put("tabs", arr)
        return obj
    }

    private fun saveTabsState() {
        try {
            prefs.edit().putString("tabs_state", serializeTabsState().toString()).apply()
        } catch (e: Exception) {
            Log.e("BrowserBridge", "saveTabsState failed", e)
        }
    }

    private fun loadTabsState(): JSONObject? {
        try {
            val s = prefs.getString("tabs_state", "") ?: return null
            if (s.isBlank()) return null
            val obj = JSONObject(s)
            val arr = obj.optJSONArray("tabs") ?: return null
            if (arr.length() > 0) return obj
        } catch (e: Exception) {}
        return null
    }

    private fun readClosedTabs(): JSONArray {
        val s = prefs.getString("closed_tabs", "[]") ?: "[]"
        return try { JSONArray(s) } catch (e: Exception) { JSONArray() }
    }

    private fun writeClosedTabs(arr: JSONArray) {
        prefs.edit().putString("closed_tabs", arr.toString()).apply()
    }

    private fun recordClosedTab(url: String, title: String) {
        if (url.isBlank() || url == "about:blank") return
        val arr = readClosedTabs()
        val obj = JSONObject()
        obj.put("url", url)
        obj.put("title", title)
        obj.put("closedAt", System.currentTimeMillis())
        val newArr = JSONArray()
        newArr.put(obj)
        val keep = minOf(arr.length(), MAX_CLOSED_TABS - 1)
        for (i in 0 until keep) newArr.put(arr.get(i))
        writeClosedTabs(newArr)
    }

    private fun reopenClosedTab(): Boolean {
        if (android.os.Looper.myLooper() != android.os.Looper.getMainLooper()) {
            runOnUiThread { reopenClosedTab() }
            return false
        }
        val arr = readClosedTabs()
        if (arr.length() == 0) return false
        val first = arr.optJSONObject(0) ?: return false
        val url = first.optString("url", "")
        if (url.isBlank()) return false
        val newArr = JSONArray()
        for (i in 1 until arr.length()) newArr.put(arr.get(i))
        writeClosedTabs(newArr)
        createTab(url)
        return true
    }

    private fun initTts(enginePkg: String?) {
        try { tts?.stop(); tts?.shutdown() } catch (e: Exception) {}
        tts = if (enginePkg != null) TextToSpeech(this, { status -> onTtsInit(status) }, enginePkg)
              else TextToSpeech(this, { status -> onTtsInit(status) })
    }

    private fun onTtsInit(status: Int) {
        ttsReady = (status == TextToSpeech.SUCCESS)
        Log.d("BrowserBridge", "TTS init status=$status ready=$ttsReady")
        if (ttsReady) {
            applySavedTtsRate()
            try { tts?.language = Locale.CHINA } catch (e: Exception) {}
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {
                    val src = lastUtteranceSource
                    if (utteranceId != null && src != null) {
                        src.post { src.evaluateJavascript("window.__ttsOnDone && window.__ttsOnDone(" + JSONObject.quote(utteranceId) + ");", null) }
                    }
                }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    val src = lastUtteranceSource
                    if (utteranceId != null && src != null) {
                        src.post { src.evaluateJavascript("window.__ttsOnDone && window.__ttsOnDone(" + JSONObject.quote(utteranceId) + ");", null) }
                    }
                }
            })
        }
        evalUi("window.__ttsReady && window.__ttsReady(" + ttsReady + ");")
        if (ttsReady) {
            val enginesJson = buildEnginesJson()
            evalUi("window.__androidTtsEngines && window.__androidTtsEngines(" + JSONObject.quote(enginesJson) + ");")
        }
    }

    private fun applySavedTtsRate() {
        try {
            val obj = readSettings()
            if (obj.has("rate")) ttsRate = Math.max(0.5f, Math.min(2f, obj.optDouble("rate", 1.0).toFloat()))
        } catch (e: Exception) {}
    }

    private fun hasOverlayPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) Settings.canDrawOverlays(this) else true
    }

    private fun doStartFloat() {
        if (!hasOverlayPermission()) {
            pendingFloatStart = true
            try {
                val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + packageName))
                startActivity(intent)
            } catch (e: Exception) {
                Log.e("BrowserBridge", "open overlay settings failed", e)
            }
            return
        }
        try {
            val svc = Intent(this, FloatService::class.java)
            val tab = getActiveTab()
            val curUrl = tab?.url ?: ""
            val curTitle = tab?.title ?: ""
            if (curUrl.isNotBlank() && curUrl != "about:blank") {
                svc.putExtra(FloatService.EXTRA_URL, curUrl)
                svc.putExtra(FloatService.EXTRA_TITLE, curTitle)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(svc) else startService(svc)
            evalUi("window.__androidFloatState && window.__androidFloatState(true);")
            moveTaskToBack(true)
        } catch (e: Exception) {
            Log.e("BrowserBridge", "start float service failed", e)
            evalUi("window.__androidFloatError && window.__androidFloatError('浮窗启动失败');")
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == importFilePickerReq) {
            if (resultCode == RESULT_OK && data?.data != null) {
                try {
                    val uri = data.data!!
                    val text = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                    val payload = JSONObject(text)
                    val result = JSONObject()
                    result.put("ok", true)
                    result.put("payload", payload)
                    evalUi("window.__androidSyncImportResult && window.__androidSyncImportResult(" + JSONObject.quote(result.toString()) + ");")
                } catch (e: Exception) {
                    val r = JSONObject()
                    r.put("ok", false)
                    r.put("error", e.message ?: "读取文件失败")
                    evalUi("window.__androidSyncImportResult && window.__androidSyncImportResult(" + JSONObject.quote(r.toString()) + ");")
                }
            } else {
                val r = JSONObject()
                r.put("ok", false)
                r.put("canceled", true)
                evalUi("window.__androidSyncImportResult && window.__androidSyncImportResult(" + JSONObject.quote(r.toString()) + ");")
            }
        }
    }

    override fun onPause() {
        super.onPause()
        saveTabsState()
        triggerExitBackup()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleFloatOpenUrl()
    }

    override fun onResume() {
        super.onResume()
        try {
            val hide = Intent(FloatService.ACTION_HIDE_ALL)
            hide.setPackage(packageName)
            sendBroadcast(hide)
        } catch (e: Exception) {}
        handleFloatOpenUrl()
        if (pendingFloatStart) {
            pendingFloatStart = false
            if (hasOverlayPermission()) doStartFloat()
            else evalUi("window.__androidFloatError && window.__androidFloatError('未授予悬浮窗权限');")
        }
    }

    private fun handleFloatOpenUrl() {
        val target = getIntent()?.getStringExtra("float_open_url")
        if (target.isNullOrBlank()) return
        getIntent()?.removeExtra("float_open_url")
        tryOpenFromFloat(target, 0)
    }

    private fun tryOpenFromFloat(target: String, attempt: Int) {
        uiWebView.postDelayed({
            val wv = getActiveWebView()
            if (wv == null) {
                if (attempt < 6) {
                    tryOpenFromFloat(target, attempt + 1)
                } else {
                    createTab(target)
                }
                return@postDelayed
            }
            val cur = wv.url ?: ""
            val norm = fun(s: String): String = s.replace("^https?://(www\\.)?".toRegex(), "").trimEnd('/')
            if (norm(cur) == norm(target)) return@postDelayed
            wv.loadUrl(target)
        }, 150)
    }

    private fun readHistory(): JSONArray {
        val s = prefs.getString("history", "[]") ?: "[]"
        return try { JSONArray(s) } catch (e: Exception) { JSONArray() }
    }

    private fun writeHistory(arr: JSONArray) {
        prefs.edit().putString("history", arr.toString()).apply()
        markSyncDirty()
    }

    private fun nextHistoryId(arr: JSONArray): Int {
        var max = 0
        for (i in 0 until arr.length()) {
            val v = arr.optJSONObject(i)?.optInt("id", 0) ?: 0
            if (v > max) max = v
        }
        return max + 1
    }

    private fun updateLastHistoryTitle(url: String, title: String) {
        if (url.isNullOrBlank() || title.isNullOrBlank()) return
        val arr = readHistory()
        for (i in arr.length() - 1 downTo 0) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optString("url") == url) {
                val old = o.optString("title", "")
                if (old != title) {
                    o.put("title", title)
                    writeHistory(arr)
                }
                return
            }
        }
    }

    private fun recordVisit(url: String?, title: String?) {
        if (url.isNullOrBlank() || url == "about:blank") return
        if (url.startsWith("file:///android_asset") || url.startsWith("devtools://")) return
        val arr = readHistory()
        val now = System.currentTimeMillis()
        val last = if (arr.length() > 0) arr.optJSONObject(arr.length() - 1) else null
        if (last != null && last.optString("url") == url && (now - last.optLong("visitedAt", 0)) < 5 * 60 * 1000) {
            last.put("visitedAt", now)
            if (!title.isNullOrBlank()) last.put("title", title)
            writeHistory(arr)
            return
        }
        val obj = JSONObject()
        obj.put("id", nextHistoryId(arr))
        obj.put("url", url)
        obj.put("title", title ?: "")
        obj.put("visitedAt", now)
        arr.put(obj)
        writeHistory(arr)
    }

    private fun deleteHistoryEntry(id: Int): JSONArray {
        val arr = readHistory()
        val newArr = JSONArray()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optInt("id", -1) != id) newArr.put(o)
        }
        writeHistory(newArr)
        return newArr
    }

    private fun deleteHistoryBefore(ts: Long): JSONArray {
        val arr = readHistory()
        val newArr = JSONArray()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optLong("visitedAt", 0) >= ts) newArr.put(o)
        }
        writeHistory(newArr)
        return newArr
    }

    private fun getHistorySize(): Long {
        val s = prefs.getString("history", "[]") ?: "[]"
        return s.toByteArray(Charsets.UTF_8).size.toLong()
    }

    // ── 设备标识 / WebDAV 配置 / 设备清单 ──
    private var webdavUploader: (() -> Unit)? = null
    private var webdavUploaderSync: (() -> Unit)? = null
    private val syncHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private var syncDirtyRunnable: Runnable? = null
    private var periodicSyncRunnable: Runnable? = null
    private var lastBackPressAt = 0L

    private fun readDeviceInfo(): JSONObject {
        val s = prefs.getString("device", "") ?: ""
        if (s.isNotBlank()) {
            try {
                val obj = JSONObject(s)
                if (obj.optString("deviceId", "").isNotEmpty()) {
                    if (obj.optString("deviceName", "").isBlank()) {
                        val suffix = obj.optString("deviceId", "").take(4)
                        obj.put("deviceName", "Android-" + suffix)
                        prefs.edit().putString("device", obj.toString()).apply()
                    }
                    return obj
                }
            } catch (e: Exception) {}
        }
        val id = java.util.UUID.randomUUID().toString().replace("-", "")
        val suffix = id.take(4)
        val obj = JSONObject()
        obj.put("deviceId", id)
        obj.put("deviceName", "Android-" + suffix)
        obj.put("createdAt", System.currentTimeMillis())
        prefs.edit().putString("device", obj.toString()).apply()
        return obj
    }

    private fun writeDeviceInfo(obj: JSONObject) {
        prefs.edit().putString("device", obj.toString()).apply()
    }

    // ── 局域网服务端 ──
    private var lanServer: LanHttpServer? = null
    private var lanServerPort = 0
    @Volatile private var lanServerToken = ""

    private inner class LanHttpServer(private val port: Int) {
        private var serverSocket: java.net.ServerSocket? = null
        private var acceptThread: Thread? = null
        @Volatile var running = false
        var token: String = ""

        fun start(existingToken: String): Boolean {
            return try {
                serverSocket = java.net.ServerSocket()
                serverSocket?.reuseAddress = true
                serverSocket?.bind(java.net.InetSocketAddress(port))
                token = if (existingToken.isNotBlank()) existingToken else java.util.UUID.randomUUID().toString().replace("-", "").take(32)
                running = true
                acceptThread = Thread {
                    try {
                        while (running) {
                            val client = serverSocket?.accept() ?: break
                            Thread { handleClient(client) }.start()
                        }
                    } catch (e: Exception) {
                        if (running) Log.w("BrowserBridge", "[lanServer] accept error: " + (e.message ?: "unknown"))
                    }
                }.also { it.start() }
                Log.d("BrowserBridge", "[lanServer] listening on " + port)
                true
            } catch (e: Exception) {
                Log.e("BrowserBridge", "[lanServer] start failed: " + (e.message ?: "unknown"))
                try { serverSocket?.close() } catch (x: Exception) {}
                serverSocket = null
                false
            }
        }

        fun stop() {
            running = false
            try { serverSocket?.close() } catch (e: Exception) {}
            serverSocket = null
            acceptThread = null
        }

        private fun reasonPhrase(status: Int): String = when (status) {
            200 -> "OK"
            204 -> "No Content"
            400 -> "Bad Request"
            401 -> "Unauthorized"
            404 -> "Not Found"
            500 -> "Internal Server Error"
            else -> "OK"
        }

        private fun handleClient(client: java.net.Socket) {
            try {
                client.soTimeout = 10000
                val input = java.io.BufferedInputStream(client.getInputStream())
                val headerLines = mutableListOf<String>()
                val lineBuf = java.io.ByteArrayOutputStream()
                while (true) {
                    val b = input.read()
                    if (b == -1) return
                    if (b == 0x0A) {
                        val line = lineBuf.toString("UTF-8").trimEnd('\r')
                        lineBuf.reset()
                        if (line.isEmpty()) break
                        headerLines.add(line)
                    } else {
                        lineBuf.write(b)
                    }
                }
                if (headerLines.isEmpty()) return
                val parts = headerLines[0].split(" ")
                if (parts.size < 3) return
                val method = parts[0].uppercase()
                val path = parts[1].split("?")[0]
                val headers = mutableMapOf<String, String>()
                for (i in 1 until headerLines.size) {
                    val line = headerLines[i]
                    val idx = line.indexOf(":")
                    if (idx > 0) {
                        val k = line.substring(0, idx).trim().lowercase()
                        val v = line.substring(idx + 1).trim()
                        headers[k] = v
                    }
                }
                val contentLength = headers["content-length"]?.toIntOrNull() ?: 0
                val body = if (contentLength > 0 && contentLength <= 5 * 1024 * 1024) {
                    val buf = ByteArray(contentLength)
                    var read = 0
                    while (read < contentLength) {
                        val n = input.read(buf, read, contentLength - read)
                        if (n < 0) break
                        read += n
                    }
                    String(buf, 0, read, Charsets.UTF_8)
                } else ""
                var srcIp = ""
                try { srcIp = client.inetAddress?.hostAddress ?: "" } catch (e: Exception) {}
                val (status, responseBody) = dispatchLanRequest(method, path, headers, body, srcIp)
                val bodyBytes = responseBody.toByteArray(Charsets.UTF_8)
                val headerStr = "HTTP/1.1 " + status + " " + reasonPhrase(status) + "\r\n" +
                    "Content-Type: application/json; charset=utf-8\r\n" +
                    "Content-Length: " + bodyBytes.size + "\r\n" +
                    "Access-Control-Allow-Origin: *\r\n" +
                    "Connection: close\r\n\r\n"
                val output = client.getOutputStream()
                output.write(headerStr.toByteArray(Charsets.UTF_8))
                output.write(bodyBytes)
                output.flush()
            } catch (e: Exception) {
                Log.w("BrowserBridge", "[lanServer] client error: " + (e.message ?: "unknown"))
            } finally {
                try { client.close() } catch (e: Exception) {}
            }
        }
    }

    private fun getLocalIps(): JSONArray {
        val result = JSONArray()
        try {
            val ifaces = java.net.NetworkInterface.getNetworkInterfaces() ?: return result
            while (ifaces.hasMoreElements()) {
                val iface = ifaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is java.net.Inet4Address && !addr.isLoopbackAddress) {
                        val obj = JSONObject()
                        obj.put("iface", iface.name)
                        obj.put("address", addr.hostAddress ?: "")
                        result.put(obj)
                    }
                }
            }
        } catch (e: Exception) {}
        return result
    }

    private fun dispatchLanRequest(method: String, path: String, headers: Map<String, String>, body: String, srcIp: String): Pair<Int, String> {
        if (method == "OPTIONS") return Pair(204, "")
        if (method == "GET" && path == "/ping") {
            val d = readDeviceInfo()
            val obj = JSONObject()
            obj.put("ok", true)
            obj.put("deviceId", d.optString("deviceId", ""))
            obj.put("deviceName", d.optString("deviceName", ""))
            return Pair(200, obj.toString())
        }
        if (method == "POST" && path == "/auth") {
            val token = try { JSONObject(body).optString("token", "") } catch (e: Exception) { "" }
            val obj = JSONObject()
            if (token.isNotEmpty() && token == lanServerToken) {
                obj.put("ok", true)
                return Pair(200, obj.toString())
            } else {
                obj.put("ok", false)
                obj.put("error", "配对码不正确")
                return Pair(401, obj.toString())
            }
        }
        val auth = headers["authorization"] ?: ""
        if (auth != "Bearer " + lanServerToken) {
            val obj = JSONObject()
            obj.put("ok", false)
            obj.put("error", "未授权，请先完成配对")
            return Pair(401, obj.toString())
        }
        if (method == "GET" && path == "/data") {
            val obj = JSONObject()
            obj.put("ok", true)
            obj.put("payload", collectSyncPayload())
            return Pair(200, obj.toString())
        }
        if (method == "POST" && path == "/data") {
            return try {
                val payload = JSONObject(body)
                val result = applySyncPayload(payload, "merge", "lan")
                evalUi("window.__androidLanDataImported && window.__androidLanDataImported(" + JSONObject.quote(result.toString()) + ");")
                val conflictsArr = result.optJSONArray("conflicts")
                if (result.optBoolean("ok", false) && conflictsArr != null && conflictsArr.length() > 0) {
                    try {
                        val devList = readDevices()
                        var targetDev: JSONObject? = null
                        for (i in 0 until devList.length()) {
                            val d = devList.optJSONObject(i) ?: continue
                            if (d.optString("host", "") == srcIp) { targetDev = d; break }
                        }
                        if (targetDev != null) {
                            val existing = readConflicts()
                            if (existing.length() > 0) {
                                val single = existing.optJSONObject(0)
                                if (single != null) {
                                    val host = targetDev.optString("host", "")
                                    val port = targetDev.optInt("port", 0)
                                    val token = targetDev.optString("token", "")
                                    Thread {
                                        try { lanHttpRequest(host, port, "POST", "/conflict-list", single, token, 5000) } catch (e: Exception) {}
                                    }.start()
                                }
                            }
                        }
                    } catch (e: Exception) {}
                }
                val obj = JSONObject()
                obj.put("ok", true)
                obj.put("result", result)
                Pair(200, obj.toString())
            } catch (e: Exception) {
                val obj = JSONObject()
                obj.put("ok", false)
                obj.put("error", e.message ?: "请求格式错误")
                Pair(400, obj.toString())
            }
        }
        if (method == "GET" && path == "/tabs") {
            val arr = JSONArray()
            for (tab in tabs) {
                val t = JSONObject()
                t.put("id", tab.id)
                t.put("title", if (tab.title.isBlank()) "新标签页" else tab.title)
                t.put("url", tab.url)
                t.put("active", tab.id == activeTabId)
                arr.put(t)
            }
            val obj = JSONObject()
            obj.put("ok", true)
            obj.put("tabs", arr)
            return Pair(200, obj.toString())
        }
        if (method == "POST" && path == "/tabs/close") {
            return try {
                val tabId = JSONObject(body).optInt("tabId", -1)
                if (tabId < 0) {
                    val obj = JSONObject()
                    obj.put("ok", false)
                    obj.put("error", "缺少 tabId")
                    return Pair(400, obj.toString())
                }
                val exists = tabs.find { it.id == tabId }
                if (exists == null) {
                    val obj = JSONObject()
                    obj.put("ok", false)
                    obj.put("error", "标签页不存在")
                    return Pair(404, obj.toString())
                }
                closeTab(tabId)
                val obj = JSONObject()
                obj.put("ok", true)
                Pair(200, obj.toString())
            } catch (e: Exception) {
                val obj = JSONObject()
                obj.put("ok", false)
                obj.put("error", e.message ?: "请求格式错误")
                Pair(400, obj.toString())
            }
        }
        if (method == "POST" && path == "/conflict-list") {
            return try {
                val req = JSONObject(body)
                val items = req.optJSONArray("items")
                if (items == null) {
                    val obj = JSONObject()
                    obj.put("ok", false)
                    obj.put("error", "冲突列表格式无效")
                    return Pair(400, obj.toString())
                }
                val incomingId = req.optLong("id", 0)
                val existingList = readConflicts()
                val existingSingle = if (existingList.length() > 0) existingList.optJSONObject(0) else null
                val existingId = existingSingle?.optLong("id", 0) ?: 0
                if (incomingId > 0 && incomingId >= existingId) {
                    val entry = JSONObject()
                    entry.put("id", incomingId)
                    entry.put("source", req.optString("source", "lan"))
                    entry.put("createdAt", req.optLong("createdAt", System.currentTimeMillis()))
                    val newItems = JSONArray()
                    for (i in 0 until items.length()) {
                        val it = items.optJSONObject(i) ?: continue
                        val ni = JSONObject()
                        val origId = it.optString("id", "")
                        ni.put("id", if (origId.isNotEmpty()) origId else "ci_" + java.util.UUID.randomUUID().toString().take(8))
                        ni.put("type", it.optString("type", ""))
                        ni.put("key", it.optString("key", ""))
                        ni.put("reason", it.optString("reason", ""))
                        ni.put("local", it.opt("remote") ?: JSONObject.NULL)
                        ni.put("remote", it.opt("local") ?: JSONObject.NULL)
                        val resolved = if (it.isNull("resolved")) "" else it.optString("resolved", "")
                        val flippedResolved = when (resolved) {
                            "local" -> "remote"
                            "remote" -> "local"
                            else -> null
                        }
                        if (flippedResolved != null) ni.put("resolved", flippedResolved) else ni.put("resolved", JSONObject.NULL)
                        newItems.put(ni)
                    }
                    entry.put("items", newItems)
                    val wrapper = JSONArray()
                    wrapper.put(entry)
                    writeConflicts(wrapper)
                    evalUi("window.__androidConflictsChanged && window.__androidConflictsChanged();")
                }
                val obj = JSONObject()
                obj.put("ok", true)
                Pair(200, obj.toString())
            } catch (e: Exception) {
                val obj = JSONObject()
                obj.put("ok", false)
                obj.put("error", e.message ?: "请求格式错误")
                Pair(400, obj.toString())
            }
        }
        if (method == "POST" && path == "/peer-add") {
            return try {
                val req = JSONObject(body)
                val peerId = req.optString("id", "")
                var peerHost = req.optString("host", "")
                val peerPort = req.optInt("port", 0)
                val peerToken = req.optString("token", "")
                if (srcIp.isNotEmpty() && Regex("^\\d+\\.\\d+\\.\\d+\\.\\d+$").matches(srcIp)) {
                    peerHost = srcIp
                }
                if (peerId.isEmpty() || peerHost.isEmpty() || peerPort <= 0 || peerToken.isEmpty()) {
                    val obj = JSONObject()
                    obj.put("ok", false)
                    obj.put("error", "缺少必要字段")
                    return Pair(400, obj.toString())
                }
                val self = readDeviceInfo().optString("deviceId", "")
                if (peerId == self) {
                    val obj = JSONObject()
                    obj.put("ok", true)
                    obj.put("skipped", true)
                    return Pair(200, obj.toString())
                }
                val list = readDevices()
                val newArr = JSONArray()
                var updated = false
                for (i in 0 until list.length()) {
                    val d = list.optJSONObject(i) ?: continue
                    if (d.optString("id", "") == peerId) {
                        val entry = JSONObject()
                        entry.put("id", peerId)
                        entry.put("name", req.optString("name", "").ifEmpty { "设备-" + peerId.take(6) })
                        entry.put("host", peerHost)
                        entry.put("port", peerPort)
                        entry.put("token", peerToken)
                        entry.put("lastConnectedAt", System.currentTimeMillis())
                        entry.put("autoSync", d.optBoolean("autoSync", true))
                        newArr.put(entry)
                        updated = true
                    } else newArr.put(d)
                }
                if (!updated) {
                    val entry = JSONObject()
                    entry.put("id", peerId)
                    entry.put("name", req.optString("name", "").ifEmpty { "设备-" + peerId.take(6) })
                    entry.put("host", peerHost)
                    entry.put("port", peerPort)
                    entry.put("token", peerToken)
                    entry.put("lastConnectedAt", System.currentTimeMillis())
                    entry.put("autoSync", true)
                    newArr.put(entry)
                }
                writeDevices(newArr)
                evalUi("window.__androidLanDevicesChanged && window.__androidLanDevicesChanged();")
                val obj = JSONObject()
                obj.put("ok", true)
                Pair(200, obj.toString())
            } catch (e: Exception) {
                val obj = JSONObject()
                obj.put("ok", false)
                obj.put("error", e.message ?: "请求格式错误")
                Pair(400, obj.toString())
            }
        }
        val obj = JSONObject()
        obj.put("ok", false)
        obj.put("error", "未知接口")
        return Pair(404, obj.toString())
    }

    private fun lanStartServerSync(port: Int): JSONObject {
        val obj = JSONObject()
        if (lanServer != null && lanServer?.running == true) {
            obj.put("ok", true)
            obj.put("port", lanServerPort)
            obj.put("token", lanServerToken)
            obj.put("ips", getLocalIps())
            return obj
        }
        val cfg = readLanConfig()
        val actualPort = if (port in 1..65535) port else cfg.optInt("serverPort", 18080)
        val existingToken = cfg.optString("serverToken", "")
        val srv = LanHttpServer(actualPort)
        if (srv.start(existingToken)) {
            lanServer = srv
            lanServerPort = actualPort
            lanServerToken = srv.token
            cfg.put("serverToken", srv.token)
            cfg.put("serverPort", actualPort)
            cfg.put("serverAutoStart", true)
            writeLanConfig(cfg)
            obj.put("ok", true)
            obj.put("port", actualPort)
            obj.put("token", srv.token)
            obj.put("ips", getLocalIps())
        } else {
            obj.put("ok", false)
            obj.put("error", "无法启动服务（端口 " + actualPort + " 可能被占用）")
        }
        return obj
    }

    private fun lanStopServerSync(): JSONObject {
        try { lanServer?.stop() } catch (e: Exception) {}
        lanServer = null
        lanServerPort = 0
        val cfg = readLanConfig()
        cfg.put("serverAutoStart", false)
        writeLanConfig(cfg)
        val obj = JSONObject()
        obj.put("ok", true)
        return obj
    }

    private fun lanGetStatusSync(): JSONObject {
        val obj = JSONObject()
        obj.put("running", lanServer != null && lanServer?.running == true)
        obj.put("port", lanServerPort)
        obj.put("token", lanServerToken)
        obj.put("ips", getLocalIps())
        return obj
    }

    // ── 局域网客户端 ──
    private fun lanHttpRequest(host: String, port: Int, method: String, path: String, body: JSONObject?, token: String?, timeoutMs: Int): JSONObject {
        val result = JSONObject()
        try {
            val client = okhttp3.OkHttpClient.Builder()
                .connectTimeout(timeoutMs.toLong(), java.util.concurrent.TimeUnit.MILLISECONDS)
                .readTimeout(timeoutMs.toLong(), java.util.concurrent.TimeUnit.MILLISECONDS)
                .build()
            val url = "http://$host:$port$path"
            val mediaType = try { okhttp3.MediaType.parse("application/json; charset=utf-8") } catch (e: Exception) { null }
            val bodyStr = body?.toString() ?: ""
            val reqBody = if (body != null) okhttp3.RequestBody.create(mediaType, bodyStr) else null
            val builder = okhttp3.Request.Builder()
                .url(url)
                .method(method, reqBody)
                .header("User-Agent", "PortableBrowser/0.4")
            if (!token.isNullOrBlank()) builder.header("Authorization", "Bearer $token")
            val response = client.newCall(builder.build()).execute()
            val status = response.code()
            val text = try { response.body()?.string() ?: "" } catch (e: Exception) { "" }
            response.close()
            val json = try { JSONObject(text) } catch (e: Exception) { null }
            result.put("ok", status in 200..299)
            result.put("status", status)
            if (json != null) result.put("json", json) else result.put("text", text)
        } catch (e: Exception) {
            result.put("ok", false)
            result.put("status", 0)
            result.put("error", e.message ?: "网络错误")
        }
        return result
    }

    private fun lanPingSync(host: String, port: Int): JSONObject {
        val result = JSONObject()
        val r = lanHttpRequest(host, port, "GET", "/ping", null, null, 3000)
        val json = r.optJSONObject("json")
        if (r.optBoolean("ok", false) && json != null && json.optBoolean("ok", false)) {
            result.put("ok", true)
            result.put("deviceId", json.optString("deviceId", ""))
            result.put("deviceName", json.optString("deviceName", ""))
        } else {
            result.put("ok", false)
            result.put("error", (json?.optString("error", "")?.takeIf { it.isNotEmpty() }) ?: r.optString("error", "HTTP " + r.optInt("status", 0)))
        }
        return result
    }

    private fun lanConnectSync(host: String, port: Int, token: String): JSONObject {
        val result = JSONObject()
        if (host.isBlank() || port < 1 || token.isBlank()) {
            result.put("ok", false)
            result.put("error", "缺少 host / port / token")
            return result
        }
        val ping = lanPingSync(host, port)
        if (!ping.optBoolean("ok", false)) {
            result.put("ok", false)
            result.put("error", "无法连接设备：" + ping.optString("error", "未知"))
            return result
        }
        val authBody = JSONObject().put("token", token)
        val auth = lanHttpRequest(host, port, "POST", "/auth", authBody, null, 3000)
        val authJson = auth.optJSONObject("json")
        if (!auth.optBoolean("ok", false) || authJson == null || !authJson.optBoolean("ok", false)) {
            result.put("ok", false)
            result.put("error", (authJson?.optString("error", "")?.takeIf { it.isNotEmpty() }) ?: "配对码不正确")
            return result
        }
        val list = readDevices()
        val newArr = JSONArray()
        var updated = false
        for (i in 0 until list.length()) {
            val d = list.optJSONObject(i) ?: continue
            if (d.optString("id", "") == ping.optString("deviceId", "")) {
                val entry = JSONObject()
                entry.put("id", ping.optString("deviceId", ""))
                entry.put("name", ping.optString("deviceName", "").ifEmpty { "设备-" + ping.optString("deviceId", "").take(6) })
                entry.put("host", host)
                entry.put("port", port)
                entry.put("token", token)
                entry.put("lastConnectedAt", System.currentTimeMillis())
                newArr.put(entry)
                updated = true
            } else newArr.put(d)
        }
        if (!updated) {
            val entry = JSONObject()
            entry.put("id", ping.optString("deviceId", ""))
            entry.put("name", ping.optString("deviceName", "").ifEmpty { "设备-" + ping.optString("deviceId", "").take(6) })
            entry.put("host", host)
            entry.put("port", port)
            entry.put("token", token)
            entry.put("lastConnectedAt", System.currentTimeMillis())
            newArr.put(entry)
        }
        writeDevices(newArr)
        var updatedEntry: JSONObject? = null
        for (i in 0 until newArr.length()) {
            val d = newArr.optJSONObject(i) ?: continue
            if (d.optString("id", "") == ping.optString("deviceId", "")) { updatedEntry = d; break }
        }
        if (updatedEntry == null) updatedEntry = newArr.optJSONObject(newArr.length() - 1)
        result.put("ok", true)
        result.put("device", updatedEntry)
        var reversePaired = false
        var reverseError = ""
        try {
            if (lanServer != null && lanServer?.running == true && lanServerPort > 0 && lanServerToken.isNotEmpty()) {
                val selfInfo = readDeviceInfo()
                val ips = getLocalIps()
                var myHost = ""
                if (ips.length() > 0) {
                    val first = ips.optJSONObject(0)
                    if (first != null) myHost = first.optString("address", "")
                }
                if (myHost.isNotEmpty()) {
                    val peerBody = JSONObject()
                    peerBody.put("id", selfInfo.optString("deviceId", ""))
                    peerBody.put("name", selfInfo.optString("deviceName", "Android"))
                    peerBody.put("host", myHost)
                    peerBody.put("port", lanServerPort)
                    peerBody.put("token", lanServerToken)
                    val rr = lanHttpRequest(host, port, "POST", "/peer-add", peerBody, token, 5000)
                    val rrJson = rr.optJSONObject("json")
                    if (rr.optBoolean("ok", false) && rrJson != null && rrJson.optBoolean("ok", false)) {
                        reversePaired = true
                    } else {
                        reverseError = (rrJson?.optString("error", "")?.takeIf { it.isNotEmpty() }) ?: rr.optString("error", "HTTP " + rr.optInt("status", 0))
                    }
                } else {
                    reverseError = "未找到本机 IP"
                }
            } else {
                reverseError = "本机局域网同步未启用，对方无法反连"
            }
        } catch (e: Exception) {
            reverseError = e.message ?: "反向配对失败"
        }
        result.put("reversePaired", reversePaired)
        result.put("reverseError", reverseError)
        return result
    }

    private fun findDevice(deviceId: String): JSONObject? {
        val list = readDevices()
        for (i in 0 until list.length()) {
            val d = list.optJSONObject(i) ?: continue
            if (d.optString("id", "") == deviceId) return d
        }
        return null
    }

    private fun lanRequestDeviceSync(deviceId: String, method: String, path: String, body: JSONObject?, timeoutMs: Int): JSONObject {
        val result = JSONObject()
        val dev = findDevice(deviceId)
        if (dev == null) { result.put("ok", false); result.put("status", 0); result.put("error", "设备未配对"); return result }
        val targets = mutableListOf<Pair<String, Int>>()
        val host0 = dev.optString("host", "")
        val port0 = dev.optInt("port", 0)
        if (host0.isNotEmpty() && port0 > 0) targets.add(Pair(host0, port0))
        val altHosts = dev.optJSONArray("altHosts")
        if (altHosts != null) {
            for (i in 0 until altHosts.length()) {
                val alt = altHosts.optJSONObject(i) ?: continue
                val h = alt.optString("host", "")
                val p = alt.optInt("port", 0)
                if (h.isNotEmpty() && p > 0) targets.add(Pair(h, p))
            }
        }
        if (targets.isEmpty()) { result.put("ok", false); result.put("status", 0); result.put("error", "设备无地址"); return result }
        val token = dev.optString("token", "")
        var lastErr = ""
        for ((h, p) in targets) {
            val r = lanHttpRequest(h, p, method, path, body, token, timeoutMs)
            val st = r.optInt("status", 0)
            if (st != 0) return r
            lastErr = r.optString("error", "网络错误")
        }
        result.put("ok", false)
        result.put("status", 0)
        result.put("error", if (lastErr.isNotEmpty()) lastErr else "所有地址都无法连接")
        return result
    }

    private fun lanUpdateDeviceSync(deviceId: String, patchJson: String?): JSONArray {
        val list = readDevices()
        val patch = try { if (patchJson.isNullOrBlank()) JSONObject() else JSONObject(patchJson) } catch (e: Exception) { JSONObject() }
        for (i in 0 until list.length()) {
            val d = list.optJSONObject(i) ?: continue
            if (d.optString("id", "") != deviceId) continue
            if (patch.has("name")) {
                val n = patch.optString("name", "").trim()
                if (n.isNotEmpty()) d.put("name", n)
            }
            if (patch.has("host")) {
                val h = patch.optString("host", "").trim()
                if (h.isNotEmpty()) d.put("host", h)
            }
            if (patch.has("port")) {
                val p = patch.optInt("port", 0)
                if (p > 0 && p < 65536) d.put("port", p)
            }
            if (patch.has("token")) d.put("token", patch.optString("token", ""))
            if (patch.has("altHosts")) {
                val arr = patch.optJSONArray("altHosts")
                val newAlts = JSONArray()
                if (arr != null) {
                    for (j in 0 until arr.length()) {
                        val alt = arr.optJSONObject(j) ?: continue
                        val h = alt.optString("host", "").trim()
                        val p = alt.optInt("port", 0)
                        if (h.isNotEmpty() && p > 0 && p < 65536) {
                            val na = JSONObject()
                            na.put("host", h)
                            na.put("port", p)
                            newAlts.put(na)
                        }
                    }
                }
                d.put("altHosts", newAlts)
            }
            break
        }
        writeDevices(list)
        return list
    }

    private fun lanPullDataSync(deviceId: String): JSONObject {
        val result = JSONObject()
        val r = lanRequestDeviceSync(deviceId, "GET", "/data", null, 8000)
        val json = r.optJSONObject("json")
        if (!r.optBoolean("ok", false) || json == null || !json.optBoolean("ok", false)) {
            result.put("ok", false)
            result.put("error", (json?.optString("error", "")?.takeIf { it.isNotEmpty() }) ?: r.optString("error", "HTTP " + r.optInt("status", 0)))
            return result
        }
        result.put("ok", true)
        result.put("payload", json.optJSONObject("payload"))
        return result
    }

    private fun lanPushDataSync(deviceId: String): JSONObject {
        val result = JSONObject()
        val payload = collectSyncPayload()
        val r = lanRequestDeviceSync(deviceId, "POST", "/data", payload, 15000)
        val json = r.optJSONObject("json")
        if (!r.optBoolean("ok", false) || json == null || !json.optBoolean("ok", false)) {
            result.put("ok", false)
            result.put("error", (json?.optString("error", "")?.takeIf { it.isNotEmpty() }) ?: r.optString("error", "HTTP " + r.optInt("status", 0)))
            return result
        }
        result.put("ok", true)
        result.put("result", json.opt("result"))
        return result
    }

    private fun lanGetTabsSync(deviceId: String): JSONObject {
        val result = JSONObject()
        val r = lanRequestDeviceSync(deviceId, "GET", "/tabs", null, 5000)
        val json = r.optJSONObject("json")
        if (!r.optBoolean("ok", false) || json == null || !json.optBoolean("ok", false)) {
            result.put("ok", false)
            result.put("error", (json?.optString("error", "")?.takeIf { it.isNotEmpty() }) ?: r.optString("error", "HTTP " + r.optInt("status", 0)))
            return result
        }
        result.put("ok", true)
        result.put("tabs", json.optJSONArray("tabs") ?: JSONArray())
        return result
    }

    private fun lanPushConflictListSync(deviceId: String): JSONObject {
        val result = JSONObject()
        val existing = readConflicts()
        if (existing.length() == 0) {
            result.put("ok", true)
            result.put("skipped", true)
            return result
        }
        val single = existing.optJSONObject(0)
        if (single == null || single.optJSONArray("items") == null) {
            result.put("ok", true)
            result.put("skipped", true)
            return result
        }
        val r = lanRequestDeviceSync(deviceId, "POST", "/conflict-list", single, 5000)
        val json = r.optJSONObject("json")
        if (!r.optBoolean("ok", false) || json == null || !json.optBoolean("ok", false)) {
            result.put("ok", false)
            result.put("error", (json?.optString("error", "")?.takeIf { it.isNotEmpty() }) ?: r.optString("error", "HTTP " + r.optInt("status", 0)))
            return result
        }
        result.put("ok", true)
        return result
    }

    private fun lanCloseTabSync(deviceId: String, tabId: Int): JSONObject {
        val result = JSONObject()
        val body = JSONObject().put("tabId", tabId)
        val r = lanRequestDeviceSync(deviceId, "POST", "/tabs/close", body, 5000)
        val json = r.optJSONObject("json")
        if (!r.optBoolean("ok", false) || json == null || !json.optBoolean("ok", false)) {
            result.put("ok", false)
            result.put("error", (json?.optString("error", "")?.takeIf { it.isNotEmpty() }) ?: r.optString("error", "HTTP " + r.optInt("status", 0)))
            return result
        }
        result.put("ok", true)
        return result
    }

    private fun lanRemoveDeviceSync(deviceId: String): JSONArray {
        val list = readDevices()
        val newArr = JSONArray()
        for (i in 0 until list.length()) {
            val d = list.optJSONObject(i) ?: continue
            if (d.optString("id", "") != deviceId) newArr.put(d)
        }
        writeDevices(newArr)
        return newArr
    }

    private fun onLanAutoPush() {
        Thread {
            try {
                val list = readDevices()
                if (list.length() == 0) return@Thread
                val payload = collectSyncPayload()
                for (i in 0 until list.length()) {
                    val dev = list.optJSONObject(i) ?: continue
                    if (dev.has("autoSync") && !dev.optBoolean("autoSync", true)) continue
                    val host = dev.optString("host", "")
                    val port = dev.optInt("port", 0)
                    val token = dev.optString("token", "")
                    val r = lanHttpRequest(host, port, "POST", "/data", payload, token, 15000)
                    val json = r.optJSONObject("json")
                    if (!r.optBoolean("ok", false) || json == null || !json.optBoolean("ok", false)) {
                        Log.w("BrowserBridge", "[lan auto] push failed: " + ((json?.optString("error", "")) ?: r.optString("error", "unknown")))
                    }
                }
            } catch (e: Exception) {
                Log.w("BrowserBridge", "[lan auto] error: " + (e.message ?: "unknown"))
            }
        }.start()
    }

    private fun readLanConfig(): JSONObject {
        val s = prefs.getString("lan_config", "") ?: ""
        if (s.isBlank()) {
            val obj = JSONObject()
            obj.put("autoPush", false)
            obj.put("serverPort", 18080)
            obj.put("serverToken", "")
            obj.put("serverAutoStart", false)
            return obj
        }
        return try {
            val obj = JSONObject(s)
            if (!obj.has("autoPush")) obj.put("autoPush", false)
            if (!obj.has("serverPort")) obj.put("serverPort", 18080)
            if (!obj.has("serverToken")) obj.put("serverToken", "")
            if (!obj.has("serverAutoStart")) obj.put("serverAutoStart", false)
            obj
        } catch (e: Exception) {
            val obj = JSONObject()
            obj.put("autoPush", false)
            obj.put("serverPort", 18080)
            obj.put("serverToken", "")
            obj.put("serverAutoStart", false)
            obj
        }
    }

    private fun writeLanConfig(obj: JSONObject) {
        prefs.edit().putString("lan_config", obj.toString()).apply()
    }

    private fun readDevices(): JSONArray {
        val s = prefs.getString("devices", "[]") ?: "[]"
        return try { JSONArray(s) } catch (e: Exception) { JSONArray() }
    }

    private fun writeDevices(arr: JSONArray) {
        prefs.edit().putString("devices", arr.toString()).apply()
    }

    private fun readWebdav(): JSONObject {
        val s = prefs.getString("webdav", "") ?: ""
        if (s.isBlank()) {
            val obj = JSONObject()
            obj.put("url", "")
            obj.put("username", "")
            obj.put("password", "")
            obj.put("remoteDir", "portablebrowser/")
            obj.put("autoSync", false)
            return obj
        }
        return try { JSONObject(s) } catch (e: Exception) { JSONObject() }
    }

    private fun writeWebdav(obj: JSONObject) {
        prefs.edit().putString("webdav", obj.toString()).apply()
        startPeriodicSync()
    }

    private fun markSyncDirty() {
        try {
            val cfg = readWebdav()
            val lanCfg = readLanConfig()
            val webdavEnabled = cfg.optBoolean("autoSync", false) && cfg.optString("url", "").isNotBlank()
            var lanEnabled = false
            val devList = readDevices()
            for (i in 0 until devList.length()) {
                val d = devList.optJSONObject(i) ?: continue
                if (!d.has("autoSync") || d.optBoolean("autoSync", true)) { lanEnabled = true; break }
            }
            if (!webdavEnabled && !lanEnabled) return
            syncDirtyRunnable?.let { syncHandler.removeCallbacks(it) }
            val r = Runnable {
                onAutoSyncTick()
                try { onLanAutoPush() } catch (e: Exception) {}
            }
            syncDirtyRunnable = r
            syncHandler.postDelayed(r, 30 * 1000)
        } catch (e: Exception) {}
    }

    private fun startPeriodicSync() {
        periodicSyncRunnable?.let { syncHandler.removeCallbacks(it) }
        periodicSyncRunnable = null
        try {
            val cfg = readWebdav()
            if (!cfg.optBoolean("autoSync", false) || cfg.optString("url", "").isBlank()) return
            val r = object : Runnable {
                override fun run() {
                    onAutoSyncTick()
                    syncHandler.postDelayed(this, 10 * 60 * 1000)
                }
            }
            periodicSyncRunnable = r
            syncHandler.postDelayed(r, 10 * 60 * 1000)
        } catch (e: Exception) {}
    }

    private fun onAutoSyncTick() {
        try { webdavUploader?.invoke() } catch (e: Exception) {}
    }

    private fun triggerExitBackup() {
        try {
            val cfg = readWebdav()
            if (cfg.optString("url", "").isBlank()) return
            webdavUploaderSync?.invoke()
        } catch (e: Exception) {}
    }

    private fun collectSyncPayload(): JSONObject {
        val d = readDeviceInfo()
        val obj = JSONObject()
        obj.put("version", 1)
        obj.put("deviceId", d.optString("deviceId", ""))
        obj.put("deviceName", d.optString("deviceName", ""))
        obj.put("updatedAt", System.currentTimeMillis())
        val data = JSONObject()
        data.put("bookmarks", readBookmarks())
        data.put("history", readHistory())
        val sFull = readSettings()
        val sForSync = JSONObject()
        if (sFull.has("rate")) sForSync.put("rate", sFull.opt("rate"))
        if (sFull.has("blockSize")) sForSync.put("blockSize", sFull.opt("blockSize"))
        if (sFull.has("scrollRatio")) sForSync.put("scrollRatio", sFull.opt("scrollRatio"))
        data.put("settings", sForSync)
        obj.put("data", data)
        obj.put("resolvedKeys", getResolvedKeyTags())
        return obj
    }

    private fun buildSyncFileName(): String {
        val d = readDeviceInfo()
        val name = d.optString("deviceName", "device").replace(Regex("[^a-zA-Z0-9\\u4e00-\\u9fa5_-]"), "_")
        val ts = java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US).format(java.util.Date())
        return "portablebrowser-$name-$ts.json"
    }

    private fun exportSyncFileToDownloads(json: String): Pair<Boolean, String> {
        val fileName = buildSyncFileName()
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = contentResolver
                val values = android.content.ContentValues().apply {
                    put(android.provider.MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(android.provider.MediaStore.Downloads.MIME_TYPE, "application/json")
                    put(android.provider.MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = resolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri == null) return Pair(false, "无法创建文件")
                resolver.openOutputStream(uri)?.use { os -> os.write(json.toByteArray(Charsets.UTF_8)) }
                Pair(true, "Downloads/$fileName")
            } else {
                val granted = checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) == android.content.pm.PackageManager.PERMISSION_GRANTED
                if (!granted) return Pair(false, "需要存储权限，请升级到 Android 10 或使用剪贴板导出")
                val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (!dir.exists()) dir.mkdirs()
                val file = java.io.File(dir, fileName)
                file.writeText(json, Charsets.UTF_8)
                Pair(true, "Downloads/$fileName")
            }
        } catch (e: Exception) {
            Log.e("BrowserBridge", "exportSyncFile failed", e)
            Pair(false, e.message ?: "导出失败")
        }
    }

    private val importFilePickerReq = 0x8901
    private var pendingImportJson = ""

    private fun compareBookmark(local: JSONObject, remote: JSONObject): List<String> {
        val diffs = mutableListOf<String>()
        if (local.optString("title", "") != remote.optString("title", "")) diffs.add("title")
        if (local.optString("parentId", "") != remote.optString("parentId", "")) diffs.add("parentId")
        val lt = local.optJSONArray("tags") ?: JSONArray()
        val rt = remote.optJSONArray("tags") ?: JSONArray()
        val ltStr = (0 until lt.length()).map { lt.optString(it, "") }.sorted().joinToString(",")
        val rtStr = (0 until rt.length()).map { rt.optString(it, "") }.sorted().joinToString(",")
        if (ltStr != rtStr) diffs.add("tags")
        return diffs
    }

    private fun compareHistory(local: JSONObject, remote: JSONObject): List<String> {
        val diffs = mutableListOf<String>()
        if (local.optString("title", "") != remote.optString("title", "")) diffs.add("title")
        if (local.optLong("visitedAt", 0) != remote.optLong("visitedAt", 0)) diffs.add("visitedAt")
        return diffs
    }

    private fun extractBookmarkOrder(arr: JSONArray): JSONObject {
        val result = JSONObject()
        val groups = mutableMapOf<String, JSONArray>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val id = item.optString("id", "")
            if (id.isEmpty()) continue
            val pid = item.optString("parentId", "")
            if (!groups.containsKey(pid)) groups[pid] = JSONArray()
            groups[pid]!!.put(id)
        }
        for ((k, v) in groups) result.put(k, v)
        return result
    }

    private fun detectOrderConflict(localArr: JSONArray, remoteArr: JSONArray): Boolean {
        val lo = extractBookmarkOrder(localArr)
        val ro = extractBookmarkOrder(remoteArr)
        val keys = mutableSetOf<String>()
        val it1 = lo.keys()
        while (it1.hasNext()) keys.add(it1.next())
        val it2 = ro.keys()
        while (it2.hasNext()) keys.add(it2.next())
        for (pid in keys) {
            val lList = mutableListOf<String>()
            val lArr2 = lo.optJSONArray(pid)
            if (lArr2 != null) for (i in 0 until lArr2.length()) lList.add(lArr2.optString(i, ""))
            val rList = mutableListOf<String>()
            val rArr2 = ro.optJSONArray(pid)
            if (rArr2 != null) for (i in 0 until rArr2.length()) rList.add(rArr2.optString(i, ""))
            if (lList.size < 2 || rList.size < 2) continue
            val rSet = rList.toSet()
            val lSet = lList.toSet()
            val lCommon = lList.filter { rSet.contains(it) }
            val rCommon = rList.filter { lSet.contains(it) }
            if (lCommon.size >= 2 && lCommon != rCommon) return true
        }
        return false
    }

    private fun applyBookmarkOrder(arr: JSONArray, orderObj: JSONObject): JSONArray {
        val groups = mutableMapOf<String, MutableList<JSONObject>>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val pid = item.optString("parentId", "")
            if (!groups.containsKey(pid)) groups[pid] = mutableListOf()
            groups[pid]!!.add(item)
        }
        val result = JSONArray()
        val rootOrder = mutableListOf<String>()
        val rootArr = orderObj.optJSONArray("")
        if (rootArr != null) for (i in 0 until rootArr.length()) rootOrder.add(rootArr.optString(i, ""))
        val rootItems = (groups[""] ?: mutableListOf()).toMutableList()
        for (id in rootOrder) {
            val found = rootItems.find { o -> o.optString("id", "") == id }
            if (found != null) { result.put(found); rootItems.remove(found) }
        }
        for (it in rootItems) result.put(it)
        for ((pid, items) in groups) {
            if (pid.isEmpty()) continue
            val order = mutableListOf<String>()
            val orderArr = orderObj.optJSONArray(pid)
            if (orderArr != null) for (i in 0 until orderArr.length()) order.add(orderArr.optString(i, ""))
            val remaining = items.toMutableList()
            for (id in order) {
                val found = remaining.find { o -> o.optString("id", "") == id }
                if (found != null) { result.put(found); remaining.remove(found) }
            }
            for (it in remaining) result.put(it)
        }
        return result
    }

    private fun mergeBookmarks(localArr: JSONArray, remoteArr: JSONArray, resolvedSet: Set<String>): Pair<JSONArray, MutableList<JSONObject>> {
        val result = JSONArray()
        for (i in 0 until localArr.length()) localArr.optJSONObject(i)?.let { result.put(it) }
        val conflicts = mutableListOf<JSONObject>()
        val byUrl = mutableMapOf<String, JSONObject>()
        for (i in 0 until localArr.length()) {
            val o = localArr.optJSONObject(i) ?: continue
            if (o.optString("type", "") == "bookmark" && o.optString("url", "").isNotEmpty()) byUrl[o.optString("url")] = o
        }
        val localIds = mutableSetOf<String>()
        for (i in 0 until localArr.length()) localArr.optJSONObject(i)?.let { localIds.add(it.optString("id", "")) }
        for (i in 0 until remoteArr.length()) {
            val rb = remoteArr.optJSONObject(i) ?: continue
            if (rb.optString("type", "") == "bookmark" && rb.optString("url", "").isNotEmpty()) {
                val lb = byUrl[rb.optString("url")]
                if (lb == null) {
                    result.put(rb)
                } else {
                    val diffs = compareBookmark(lb, rb)
                    if (diffs.isNotEmpty()) {
                        if (resolvedSet.contains("bookmark::" + rb.optString("url", ""))) {
                            for (j in 0 until result.length()) {
                                val cur = result.optJSONObject(j) ?: continue
                                if (cur.optString("type", "") == "bookmark" && cur.optString("url", "") == rb.optString("url", "")) {
                                    result.put(j, rb)
                                    break
                                }
                            }
                        } else {
                            val c = JSONObject()
                            c.put("type", "bookmark")
                            c.put("key", rb.optString("url", ""))
                            c.put("reason", diffs.joinToString(", "))
                            c.put("local", lb)
                            c.put("remote", rb)
                            conflicts.add(c)
                        }
                    }
                }
            }
        }
        for (i in 0 until remoteArr.length()) {
            val rf = remoteArr.optJSONObject(i) ?: continue
            if (rf.optString("type", "") == "folder" && !localIds.contains(rf.optString("id", ""))) {
                result.put(rf)
            }
        }
        try {
            if (resolvedSet.contains("bookmark-order::__bookmark_order__")) {
                try {
                    val reordered = applyBookmarkOrder(result, extractBookmarkOrder(remoteArr))
                    while (result.length() > 0) result.remove(0)
                    for (k in 0 until reordered.length()) result.put(reordered.get(k))
                } catch (e: Exception) {}
            } else if (detectOrderConflict(localArr, remoteArr)) {
                val c = JSONObject()
                c.put("type", "bookmark-order")
                c.put("key", "__bookmark_order__")
                c.put("reason", "书签排序不一致")
                val localObj = JSONObject()
                localObj.put("order", extractBookmarkOrder(localArr))
                val remoteObj = JSONObject()
                remoteObj.put("order", extractBookmarkOrder(remoteArr))
                c.put("local", localObj)
                c.put("remote", remoteObj)
                conflicts.add(c)
            }
        } catch (e: Exception) {}
        return Pair(result, conflicts)
    }

    private fun mergeHistory(localArr: JSONArray, remoteArr: JSONArray, resolvedSet: Set<String>): Pair<JSONArray, MutableList<JSONObject>> {
        val result = JSONArray()
        for (i in 0 until localArr.length()) localArr.optJSONObject(i)?.let { result.put(it) }
        val conflicts = mutableListOf<JSONObject>()
        val byKey = mutableMapOf<String, JSONObject>()
        for (i in 0 until localArr.length()) {
            val o = localArr.optJSONObject(i) ?: continue
            byKey[(o.optString("url", "")) + "|" + o.optLong("visitedAt", 0)] = o
        }
        for (i in 0 until remoteArr.length()) {
            val rh = remoteArr.optJSONObject(i) ?: continue
            val key = (rh.optString("url", "")) + "|" + rh.optLong("visitedAt", 0)
            val lh = byKey[key]
            if (lh == null) {
                result.put(rh)
            } else {
                val diffs = compareHistory(lh, rh)
                if (diffs.isNotEmpty()) {
                    if (resolvedSet.contains("history::" + key)) {
                        for (j in 0 until result.length()) {
                            val cur = result.optJSONObject(j) ?: continue
                            val ck = cur.optString("url", "") + "|" + cur.optLong("visitedAt", 0)
                            if (ck == key) { result.put(j, rh); break }
                        }
                    } else {
                        val c = JSONObject()
                        c.put("type", "history")
                        c.put("key", key)
                        c.put("reason", diffs.joinToString(", "))
                        c.put("local", lh)
                        c.put("remote", rh)
                        conflicts.add(c)
                    }
                }
            }
        }
        return Pair(result, conflicts)
    }

    private fun mergeSettings(local: JSONObject, remote: JSONObject): Pair<JSONObject, MutableList<JSONObject>> {
        val conflicts = mutableListOf<JSONObject>()
        val diffs = mutableListOf<String>()
        val keys = listOf("rate", "blockSize", "scrollRatio")
        for (k in keys) {
            if (local.optString(k, "") != remote.optString(k, "")) diffs.add(k)
        }
        if (diffs.isNotEmpty()) {
            val c = JSONObject()
            c.put("type", "settings")
            c.put("key", "settings")
            c.put("reason", diffs.joinToString(", "))
            c.put("local", local)
            c.put("remote", remote)
            conflicts.add(c)
        }
        return Pair(local, conflicts)
    }

    private fun commitConflictsSync(): JSONObject {
        val result = JSONObject()
        try {
            val existing = readConflicts()
            if (existing.length() == 0) {
                result.put("ok", true)
                result.put("skipped", true)
                return result
            }
            val single = existing.optJSONObject(0)
            if (single == null) {
                result.put("ok", true)
                result.put("skipped", true)
                return result
            }
            val items = single.optJSONArray("items") ?: JSONArray()
            val resolvedItems = JSONArray()
            for (i in 0 until items.length()) {
                val it = items.optJSONObject(i) ?: continue
                val r = if (it.isNull("resolved")) "" else it.optString("resolved", "")
                if (r == "local" || r == "remote") resolvedItems.put(it)
            }
            if (resolvedItems.length() == 0) {
                result.put("ok", true)
                result.put("skipped", true)
                return result
            }
            val devList = readDevices()
            var anyTried = false
            var anySuccess = false
            val payload = collectSyncPayload()
            for (i in 0 until devList.length()) {
                val dev = devList.optJSONObject(i) ?: continue
                val host = dev.optString("host", "")
                val port = dev.optInt("port", 0)
                val token = dev.optString("token", "")
                if (host.isEmpty() || port <= 0 || token.isEmpty()) continue
                anyTried = true
                val r = lanHttpRequest(host, port, "POST", "/data", payload, token, 15000)
                val json = r.optJSONObject("json")
                if (r.optBoolean("ok", false) && json != null && json.optBoolean("ok", false)) {
                    anySuccess = true
                }
            }
            if (!anyTried || anySuccess) {
                val remaining = JSONArray()
                for (i in 0 until items.length()) {
                    val it = items.optJSONObject(i) ?: continue
                    val r = if (it.isNull("resolved")) "" else it.optString("resolved", "")
                    if (r == "local" || r == "remote") {
                        if (it.has("localBackup")) it.remove("localBackup")
                    } else {
                        remaining.put(it)
                    }
                }
                if (remaining.length() == 0) {
                    writeConflicts(JSONArray())
                } else {
                    single.put("items", remaining)
                    val wrapper = JSONArray()
                    wrapper.put(single)
                    writeConflicts(wrapper)
                }
                result.put("ok", true)
                result.put("pruned", true)
                return result
            }
            for (i in 0 until resolvedItems.length()) {
                val it = resolvedItems.optJSONObject(i) ?: continue
                val r = it.optString("resolved", "")
                val backupObj = it.opt("localBackup")
                val t = it.optString("type", "")
                val key = it.optString("key", "")
                if (r == "remote") {
                    if (t == "bookmark" && backupObj is JSONObject) {
                        val bms = readBookmarks()
                        for (j in 0 until bms.length()) {
                            val b = bms.optJSONObject(j) ?: continue
                            if (b.optString("type", "") == "bookmark" && b.optString("url", "") == key) {
                                bms.put(j, backupObj)
                                break
                            }
                        }
                        writeBookmarks(bms)
                    } else if (t == "history" && backupObj is JSONObject) {
                        val hist = readHistory()
                        val hk0 = backupObj.optString("url", "") + "|" + backupObj.optLong("visitedAt", 0)
                        for (j in 0 until hist.length()) {
                            val h = hist.optJSONObject(j) ?: continue
                            val hk = h.optString("url", "") + "|" + h.optLong("visitedAt", 0)
                            if (hk == hk0) { hist.put(j, backupObj); break }
                        }
                        writeHistory(hist)
                    } else if (t == "settings" && backupObj is JSONObject) {
                        writeSettings(backupObj)
                        applySavedTtsRate()
                    } else if (t == "bookmark-order" && backupObj is JSONArray) {
                        writeBookmarks(backupObj)
                    }
                }
                it.put("resolved", JSONObject.NULL)
                if (it.has("localBackup")) it.remove("localBackup")
            }
            writeConflicts(existing)
            result.put("ok", false)
            result.put("error", "推送失败，已回滚")
            result.put("rolledBack", resolvedItems.length())
            return result
        } catch (e: Exception) {
            result.put("ok", false)
            result.put("error", e.message ?: "提交失败")
            return result
        }
    }

    private fun autoCleanResolvedConflicts() {
        try {
            val existing = readConflicts()
            if (existing.length() == 0) return
            val curBm = readBookmarks()
            val curHist = readHistory()
            val curSett = readSettings()
            val newList = JSONArray()
            for (i in 0 until existing.length()) {
                val entry = existing.optJSONObject(i) ?: continue
                val items = entry.optJSONArray("items") ?: continue
                val remaining = JSONArray()
                for (j in 0 until items.length()) {
                    val item = items.optJSONObject(j) ?: continue
                    val resolved = if (item.isNull("resolved")) "" else item.optString("resolved", "")
                    if (resolved == "local" || resolved == "remote") { remaining.put(item); continue }
                    var consistent = false
                    val type = item.optString("type", "")
                    val remote = item.optJSONObject("remote")
                    if (type == "bookmark" && remote != null) {
                        val key = item.optString("key", "")
                        for (k in 0 until curBm.length()) {
                            val cur = curBm.optJSONObject(k) ?: continue
                            if (cur.optString("type", "") == "bookmark" && cur.optString("url", "") == key) {
                                val rTags = remote.optJSONArray("tags") ?: JSONArray()
                                val rList = (0 until rTags.length()).map { rTags.optString(it, "") }.sorted()
                                val cTags = cur.optJSONArray("tags") ?: JSONArray()
                                val cList = (0 until cTags.length()).map { cTags.optString(it, "") }.sorted()
                                if (remote.optString("title", "") == cur.optString("title", "") &&
                                    remote.optString("parentId", "") == cur.optString("parentId", "") &&
                                    rList == cList) consistent = true
                                break
                            }
                        }
                    } else if (type == "history" && remote != null) {
                        val key = item.optString("key", "")
                        for (k in 0 until curHist.length()) {
                            val cur = curHist.optJSONObject(k) ?: continue
                            val ck = cur.optString("url", "") + "|" + cur.optLong("visitedAt", 0)
                            if (ck == key && cur.optString("title", "") == remote.optString("title", "")) { consistent = true; break }
                        }
                    } else if (type == "settings" && remote != null) {
                        val keys = listOf("rate", "blockSize", "scrollRatio")
                        var all = true
                        for (k in keys) if (curSett.optString(k, "") != remote.optString(k, "")) { all = false; break }
                        if (all) consistent = true
                    } else if (type == "bookmark-order" && remote != null) {
                        val rOrder = remote.optJSONObject("order") ?: JSONObject()
                        val cOrder = extractBookmarkOrder(curBm)
                        var allSame = true
                        val it = rOrder.keys()
                        while (it.hasNext()) {
                            val pid = it.next()
                            val rArr = rOrder.optJSONArray(pid) ?: JSONArray()
                            val cArr = cOrder.optJSONArray(pid) ?: JSONArray()
                            val rList = (0 until rArr.length()).map { idx -> rArr.optString(idx, "") }
                            val cList = (0 until cArr.length()).map { idx -> cArr.optString(idx, "") }
                            val rSet = rList.toSet()
                            val cSet = cList.toSet()
                            val rCommon = rList.filter { cSet.contains(it) }
                            val cCommon = cList.filter { rSet.contains(it) }
                            if (rCommon != cCommon) { allSame = false; break }
                        }
                        if (allSame) consistent = true
                    }
                    if (!consistent) remaining.put(item)
                }
                if (remaining.length() > 0) { entry.put("items", remaining); newList.put(entry) }
            }
            writeConflicts(newList)
        } catch (e: Exception) {}
    }

    private fun applySyncPayload(payload: JSONObject, mode: String, source: String): JSONObject {
        val result = JSONObject()
        try {
            val data = payload.optJSONObject("data")
            if (data == null) { result.put("ok", false); result.put("error", "导入数据格式无效"); return result }
            val incBm = data.optJSONArray("bookmarks") ?: JSONArray()
            val incHist = data.optJSONArray("history") ?: JSONArray()
            val incSett = data.optJSONObject("settings") ?: JSONObject()
            if (mode == "overwrite") {
                writeBookmarks(incBm)
                writeHistory(incHist)
                val curSett = readSettings()
                val mergedSett = JSONObject()
                val it1 = curSett.keys()
                while (it1.hasNext()) { val k = it1.next(); mergedSett.put(k, curSett.opt(k)) }
                val it2 = incSett.keys()
                while (it2.hasNext()) { val k = it2.next(); mergedSett.put(k, incSett.opt(k)) }
                mergedSett.put("voiceName", curSett.optString("voiceName", ""))
                writeSettings(mergedSett)
                applySavedTtsRate()
                result.put("ok", true)
                result.put("mode", "overwrite")
                val stats = JSONObject()
                stats.put("bookmarks", incBm.length())
                stats.put("history", incHist.length())
                result.put("stats", stats)
                result.put("conflicts", JSONArray())
                return result
            }
            val localBm = readBookmarks()
            val localHist = readHistory()
            val localSett = readSettings()
            val resolvedSet = mutableSetOf<String>()
            val incResolved = payload.optJSONArray("resolvedKeys")
            if (incResolved != null) {
                for (i in 0 until incResolved.length()) {
                    val t = incResolved.optString(i, "")
                    if (t.isNotEmpty()) resolvedSet.add(t)
                }
            }
            val (mergedBm, bmConf) = mergeBookmarks(localBm, incBm, resolvedSet)
            val (mergedHist, histConf) = mergeHistory(localHist, incHist, resolvedSet)
            val (_, settConf) = mergeSettings(localSett, incSett)
            writeBookmarks(mergedBm)
            writeHistory(mergedHist)
            try { autoCleanResolvedConflicts() } catch (e: Exception) {}
            try {
                if (resolvedSet.isNotEmpty()) {
                    val existingConf = readConflicts()
                    if (existingConf.length() > 0) {
                        val single0 = existingConf.optJSONObject(0)
                        if (single0 != null) {
                            val items0 = single0.optJSONArray("items") ?: JSONArray()
                            val remaining0 = JSONArray()
                            for (i in 0 until items0.length()) {
                                val it0 = items0.optJSONObject(i) ?: continue
                                val tag = it0.optString("type", "") + "::" + it0.optString("key", "")
                                if (!resolvedSet.contains(tag)) remaining0.put(it0)
                            }
                            if (remaining0.length() == 0) {
                                writeConflicts(JSONArray())
                            } else if (remaining0.length() != items0.length()) {
                                single0.put("items", remaining0)
                                val wrapper0 = JSONArray()
                                wrapper0.put(single0)
                                writeConflicts(wrapper0)
                            }
                        }
                    }
                }
            } catch (e: Exception) {}
            val allConf = bmConf + histConf + settConf
            try {
                if (mergedBm.length() != localBm.length() || mergedHist.length() != localHist.length()) {
                    markSyncDirty()
                }
            } catch (e: Exception) {}
            if (allConf.isNotEmpty()) {
                val entry = JSONObject()
                entry.put("id", System.currentTimeMillis())
                entry.put("source", source)
                entry.put("createdAt", System.currentTimeMillis())
                val items = JSONArray()
                for (c in allConf) {
                    val it = JSONObject()
                    it.put("id", "ci_" + java.util.UUID.randomUUID().toString().take(8))
                    it.put("type", c.optString("type", ""))
                    it.put("key", c.optString("key", ""))
                    it.put("reason", c.optString("reason", ""))
                    it.put("local", c.opt("local"))
                    it.put("remote", c.opt("remote"))
                    it.put("resolved", JSONObject.NULL)
                    items.put(it)
                }
                entry.put("items", items)
                val newList = JSONArray()
                newList.put(entry)
                writeConflicts(newList)
            }
            result.put("ok", true)
            result.put("mode", "merge")
            val stats = JSONObject()
            stats.put("bookmarks", mergedBm.length())
            stats.put("history", mergedHist.length())
            result.put("stats", stats)
            val confSummary = JSONArray()
            for (c in allConf) {
                val s = JSONObject()
                s.put("type", c.optString("type", ""))
                s.put("key", c.optString("key", ""))
                s.put("reason", c.optString("reason", ""))
                confSummary.put(s)
            }
            result.put("conflicts", confSummary)
            return result
        } catch (e: Exception) {
            result.put("ok", false)
            result.put("error", e.message ?: "导入失败")
            return result
        }
    }

    private fun getResolvedKeyTags(): JSONArray {
        val out = JSONArray()
        val list = readConflicts()
        if (list.length() == 0) return out
        val single = list.optJSONObject(0) ?: return out
        val items = single.optJSONArray("items") ?: return out
        for (i in 0 until items.length()) {
            val it = items.optJSONObject(i) ?: continue
            val resolved = if (it.isNull("resolved")) "" else it.optString("resolved", "")
            if ((resolved == "local" || resolved == "remote") && it.optString("type", "").isNotEmpty() && it.optString("key", "").isNotEmpty()) {
                out.put(it.optString("type", "") + "::" + it.optString("key", ""))
            }
        }
        return out
    }

    private fun readConflicts(): JSONArray {
        val s = prefs.getString("conflicts", "") ?: ""
        if (s.isBlank()) return JSONArray()
        return try {
            val parsed = org.json.JSONTokener(s).nextValue()
            if (parsed is JSONObject) {
                if (parsed.optJSONArray("items") != null) {
                    val arr = JSONArray()
                    arr.put(parsed)
                    arr
                } else JSONArray()
            } else if (parsed is JSONArray) {
                parsed
            } else JSONArray()
        } catch (e: Exception) { JSONArray() }
    }

    private fun writeConflicts(arr: JSONArray) {
        try {
            if (arr.length() == 0) {
                prefs.edit().remove("conflicts").apply()
                return
            }
            val first = arr.optJSONObject(0)
            if (first == null) {
                prefs.edit().remove("conflicts").apply()
                return
            }
            prefs.edit().putString("conflicts", first.toString()).apply()
        } catch (e: Exception) {}
    }

    private fun pruneResolvedConflicts(): JSONArray {
        val list = readConflicts()
        val result = JSONArray()
        for (i in 0 until list.length()) {
            val entry = list.optJSONObject(i) ?: continue
            val items = entry.optJSONArray("items") ?: JSONArray()
            val remaining = JSONArray()
            for (j in 0 until items.length()) {
                val it = items.optJSONObject(j) ?: continue
                val resolved = if (it.isNull("resolved")) "" else it.optString("resolved", "")
                if (resolved != "local" && resolved != "remote") remaining.put(it)
            }
            if (remaining.length() > 0) {
                entry.put("items", remaining)
                result.put(entry)
            }
        }
        writeConflicts(result)
        return result
    }

    // ── WebDAV 客户端（同步方法，必须在后台线程调用）──
    private fun buildWebdavUrl(cfg: JSONObject, suffix: String?): String {
        var base = cfg.optString("url", "").trim()
        if (base.isEmpty()) return ""
        if (!base.endsWith("/")) base += "/"
        var dir = cfg.optString("remoteDir", "portablebrowser/").trim()
        while (dir.startsWith("/")) dir = dir.substring(1)
        if (dir.isNotEmpty() && !dir.endsWith("/")) dir += "/"
        val s = (suffix ?: "").replace(Regex("^/+"), "")
        return base + dir + s
    }

    private fun webdavRequestSync(cfg: JSONObject, method: String, fullUrl: String, body: String?, extraHeaders: Map<String, String>?): Triple<Boolean, Int, String> {
        return try {
            val client = okhttp3.OkHttpClient.Builder()
                .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
                .build()
            val auth = android.util.Base64.encodeToString(
                (cfg.optString("username", "") + ":" + cfg.optString("password", "")).toByteArray(Charsets.UTF_8),
                android.util.Base64.NO_WRAP
            )
            val mediaType = try { okhttp3.MediaType.parse("application/json; charset=utf-8") } catch (e: Exception) { null }
            val reqBody = if (body != null) okhttp3.RequestBody.create(mediaType, body) else null
            val builder = okhttp3.Request.Builder()
                .url(fullUrl)
                .method(method, reqBody)
                .header("Authorization", "Basic $auth")
                .header("User-Agent", "PortableBrowser/0.4")
            extraHeaders?.forEach { (k, v) -> builder.header(k, v) }
            val response = client.newCall(builder.build()).execute()
            val status = response.code()
            val text = try { response.body()?.string() ?: "" } catch (e: Exception) { "" }
            response.close()
            Log.d("BrowserBridge", "[webdav] " + method + " " + fullUrl + " -> " + status)
            Triple(status in 200..299, status, text)
        } catch (e: Exception) {
            Log.w("BrowserBridge", "[webdav] request error: " + (e.message ?: "unknown"))
            Triple(false, 0, e.message ?: "网络错误")
        }
    }

    private fun webdavEnsureDir(cfg: JSONObject, suffix: String?): Boolean {
        val url = buildWebdavUrl(cfg, suffix)
        if (url.isEmpty()) return false
        val (ok, status, _) = webdavRequestSync(cfg, "MKCOL", url, null, null)
        return ok || status == 405 || status == 301 || status == 409
    }

    private fun webdavTestSync(): JSONObject {
        val result = JSONObject()
        try {
            val cfg = readWebdav()
            val base = cfg.optString("url", "").trim()
            if (base.isEmpty()) {
                result.put("ok", false)
                result.put("error", "未配置服务器地址")
                return result
            }
            val baseUrl = if (base.endsWith("/")) base else "$base/"
            val (ok, status, _) = webdavRequestSync(cfg, "PROPFIND", baseUrl, null, mapOf("Depth" to "0"))
            if (ok) {
                result.put("ok", true)
            } else if (status == 401 || status == 403) {
                result.put("ok", false)
                result.put("error", "认证失败（用户名或密码错误）")
            } else if (status == 404) {
                result.put("ok", false)
                result.put("error", "路径不存在（404）")
            } else {
                result.put("ok", false)
                result.put("error", "连接失败（HTTP " + status + "）")
            }
        } catch (e: Exception) {
            result.put("ok", false)
            result.put("error", e.message ?: "测试失败")
        }
        return result
    }

    private fun webdavUploadSync(): JSONObject {
        val result = JSONObject()
        try {
            val cfg = readWebdav()
            if (cfg.optString("url", "").trim().isEmpty()) {
                result.put("ok", false)
                result.put("error", "未配置 WebDAV")
                return result
            }
            if (!webdavEnsureDir(cfg, "")) {
                result.put("ok", false)
                result.put("error", "无法创建远端目录")
                return result
            }
            if (!webdavEnsureDir(cfg, "devices/")) {
                result.put("ok", false)
                result.put("error", "无法创建 devices 目录")
                return result
            }
            val d = readDeviceInfo()
            val deviceId = d.optString("deviceId", "unknown")
            val safeName = d.optString("deviceName", "device").replace(Regex("[^a-zA-Z0-9\\u4e00-\\u9fa5_-]"), "_")
            val safeId = deviceId.take(16)
            val fileName = "${safeName}__${safeId}.json"
            val payload = collectSyncPayload()
            val body = payload.toString(2)
            val url = buildWebdavUrl(cfg, "devices/$fileName")
            val (ok, status, _) = webdavRequestSync(cfg, "PUT", url, body, mapOf("Content-Type" to "application/json"))
            if (ok) {
                result.put("ok", true)
                result.put("url", url)
                result.put("deviceId", deviceId)
            } else {
                result.put("ok", false)
                result.put("error", "上传失败（HTTP " + status + "）")
            }
        } catch (e: Exception) {
            result.put("ok", false)
            result.put("error", e.message ?: "上传失败")
        }
        return result
    }

    private fun webdavListDevicesSync(): JSONObject {
        val result = JSONObject()
        try {
            val cfg = readWebdav()
            if (cfg.optString("url", "").trim().isEmpty()) {
                result.put("ok", false)
                result.put("error", "未配置 WebDAV")
                return result
            }
            val url = buildWebdavUrl(cfg, "devices/")
            val (ok, status, body) = webdavRequestSync(cfg, "PROPFIND", url, null, mapOf("Depth" to "1"))
            if (!ok) {
                result.put("ok", false)
                result.put("error", "列目录失败（HTTP " + status + "）")
                return result
            }
            val devices = JSONArray()
            val self = readDeviceInfo().optString("deviceId", "").take(16)
            val re = Regex("<(?:[a-zA-Z0-9]+:)?href>([^<]+)</(?:[a-zA-Z0-9]+:)?href>")
            val matches = re.findAll(body)
            val seen = mutableSetOf<String>()
            for (m in matches) {
                val href = m.groupValues[1]
                if (!href.endsWith(".json")) continue
                val name = try { java.net.URLDecoder.decode(href.split("/").lastOrNull() ?: "", "UTF-8") } catch (e: Exception) { href.split("/").lastOrNull() ?: "" }
                if (!name.endsWith(".json")) continue
                val stem = name.substring(0, name.length - 5)
                val parts = stem.split("__")
                val deviceName = if (parts.size >= 2) parts[0] else ""
                val deviceId = if (parts.size >= 2) parts.drop(1).joinToString("__") else stem
                if (deviceId.isEmpty() || seen.contains(deviceId)) continue
                seen.add(deviceId)
                val obj = JSONObject()
                obj.put("deviceId", deviceId)
                obj.put("deviceName", if (deviceName.isNotEmpty()) deviceName else deviceId.take(8))
                obj.put("fileName", name)
                obj.put("href", href)
                obj.put("isSelf", deviceId == self)
                devices.put(obj)
            }
            result.put("ok", true)
            result.put("devices", devices)
        } catch (e: Exception) {
            result.put("ok", false)
            result.put("error", e.message ?: "列目录失败")
        }
        return result
    }

    private fun webdavPullSync(deviceId: String?, fileName: String?): JSONObject {
        val result = JSONObject()
        try {
            if (deviceId.isNullOrBlank() && fileName.isNullOrBlank()) {
                result.put("ok", false)
                result.put("error", "设备 ID 为空")
                return result
            }
            val cfg = readWebdav()
            if (cfg.optString("url", "").trim().isEmpty()) {
                result.put("ok", false)
                result.put("error", "未配置 WebDAV")
                return result
            }
            val fname = if (!fileName.isNullOrBlank()) fileName else "$deviceId.json"
            val url = buildWebdavUrl(cfg, "devices/$fname")
            val (ok, status, body) = webdavRequestSync(cfg, "GET", url, null, null)
            if (!ok) {
                result.put("ok", false)
                result.put("error", "下载失败（HTTP " + status + "）")
                return result
            }
            val payload = JSONObject(body)
            result.put("ok", true)
            result.put("payload", payload)
        } catch (e: Exception) {
            result.put("ok", false)
            result.put("error", "解析失败：" + (e.message ?: "未知"))
        }
        return result
    }

    private fun setupWebdavUploaders() {
        webdavUploader = {
            Thread {
                try {
                    val cfg = readWebdav()
                    if (cfg.optString("url", "").trim().isNotEmpty()) {
                        val r = webdavUploadSync()
                        if (!r.optBoolean("ok", false)) Log.w("BrowserBridge", "[webdav auto] " + r.optString("error", "failed"))
                    }
                } catch (e: Exception) {
                    Log.w("BrowserBridge", "[webdav auto] error: " + (e.message ?: "unknown"))
                }
            }.start()
        }
        webdavUploaderSync = {
            Thread {
                try {
                    val cfg = readWebdav()
                    if (cfg.optString("url", "").trim().isNotEmpty()) {
                        val r = webdavUploadSync()
                        if (!r.optBoolean("ok", false)) Log.w("BrowserBridge", "[webdav exit] " + r.optString("error", "failed"))
                    }
                } catch (e: Exception) {
                    Log.w("BrowserBridge", "[webdav exit] error: " + (e.message ?: "unknown"))
                }
            }.start()
        }
    }

    private fun readTabLinks(): JSONArray {
        val s = prefs.getString("tab_links", "[]") ?: "[]"
        return try { JSONArray(s) } catch (e: Exception) { JSONArray() }
    }
    private fun writeTabLinks(arr: JSONArray) {
        prefs.edit().putString("tab_links", arr.toString()).apply()
    }
    private fun addTabLink(localTabId: Int, link: JSONObject?) {
        if (link == null) return
        val remoteDeviceId = link.optString("remoteDeviceId", "")
        val remoteTabId = link.optInt("remoteTabId", 0)
        if (remoteDeviceId.isEmpty() || remoteTabId <= 0) return
        val list = readTabLinks()
        val newList = JSONArray()
        for (i in 0 until list.length()) {
            val l = list.optJSONObject(i) ?: continue
            if (l.optInt("localTabId", 0) != localTabId) newList.put(l)
        }
        val e = JSONObject()
        e.put("localTabId", localTabId)
        e.put("remoteDeviceId", remoteDeviceId)
        e.put("remoteTabId", remoteTabId)
        e.put("remoteUrl", link.optString("remoteUrl", ""))
        e.put("createdAt", System.currentTimeMillis())
        newList.put(e)
        writeTabLinks(newList)
    }
    private fun removeTabLink(localTabId: Int) {
        val list = readTabLinks()
        val newList = JSONArray()
        for (i in 0 until list.length()) {
            val l = list.optJSONObject(i) ?: continue
            if (l.optInt("localTabId", 0) != localTabId) newList.put(l)
        }
        if (newList.length() != list.length()) writeTabLinks(newList)
    }
    private fun getTabLinkByLocalId(localTabId: Int): JSONObject? {
        val list = readTabLinks()
        for (i in 0 until list.length()) {
            val l = list.optJSONObject(i) ?: continue
            if (l.optInt("localTabId", 0) == localTabId) return l
        }
        return null
    }

    private fun readSettings(): JSONObject {
        val s = prefs.getString("settings", "{}") ?: "{}"
        return try { JSONObject(s) } catch (e: Exception) { JSONObject() }
    }

    private fun writeSettings(obj: JSONObject) {
        prefs.edit().putString("settings", obj.toString()).apply()
        markSyncDirty()
    }

    private fun readBookmarks(): JSONArray {
        val s = prefs.getString("bookmarks", "[]") ?: "[]"
        return try {
            val arr = JSONArray(s)
            if (arr.length() == 0) return arr
            scanBookmarkIds(arr)
            var needsUpgrade = false
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                if (!o.has("type")) { needsUpgrade = true; break }
            }
            if (needsUpgrade) {
                Log.w("BrowserBridge", "[readBookmarks] upgrading " + arr.length() + " items (some without type)")
                try {
                    val ts = java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US).format(java.util.Date())
                    prefs.edit().putString("bookmarks_pre_upgrade_" + ts, s).apply()
                } catch (e: Exception) {}
                val newArr = JSONArray()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    if (!o.has("type")) {
                        val entry = JSONObject()
                        entry.put("type", "bookmark")
                        entry.put("id", "b_" + (nextBookmarkId++))
                        entry.put("title", o.optString("title", o.optString("url", "")))
                        entry.put("url", o.optString("url", ""))
                        entry.put("parentId", JSONObject.NULL)
                        entry.put("tags", JSONArray())
                        val addedAt = if (o.has("addedAt")) o.optLong("addedAt", System.currentTimeMillis()) else System.currentTimeMillis()
                        entry.put("addedAt", addedAt)
                        newArr.put(entry)
                    } else {
                        newArr.put(o)
                    }
                }
                writeBookmarks(newArr)
                return newArr
            }
            arr
        } catch (e: Exception) {
            Log.e("BrowserBridge", "[readBookmarks] parse failed: " + e.message, e)
            JSONArray()
        }
    }

    private fun scanBookmarkIds(arr: JSONArray) {
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("id", "")
            val type = obj.optString("type", "")
            if (type == "bookmark" && id.startsWith("b_")) {
                val n = id.substring(2).toIntOrNull() ?: 0
                if (n >= nextBookmarkId) nextBookmarkId = n + 1
            }
            if (type == "folder" && id.startsWith("f_")) {
                val n = id.substring(2).toIntOrNull() ?: 0
                if (n >= nextFolderId) nextFolderId = n + 1
            }
        }
    }

    private fun collectDescendantIds(arr: JSONArray, folderId: String): MutableSet<String> {
        val set = mutableSetOf(folderId)
        val queue = ArrayDeque<String>()
        queue.add(folderId)
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                if (obj.optString("parentId", "") == cur) {
                    val cid = obj.optString("id", "")
                    if (cid.isNotEmpty() && !set.contains(cid)) {
                        set.add(cid)
                        if (obj.optString("type", "") == "folder") queue.add(cid)
                    }
                }
            }
        }
        return set
    }

    private fun isDescendantFolder(arr: JSONArray, ancestorId: String, nodeId: String): Boolean {
        if (ancestorId.isBlank() || nodeId.isBlank()) return false
        if (ancestorId == nodeId) return true
        var parent = ""
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            if (obj.optString("id", "") == nodeId) { parent = obj.optString("parentId", ""); break }
        }
        while (parent.isNotEmpty()) {
            if (parent == ancestorId) return true
            var next = ""
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                if (obj.optString("id", "") == parent) { next = obj.optString("parentId", ""); break }
            }
            parent = next
        }
        return false
    }

    private fun addBookmarkFs(title: String?, url: String?, parentId: String?, tags: JSONArray?): JSONArray {
        val arr = readBookmarks()
        val id = "b_" + (nextBookmarkId++)
        val entry = JSONObject()
        entry.put("type", "bookmark")
        entry.put("id", id)
        entry.put("title", title ?: url ?: "")
        entry.put("url", url ?: "")
        if (parentId.isNullOrBlank()) entry.put("parentId", JSONObject.NULL) else entry.put("parentId", parentId)
        val tagArr = JSONArray()
        if (tags != null) {
            for (i in 0 until tags.length()) {
                val t = tags.optString(i, "")
                if (t.isNotBlank()) tagArr.put(t.trim())
            }
        }
        entry.put("tags", tagArr)
        entry.put("addedAt", System.currentTimeMillis())
        arr.put(entry)
        writeBookmarks(arr)
        return arr
    }

    private fun updateBookmarkFs(id: String, patchJson: String?): JSONArray {
        val arr = readBookmarks()
        val patch = try { if (patchJson.isNullOrBlank()) JSONObject() else JSONObject(patchJson) } catch (e: Exception) { JSONObject() }
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            if (obj.optString("id", "") == id) {
                if (patch.has("title")) obj.put("title", patch.optString("title", ""))
                if (patch.has("url")) obj.put("url", patch.optString("url", ""))
                if (patch.has("parentId")) {
                    val pid = patch.optString("parentId", "")
                    if (pid.isBlank()) obj.put("parentId", JSONObject.NULL) else obj.put("parentId", pid)
                }
                if (patch.has("tags")) {
                    val tags = patch.optJSONArray("tags")
                    val tagArr = JSONArray()
                    if (tags != null) {
                        for (j in 0 until tags.length()) {
                            val t = tags.optString(j, "")
                            if (t.isNotBlank()) tagArr.put(t.trim())
                        }
                    }
                    obj.put("tags", tagArr)
                }
                break
            }
        }
        writeBookmarks(arr)
        return arr
    }

    private fun removeBookmarkFs(id: String): JSONArray {
        if (id.isBlank()) return readBookmarks()
        val arr = readBookmarks()
        val newArr = JSONArray()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            if (obj.optString("id", "") != id) newArr.put(obj)
        }
        writeBookmarks(newArr)
        return newArr
    }

    private fun moveBookmarkFs(id: String, newParentId: String?, beforeId: String?): JSONArray {
        if (id.isBlank()) return readBookmarks()
        val arr = readBookmarks()
        var target: JSONObject? = null
        val rest = JSONArray()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            if (obj.optString("id", "") == id) target = obj else rest.put(obj)
        }
        if (target == null) return arr
        val tType = target.optString("type", "")
        val tParent = newParentId ?: ""
        if (tType == "folder" && tParent.isNotEmpty() && isDescendantFolder(arr, id, tParent)) return arr
        if (tParent.isBlank()) target.put("parentId", JSONObject.NULL) else target.put("parentId", tParent)
        val result = JSONArray()
        var inserted = false
        if (!beforeId.isNullOrBlank()) {
            for (i in 0 until rest.length()) {
                val obj = rest.optJSONObject(i) ?: continue
                if (!inserted && obj.optString("id", "") == beforeId) { result.put(target); inserted = true }
                result.put(obj)
            }
        }
        if (!inserted) result.put(target)
        writeBookmarks(result)
        return result
    }

    private fun createFolderFs(name: String?, parentId: String?): JSONArray {
        val arr = readBookmarks()
        val id = "f_" + (nextFolderId++)
        val entry = JSONObject()
        entry.put("type", "folder")
        entry.put("id", id)
        entry.put("name", name ?: "新建文件夹")
        if (parentId.isNullOrBlank()) entry.put("parentId", JSONObject.NULL) else entry.put("parentId", parentId)
        entry.put("createdAt", System.currentTimeMillis())
        arr.put(entry)
        writeBookmarks(arr)
        return arr
    }

    private fun renameFolderFs(id: String, name: String?): JSONArray {
        val arr = readBookmarks()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            if (obj.optString("id", "") == id && obj.optString("type", "") == "folder") {
                obj.put("name", name ?: obj.optString("name", "文件夹"))
                break
            }
        }
        writeBookmarks(arr)
        return arr
    }

    private fun deleteFolderFs(id: String): JSONArray {
        if (id.isBlank()) {
            Log.w("BrowserBridge", "[deleteFolder] blocked empty id")
            return readBookmarks()
        }
        val arr = readBookmarks()
        var exists = false
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            if (obj.optString("id", "") == id && obj.optString("type", "") == "folder") { exists = true; break }
        }
        if (!exists) return arr
        val toDelete = collectDescendantIds(arr, id)
        Log.w("BrowserBridge", "[deleteFolder] deleting " + toDelete.size + " items from folder " + id + ", total before=" + arr.length())
        val newArr = JSONArray()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            if (!toDelete.contains(obj.optString("id", ""))) newArr.put(obj)
        }
        Log.w("BrowserBridge", "[deleteFolder] after delete, total=" + newArr.length())
        writeBookmarks(newArr)
        return newArr
    }

    private fun getBookmarkTagsFs(): JSONArray {
        val arr = readBookmarks()
        val set = sortedSetOf<String>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            if (obj.optString("type", "") == "bookmark") {
                val tags = obj.optJSONArray("tags") ?: continue
                for (j in 0 until tags.length()) {
                    val t = tags.optString(j, "")
                    if (t.isNotBlank()) set.add(t.trim())
                }
            }
        }
        val out = JSONArray()
        for (t in set) out.put(t)
        return out
    }

    private fun findBookmarkByUrlFs(url: String?): JSONObject? {
        if (url.isNullOrBlank()) return null
        val arr = readBookmarks()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            if (obj.optString("type", "") == "bookmark" && obj.optString("url", "") == url) return obj
        }
        return null
    }

    private fun writeBookmarks(arr: JSONArray) {
        try {
            var prevCount = 0
            val prevStr = prefs.getString("bookmarks", "[]") ?: "[]"
            try { prevCount = JSONArray(prevStr).length() } catch (e: Exception) {}
            val nextCount = arr.length()
            Log.d("BrowserBridge", "[writeBookmarks] prev=" + prevCount + " new=" + nextCount)
            if (prevCount >= 5 && nextCount < prevCount / 2) {
                val ts = java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US).format(java.util.Date())
                prefs.edit().putString("bookmarks_suspicious_" + ts, prevStr).apply()
                Log.w("BrowserBridge", "suspicious bookmark shrink: $prevCount -> $nextCount, backup saved")
            }
            prefs.edit().putString("bookmarks", arr.toString()).apply()
            markSyncDirty()
        } catch (e: Exception) {
            Log.e("BrowserBridge", "writeBookmarks failed", e)
        }
    }

    private fun buildEnginesJson(): String {
        val list = try { tts?.engines } catch (e: Exception) { null } ?: return "[]"
        val defaultPkg = try { tts?.defaultEngine } catch (e: Exception) { null }
        val arr = JSONArray()
        for (info in list) {
            val obj = JSONObject()
            obj.put("name", info.name)
            obj.put("label", info.label)
            obj.put("isDefault", info.name == defaultPkg)
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun evalActiveContent(js: String) {
        val wv = getActiveWebView() ?: return
        wv.post { wv.evaluateJavascript(js, null) }
    }

    private fun injectTtsScript(target: WebView) {
        try {
            val js = assets.open("shared/tts/content-tts.js").bufferedReader().use { it.readText() }
            target.post { target.evaluateJavascript(js, null) }
            Log.d("BrowserBridge", "inject tts script ok, size=" + js.length)
        } catch (e: Exception) {
            Log.e("BrowserBridge", "inject tts script failed", e)
        }
    }

    private fun dp(v: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics
    ).toInt()

    private fun evalUi(js: String) {
        if (!this::uiWebView.isInitialized) return
        uiWebView.post { uiWebView.evaluateJavascript(js, null) }
    }

    private fun pushNavState(source: WebView?) {
        if (source == null || source != getActiveWebView()) return
        evalUi("window.__androidNavState && window.__androidNavState(${source.canGoBack()},${source.canGoForward()});")
    }

    private fun pushPageInfo(source: WebView?) {
        if (source == null || source != getActiveWebView()) return
        val url = source.url ?: ""
        val title = source.title ?: ""
        val urlJson = JSONObject.quote(url)
        val titleJson = JSONObject.quote(title)
        evalUi("window.__androidUrlChanged && window.__androidUrlChanged($urlJson);")
        evalUi("window.__androidTitleChanged && window.__androidTitleChanged($titleJson);")
    }

    inner class TtsBridge(private val sourceView: WebView) {
        @JavascriptInterface
        fun speak(text: String?, utteranceId: String?) {
            if (text.isNullOrBlank() || utteranceId.isNullOrBlank()) return
            if (!ttsReady) {
                Log.d("BrowserBridge", "TtsBridge.speak ignored: not ready")
                return
            }
            lastUtteranceSource = sourceView
            runOnUiThread {
                try {
                    tts?.setSpeechRate(ttsRate)
                    tts?.speak(text, TextToSpeech.QUEUE_FLUSH, android.os.Bundle(), utteranceId)
                } catch (e: Exception) {
                    Log.e("BrowserBridge", "speak failed", e)
                }
            }
        }

        @JavascriptInterface
        fun stop() { runOnUiThread { try { tts?.stop() } catch (e: Exception) {} } }

        @JavascriptInterface
        fun setRate(rate: Double) { ttsRate = rate.toFloat() }

        @JavascriptInterface
        fun onNoContent() { evalUi("window.__androidTtsNoContent && window.__androidTtsNoContent();") }

        @JavascriptInterface
        fun onStateChanged(state: String?, index: Int, total: Int) {
            val s = JSONObject.quote(state ?: "idle")
            evalUi("window.__androidTtsState && window.__androidTtsState($s, $index, $total);")
        }
    }

    inner class AndroidBridge {
        @JavascriptInterface
        fun navigate(url: String?) {
            Log.d("BrowserBridge", "navigate called: $url")
            if (url.isNullOrBlank()) return
            val wv = getActiveWebView()
            if (wv != null) {
                wv.post {
                    try {
                        wv.loadUrl(url)
                        Log.d("BrowserBridge", "loadUrl dispatched: $url")
                    } catch (e: Exception) {
                        Log.e("BrowserBridge", "loadUrl failed", e)
                        evalUi("window.__androidError && window.__androidError('navigate 失败：'+" + JSONObject.quote(e.message ?: "未知") + ");")
                    }
                }
            } else {
                createTab(url)
            }
        }

        @JavascriptInterface
        fun goBack() {
            val wv = getActiveWebView() ?: return
            wv.post { if (wv.canGoBack()) wv.goBack() }
        }

        @JavascriptInterface
        fun goForward() {
            val wv = getActiveWebView() ?: return
            wv.post { if (wv.canGoForward()) wv.goForward() }
        }

        @JavascriptInterface
        fun reload() {
            val wv = getActiveWebView() ?: return
            wv.post { wv.reload() }
        }

        @JavascriptInterface
        fun canGoBack(): Boolean = getActiveWebView()?.canGoBack() ?: false

        @JavascriptInterface
        fun canGoForward(): Boolean = getActiveWebView()?.canGoForward() ?: false

        @JavascriptInterface
        fun getCurrentUrl(): String = getActiveWebView()?.url ?: ""

        @JavascriptInterface
        fun getCurrentTitle(): String = getActiveWebView()?.title ?: ""

        @JavascriptInterface
        fun getTabList(): String = getTabListJson()

        @JavascriptInterface
        fun jsCreateTab(url: String?): Int = createTab(url)

        @JavascriptInterface
        fun jsCreateTabWithLink(url: String?, linkJson: String?): Int {
            val linkObj = try { if (linkJson.isNullOrBlank()) null else JSONObject(linkJson) } catch (e: Exception) { null }
            return createTab(url, linkTo = linkObj)
        }

        @JavascriptInterface
        fun jsSwitchTab(id: Int) { switchTab(id) }

        @JavascriptInterface
        fun jsCloseTab(id: Int): String = closeTabWithCheck(id).toString()

        @JavascriptInterface
        fun jsCloseTabWithRemote(id: Int, closeRemote: Boolean): String {
            val pending = JSONObject()
            pending.put("ok", true)
            pending.put("pending", true)
            Thread {
                val r = closeTabWithRemote(id, closeRemote)
                evalUi("window.__androidCloseTabResult && window.__androidCloseTabResult(" + JSONObject.quote(r.toString()) + ");")
            }.start()
            return pending.toString()
        }

        @JavascriptInterface
        fun reopenClosedTab(): Boolean = this@MainActivity.reopenClosedTab()

        @JavascriptInterface
        fun getClosedTabs(): String = readClosedTabs().toString()

        @JavascriptInterface
        fun getHistory(): String = readHistory().toString()

        @JavascriptInterface
        fun deleteHistoryEntry(id: Int): String = this@MainActivity.deleteHistoryEntry(id).toString()

        @JavascriptInterface
        fun deleteHistoryBefore(timestamp: Long): String = this@MainActivity.deleteHistoryBefore(timestamp).toString()

        @JavascriptInterface
        fun getHistorySize(): Long = this@MainActivity.getHistorySize()

        @JavascriptInterface
        fun moveToBack() { runOnUiThread { moveTaskToBack(true) } }

        @JavascriptInterface
        fun finishApp() { runOnUiThread { finish() } }

        @JavascriptInterface
        fun openDownloadFolder() {}

        @JavascriptInterface
        fun getBookmarks(): String = readBookmarks().toString()

        @JavascriptInterface
        fun getBookmarksTree(): String = readBookmarks().toString()

        @JavascriptInterface
        fun addBookmarkWithParent(title: String?, url: String?, parentId: String?, tagsJson: String?): String {
            val tags = try { if (tagsJson.isNullOrBlank()) null else JSONArray(tagsJson) } catch (e: Exception) { null }
            return addBookmarkFs(title, url, parentId, tags).toString()
        }

        @JavascriptInterface
        fun updateBookmark(id: String?, patchJson: String?): String {
            if (id.isNullOrBlank()) return readBookmarks().toString()
            return updateBookmarkFs(id, patchJson).toString()
        }

        @JavascriptInterface
        fun removeBookmarkById(id: String?): String {
            if (id.isNullOrBlank()) return readBookmarks().toString()
            return removeBookmarkFs(id).toString()
        }

        @JavascriptInterface
        fun moveBookmark(id: String?, newParentId: String?, beforeId: String?): String {
            if (id.isNullOrBlank()) return readBookmarks().toString()
            return moveBookmarkFs(id, newParentId, beforeId).toString()
        }

        @JavascriptInterface
        fun getBookmarkTags(): String = getBookmarkTagsFs().toString()

        @JavascriptInterface
        fun findBookmarkByUrl(url: String?): String = (findBookmarkByUrlFs(url)?.toString()) ?: ""

        @JavascriptInterface
        fun createFolder(name: String?, parentId: String?): String = createFolderFs(name, parentId).toString()

        @JavascriptInterface
        fun renameFolder(id: String?, name: String?): String {
            if (id.isNullOrBlank()) return readBookmarks().toString()
            return renameFolderFs(id, name).toString()
        }

        @JavascriptInterface
        fun deleteFolder(id: String?): String {
            if (id.isNullOrBlank()) return readBookmarks().toString()
            return deleteFolderFs(id).toString()
        }

        @JavascriptInterface
        fun getSettings(): String = readSettings().toString()

        @JavascriptInterface
        fun setSettings(json: String?) {
            if (json.isNullOrBlank()) return
            try {
                val obj = JSONObject(json)
                writeSettings(obj)
                val rate = obj.optDouble("rate", 1.0).toFloat()
                ttsRate = Math.max(0.5f, Math.min(2f, rate))
                val blockSize = obj.optInt("blockSize", 80)
                val scrollRatio = obj.optDouble("scrollRatio", 0.35)
                val opts = JSONObject()
                opts.put("rate", rate.toDouble())
                opts.put("blockSize", blockSize)
                opts.put("scrollRatio", scrollRatio)
                evalActiveContent("window.__ttsSetOptions && window.__ttsSetOptions(" + opts.toString() + ");")
            } catch (e: Exception) {
                Log.e("BrowserBridge", "setSettings failed", e)
            }
        }

        @JavascriptInterface
        fun addBookmark(title: String?, url: String?): String {
            if (url.isNullOrBlank()) return readBookmarks().toString()
            if (findBookmarkByUrlFs(url) != null) return readBookmarks().toString()
            return addBookmarkFs(title, url, null, null).toString()
        }

        @JavascriptInterface
        fun removeBookmark(index: Int): String {
            val arr = readBookmarks()
            if (index < 0 || index >= arr.length()) return arr.toString()
            val obj = arr.optJSONObject(index) ?: return arr.toString()
            return removeBookmarkFs(obj.optString("id", "")).toString()
        }

        @JavascriptInterface
        fun setOverlayActive(active: Boolean) { runOnUiThread { uiOverlayActive = active } }

        @JavascriptInterface
        fun startFloatService() { runOnUiThread { doStartFloat() } }

        @JavascriptInterface
        fun stopFloatService() {
            runOnUiThread {
                try { stopService(Intent(this@MainActivity, FloatService::class.java)) } catch (e: Exception) {}
                evalUi("window.__androidFloatState && window.__androidFloatState(false);")
            }
        }

        @JavascriptInterface
        fun isFloatActive(): Boolean = false

        @JavascriptInterface
        fun setTtsBarActive(active: Boolean) { runOnUiThread { ttsBarActive = active } }

        @JavascriptInterface
        fun ttsStart() { evalActiveContent("window.__ttsStart && window.__ttsStart();") }

        @JavascriptInterface
        fun ttsPause() { evalActiveContent("window.__ttsPause && window.__ttsPause();") }

        @JavascriptInterface
        fun ttsStop() { evalActiveContent("window.__ttsStop && window.__ttsStop();") }

        @JavascriptInterface
        fun ttsScrollToCurrent() { evalActiveContent("window.__ttsScrollToCurrent && window.__ttsScrollToCurrent();") }

        @JavascriptInterface
        fun ttsSetRate(rate: Double) { ttsRate = rate.toFloat() }

        @JavascriptInterface
        fun ttsSetOptions(rate: Double, blockSize: Int, scrollRatio: Double) {
            ttsRate = rate.toFloat()
            val json = JSONObject()
            json.put("rate", rate)
            json.put("blockSize", blockSize)
            json.put("scrollRatio", scrollRatio)
            evalActiveContent("window.__ttsSetOptions && window.__ttsSetOptions(" + json.toString() + ");")
        }

        @JavascriptInterface
        fun ttsGetEngines(): String = buildEnginesJson()

        @JavascriptInterface
        fun ttsSetEngine(packageName: String?) { runOnUiThread { initTts(packageName) } }

        @JavascriptInterface
        fun ttsCurrentEngine(): String = try { tts?.defaultEngine ?: "" } catch (e: Exception) { "" }

        @JavascriptInterface
        fun syncGetDevice(): String = readDeviceInfo().toString()

        @JavascriptInterface
        fun syncSetDeviceName(name: String?): String {
            val d = readDeviceInfo()
            if (!name.isNullOrBlank()) d.put("deviceName", name.trim())
            writeDeviceInfo(d)
            return d.toString()
        }

        @JavascriptInterface
        fun syncGetDevices(): String = readDevices().toString()

        @JavascriptInterface
        fun lanStartServer(port: Int): String = lanStartServerSync(port).toString()

        @JavascriptInterface
        fun lanListDevices(): String = readDevices().toString()

        @JavascriptInterface
        fun lanUpdateDevice(deviceId: String?, patchJson: String?): String {
            if (deviceId.isNullOrBlank()) return readDevices().toString()
            return lanUpdateDeviceSync(deviceId, patchJson).toString()
        }

        @JavascriptInterface
        fun lanPing(host: String?, port: Int): String {
            val result = JSONObject()
            result.put("ok", true)
            result.put("pending", true)
            Thread {
                val r = lanPingSync(host ?: "", port)
                evalUi("window.__androidLanResult && window.__androidLanResult(" + JSONObject.quote(r.toString()) + ");")
            }.start()
            return result.toString()
        }

        @JavascriptInterface
        fun lanConnect(host: String?, port: Int, token: String?): String {
            val result = JSONObject()
            result.put("ok", true)
            result.put("pending", true)
            Thread {
                val r = lanConnectSync(host ?: "", port, token ?: "")
                evalUi("window.__androidLanResult && window.__androidLanResult(" + JSONObject.quote(r.toString()) + ");")
            }.start()
            return result.toString()
        }

        @JavascriptInterface
        fun lanPullData(deviceId: String?): String {
            val result = JSONObject()
            result.put("ok", true)
            result.put("pending", true)
            Thread {
                val r = lanPullDataSync(deviceId ?: "")
                evalUi("window.__androidLanResult && window.__androidLanResult(" + JSONObject.quote(r.toString()) + ");")
            }.start()
            return result.toString()
        }

        @JavascriptInterface
        fun lanPushData(deviceId: String?): String {
            val result = JSONObject()
            result.put("ok", true)
            result.put("pending", true)
            Thread {
                val r = lanPushDataSync(deviceId ?: "")
                evalUi("window.__androidLanResult && window.__androidLanResult(" + JSONObject.quote(r.toString()) + ");")
            }.start()
            return result.toString()
        }

        @JavascriptInterface
        fun lanGetTabs(deviceId: String?): String {
            val result = JSONObject()
            result.put("ok", true)
            result.put("pending", true)
            Thread {
                val r = lanGetTabsSync(deviceId ?: "")
                evalUi("window.__androidLanResult && window.__androidLanResult(" + JSONObject.quote(r.toString()) + ");")
            }.start()
            return result.toString()
        }

        @JavascriptInterface
        fun lanCloseTab(deviceId: String?, tabId: Int): String {
            val result = JSONObject()
            result.put("ok", true)
            result.put("pending", true)
            Thread {
                val r = lanCloseTabSync(deviceId ?: "", tabId)
                evalUi("window.__androidLanResult && window.__androidLanResult(" + JSONObject.quote(r.toString()) + ");")
            }.start()
            return result.toString()
        }

        @JavascriptInterface
        fun lanRemoveDevice(deviceId: String?): String = lanRemoveDeviceSync(deviceId ?: "").toString()

        @JavascriptInterface
        fun getLogs(): String {
            val sb = StringBuilder()
            for (s in logBuffer) {
                sb.append(s).append("\n")
            }
            return sb.toString()
        }

        @JavascriptInterface
        fun clearLogs() {
            logBuffer.clear()
        }

        @JavascriptInterface
        fun lanPushConflictList(deviceId: String?): String {
            val pending = JSONObject()
            pending.put("ok", true)
            pending.put("pending", true)
            Thread {
                val r = lanPushConflictListSync(deviceId ?: "")
                evalUi("window.__androidLanResult && window.__androidLanResult(" + JSONObject.quote(r.toString()) + ");")
            }.start()
            return pending.toString()
        }

        @JavascriptInterface
        fun lanUpdateDeviceAutoSync(deviceId: String?, autoSync: Boolean): String {
            val list = readDevices()
            val newArr = JSONArray()
            for (i in 0 until list.length()) {
                val d = list.optJSONObject(i) ?: continue
                if (d.optString("id", "") == deviceId) d.put("autoSync", autoSync)
                newArr.put(d)
            }
            writeDevices(newArr)
            return newArr.toString()
        }

        @JavascriptInterface
        fun lanStopServer(): String = lanStopServerSync().toString()

        @JavascriptInterface
        fun lanGetStatus(): String = lanGetStatusSync().toString()

        @JavascriptInterface
        fun lanGetConfig(): String = readLanConfig().toString()

        @JavascriptInterface
        fun lanSetConfig(json: String?): String {
            if (json.isNullOrBlank()) return readLanConfig().toString()
            try {
                val input = JSONObject(json)
                val next = JSONObject()
                next.put("autoPush", input.optBoolean("autoPush", false))
                val p = input.optInt("serverPort", 18080)
                next.put("serverPort", if (p > 0 && p < 65536) p else 18080)
                writeLanConfig(next)
                return next.toString()
            } catch (e: Exception) {
                return readLanConfig().toString()
            }
        }

        @JavascriptInterface
        fun syncGetWebdav(): String = readWebdav().toString()

        @JavascriptInterface
        fun syncSetWebdav(json: String?): String {
            if (json.isNullOrBlank()) return readWebdav().toString()
            try {
                val input = JSONObject(json)
                val next = JSONObject()
                next.put("url", input.optString("url", ""))
                next.put("username", input.optString("username", ""))
                next.put("password", input.optString("password", ""))
                val rd = input.optString("remoteDir", "").trim()
                next.put("remoteDir", if (rd.isNotEmpty()) rd else "portablebrowser/")
                next.put("autoSync", input.optBoolean("autoSync", false))
                writeWebdav(next)
                return next.toString()
            } catch (e: Exception) {
                return readWebdav().toString()
            }
        }

        @JavascriptInterface
        fun syncImportFile(): String {
            return try {
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "application/json"
                }
                startActivityForResult(intent, importFilePickerReq)
                val r = JSONObject()
                r.put("ok", true)
                r.put("pending", true)
                r.toString()
            } catch (e: Exception) {
                val r = JSONObject()
                r.put("ok", false)
                r.put("error", e.message ?: "无法打开文件选择器")
                r.toString()
            }
        }

        @JavascriptInterface
        fun syncImportClip(): String {
            return try {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                val clip = cm.primaryClip
                if (clip == null || clip.itemCount == 0) {
                    val r = JSONObject()
                    r.put("ok", false)
                    r.put("error", "剪贴板为空")
                    return r.toString()
                }
                val text = clip.getItemAt(0).coerceToText(this@MainActivity).toString()
                if (text.isBlank()) {
                    val r = JSONObject()
                    r.put("ok", false)
                    r.put("error", "剪贴板为空")
                    return r.toString()
                }
                val payload = JSONObject(text)
                val r = JSONObject()
                r.put("ok", true)
                r.put("payload", payload)
                r.toString()
            } catch (e: Exception) {
                val r = JSONObject()
                r.put("ok", false)
                r.put("error", "解析失败：" + (e.message ?: "未知"))
                r.toString()
            }
        }

        @JavascriptInterface
        fun syncApplyImport(payloadJson: String?, mode: String?, source: String?): String {
            if (payloadJson.isNullOrBlank()) return "{\"ok\":false,\"error\":\"空数据\"}"
            return try {
                val payload = JSONObject(payloadJson)
                applySyncPayload(payload, mode ?: "merge", source ?: "manual").toString()
            } catch (e: Exception) {
                val r = JSONObject()
                r.put("ok", false)
                r.put("error", e.message ?: "导入失败")
                r.toString()
            }
        }

        @JavascriptInterface
        fun syncGetConflicts(): String = readConflicts().toString()

        @JavascriptInterface
        fun syncClearConflicts(): String {
            writeConflicts(JSONArray())
            return "[]"
        }

        @JavascriptInterface
        fun syncPruneResolvedConflicts(): String {
            return try {
                pruneResolvedConflicts().toString()
            } catch (e: Exception) {
                "[]"
            }
        }

        @JavascriptInterface
        fun syncCommitConflicts(): String {
            val pending = JSONObject()
            pending.put("ok", true)
            pending.put("pending", true)
            Thread {
                val r = commitConflictsSync()
                evalUi("window.__androidConflictCommitResult && window.__androidConflictCommitResult(" + JSONObject.quote(r.toString()) + ");")
            }.start()
            return pending.toString()
        }

        @JavascriptInterface
        fun syncResolveConflictItem(conflictId: String?, itemId: String?, choice: String?): String {
            bLog("[resolveConflict] id=" + conflictId + " item=" + itemId + " choice=" + choice)
            val list = readConflicts()
            var entry: JSONObject? = null
            for (i in 0 until list.length()) {
                val o = list.optJSONObject(i) ?: continue
                if (o.optString("id", "") == conflictId) { entry = o; break }
            }
            if (entry == null) return list.toString()
            val items = entry.optJSONArray("items") ?: return list.toString()
            var target: JSONObject? = null
            for (i in 0 until items.length()) {
                val o = items.optJSONObject(i) ?: continue
                if (o.optString("id", "") == itemId) { target = o; break }
            }
            if (target == null) return list.toString()
            val ch = if (choice == "remote") "remote" else if (choice == "local") "local" else ""
            val t = target.optString("type", "")
            val remote = target.opt("remote")
            if (ch == "remote" && !target.has("localBackup")) {
                if (t == "bookmark") {
                    val bms0 = readBookmarks()
                    val url0 = target.optString("key", "")
                    for (i0 in 0 until bms0.length()) {
                        val b0 = bms0.optJSONObject(i0) ?: continue
                        if (b0.optString("type", "") == "bookmark" && b0.optString("url", "") == url0) {
                            target.put("localBackup", JSONObject(b0.toString()))
                            break
                        }
                    }
                } else if (t == "history") {
                    val hist0 = readHistory()
                    val key0 = target.optString("key", "")
                    for (i0 in 0 until hist0.length()) {
                        val h0 = hist0.optJSONObject(i0) ?: continue
                        val hk = h0.optString("url", "") + "|" + h0.optLong("visitedAt", 0)
                        if (hk == key0) { target.put("localBackup", JSONObject(h0.toString())); break }
                    }
                } else if (t == "settings") {
                    target.put("localBackup", JSONObject(readSettings().toString()))
                } else if (t == "bookmark-order") {
                    target.put("localBackup", JSONArray(readBookmarks().toString()))
                }
            }
            target.put("resolved", if (ch.isEmpty()) JSONObject.NULL else ch)
            if (ch == "remote") {
                if (t == "bookmark" && remote is JSONObject) {
                    val bms = readBookmarks()
                    val url = target.optString("key", "")
                    var replaced = false
                    for (i in 0 until bms.length()) {
                        val b = bms.optJSONObject(i) ?: continue
                        if (b.optString("type", "") == "bookmark" && b.optString("url", "") == url) {
                            bms.put(i, remote); replaced = true; break
                        }
                    }
                    if (!replaced) bms.put(remote)
                    writeBookmarks(bms)
                } else if (t == "history" && remote is JSONObject) {
                    val hist = readHistory()
                    val key = target.optString("key", "")
                    for (i in 0 until hist.length()) {
                        val h = hist.optJSONObject(i) ?: continue
                        val k = h.optString("url", "") + "|" + h.optLong("visitedAt", 0)
                        if (k == key) { hist.put(i, remote); break }
                    }
                    writeHistory(hist)
                } else if (t == "settings" && remote is JSONObject) {
                    val curSett2 = readSettings()
                    val mergedSett2 = JSONObject()
                    val it1 = remote.keys()
                    while (it1.hasNext()) { val k = it1.next(); mergedSett2.put(k, remote.opt(k)) }
                    mergedSett2.put("voiceName", curSett2.optString("voiceName", ""))
                    writeSettings(mergedSett2)
                    applySavedTtsRate()
                } else if (t == "bookmark-order" && remote is JSONObject) {
                    try {
                        val bms = readBookmarks()
                        val order = remote.optJSONObject("order") ?: JSONObject()
                        val newBms = applyBookmarkOrder(bms, order)
                        writeBookmarks(newBms)
                    } catch (e: Exception) {}
                }
            }
            if (ch == "remote") { try { markSyncDirty() } catch (e: Exception) {} }
            writeConflicts(list)
            return list.toString()
        }

        @JavascriptInterface
        fun contextOpenNewTab(url: String?): Int {
            if (url.isNullOrBlank()) return -1
            return createTab(url, background = true)
        }

        @JavascriptInterface
        fun webdavTest(): String {
            val pending = JSONObject()
            pending.put("ok", true)
            pending.put("pending", true)
            Thread {
                val result = webdavTestSync()
                evalUi("window.__androidWebdavResult && window.__androidWebdavResult(" + JSONObject.quote(result.toString()) + ");")
            }.start()
            return pending.toString()
        }

        @JavascriptInterface
        fun webdavUpload(): String {
            val pending = JSONObject()
            pending.put("ok", true)
            pending.put("pending", true)
            Thread {
                val result = webdavUploadSync()
                evalUi("window.__androidWebdavResult && window.__androidWebdavResult(" + JSONObject.quote(result.toString()) + ");")
            }.start()
            return pending.toString()
        }

        @JavascriptInterface
        fun webdavListDevices(): String {
            val pending = JSONObject()
            pending.put("ok", true)
            pending.put("pending", true)
            Thread {
                val result = webdavListDevicesSync()
                evalUi("window.__androidWebdavResult && window.__androidWebdavResult(" + JSONObject.quote(result.toString()) + ");")
            }.start()
            return pending.toString()
        }

        @JavascriptInterface
        fun webdavPull(deviceId: String?, fileName: String?): String {
            val pending = JSONObject()
            pending.put("ok", true)
            pending.put("pending", true)
            Thread {
                val result = webdavPullSync(deviceId, fileName)
                evalUi("window.__androidWebdavResult && window.__androidWebdavResult(" + JSONObject.quote(result.toString()) + ");")
            }.start()
            return pending.toString()
        }

        @JavascriptInterface
        fun syncExportFile(): String {
            return try {
                val json = collectSyncPayload().toString(2)
                val (ok, msg) = exportSyncFileToDownloads(json)
                val result = JSONObject()
                result.put("ok", ok)
                if (ok) result.put("path", msg) else result.put("error", msg)
                result.toString()
            } catch (e: Exception) {
                val result = JSONObject()
                result.put("ok", false)
                result.put("error", e.message ?: "导出失败")
                result.toString()
            }
        }

        @JavascriptInterface
        fun syncExportClip(): String {
            return try {
                val json = collectSyncPayload().toString(2)
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                val clip = android.content.ClipData.newPlainText("PortableBrowser Sync", json)
                cm.setPrimaryClip(clip)
                val result = JSONObject()
                result.put("ok", true)
                result.toString()
            } catch (e: Exception) {
                val result = JSONObject()
                result.put("ok", false)
                result.put("error", e.message ?: "复制失败")
                result.toString()
            }
        }
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        val wv = getActiveWebView()
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
            lastBackPressAt = 0L
            return
        }
        val now = System.currentTimeMillis()
        if (now - lastBackPressAt < 2000) {
            finish()
            return
        }
        lastBackPressAt = now
        android.widget.Toast.makeText(this, "再按一次返回键退出", android.widget.Toast.LENGTH_SHORT).show()
    }

    override fun onDestroy() {
        try { lanServer?.stop() } catch (e: Exception) {}
        lanServer = null
        try { unregisterReceiver(downloadReceiver) } catch (e: Exception) {}
        try { tts?.stop(); tts?.shutdown() } catch (e: Exception) {}
        tts = null
        ttsReady = false
        for (tab in tabs) {
            try { tab.webView.destroy() } catch (e: Exception) {}
        }
        tabs.clear()
        if (this::uiWebView.isInitialized) uiWebView.destroy()
        super.onDestroy()
    }
}
