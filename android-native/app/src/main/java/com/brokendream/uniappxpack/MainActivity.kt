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
    private lateinit var contentWebView: WebView
    private lateinit var uiWebView: WebView

    private val topBarHeightDp = 50
    private val bottomDockHeightDp = 56

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var ttsRate: Float = 1.0f
    @Volatile private var uiOverlayActive = false
    @Volatile private var ttsBarActive = false
    private val ttsBarHeightDp = 36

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

    @SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = FrameLayout(this)

        contentWebView = WebView(this)
        val cs: WebSettings = contentWebView.settings
        cs.javaScriptEnabled = true
        cs.domStorageEnabled = true
        cs.useWideViewPort = true
        cs.loadWithOverviewMode = true
        cs.setSupportZoom(false)
        cs.builtInZoomControls = false
        cs.allowFileAccess = true
        cs.allowContentAccess = true
        cs.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        contentWebView.webChromeClient = object : WebChromeClient() {
            override fun onReceivedTitle(view: WebView, title: String?) {
                super.onReceivedTitle(view, title)
                pushPageInfo()
            }
            override fun onConsoleMessage(msg: ConsoleMessage): Boolean {
                Log.d("BrowserBridge", "[content] " + msg.message())
                return true
            }
        }
        contentWebView.setBackgroundColor(Color.WHITE)
        contentWebView.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                pushNavState()
                pushPageInfo()
                evalContent("window.__ttsStop && window.__ttsStop();")
            }
            override fun onPageFinished(view: WebView, url: String?) {
                super.onPageFinished(view, url)
                pushNavState()
                pushPageInfo()
                injectTtsScript()
            }
            override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
                super.doUpdateVisitedHistory(view, url, isReload)
                pushNavState()
                pushPageInfo()
            }
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean = false
        }

        contentWebView.addJavascriptInterface(TtsBridge(), "TtsBridge")

        val contentParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        )
        contentParams.topMargin = dp(topBarHeightDp)
        contentParams.bottomMargin = dp(bottomDockHeightDp)
        root.addView(contentWebView, contentParams)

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
                Log.d("BrowserBridge", "[ui] " + msg.message())
                return true
            }
        }
        uiWebView.webViewClient = WebViewClient()
        uiWebView.loadUrl("file:///android_asset/shared/ui/index.html")

        val uiParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        )
        root.addView(uiWebView, uiParams)

        setContentView(root)

        // UI 层是全屏透明的，会拦截中间网页区域的触摸。
        // 这里把中间区域的触摸转发给 contentWebView，让网页能正常点击和滚动。
        uiWebView.setOnTouchListener { v, event ->
            if (uiOverlayActive) return@setOnTouchListener false
            val topPx = dp(topBarHeightDp).toFloat()
            val dockPx = dp(bottomDockHeightDp).toFloat()
            val ttsBarPx = if (ttsBarActive) dp(ttsBarHeightDp).toFloat() else 0f
            val y = event.y
            val h = v.height.toFloat()
            if (y <= topPx || y >= h - dockPx - ttsBarPx) {
                false
            } else {
                val forwarded = MotionEvent.obtain(event)
                forwarded.offsetLocation(0f, -topPx)
                contentWebView.dispatchTouchEvent(forwarded)
                forwarded.recycle()
                true
            }
        }

        contentWebView.setDownloadListener { url, userAgent, contentDisposition, mimetype, contentLength ->
            Log.d("BrowserBridge", "download start: " + url)
            if (url.startsWith("blob:") || url.startsWith("data:")) {
                val kind = if (url.startsWith("blob:")) "blob" else "data"
                val kindJson = JSONObject.quote(kind)
                evalUi("window.__androidDownloadBlocked && window.__androidDownloadBlocked($kindJson);")
                return@setDownloadListener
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

        contentWebView.loadUrl("about:blank")

        initTts(null)
    }

    private fun initTts(enginePkg: String?) {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (e: Exception) {}
        tts = if (enginePkg != null) {
            TextToSpeech(this, { status -> onTtsInit(status) }, enginePkg)
        } else {
            TextToSpeech(this, { status -> onTtsInit(status) })
        }
    }

    private fun onTtsInit(status: Int) {
        ttsReady = (status == TextToSpeech.SUCCESS)
        Log.d("BrowserBridge", "TTS init status=$status ready=$ttsReady")
        if (ttsReady) {
            try {
                tts?.language = Locale.CHINA
            } catch (e: Exception) {}
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {
                    if (utteranceId != null) {
                        evalContent("window.__ttsOnDone && window.__ttsOnDone(" + JSONObject.quote(utteranceId) + ");")
                    }
                }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    if (utteranceId != null) {
                        evalContent("window.__ttsOnDone && window.__ttsOnDone(" + JSONObject.quote(utteranceId) + ");")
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

    private fun hasOverlayPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(this)
        } else true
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
            val curUrl = if (this::contentWebView.isInitialized) (contentWebView.url ?: "") else ""
            val curTitle = if (this::contentWebView.isInitialized) (contentWebView.title ?: "") else ""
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

    override fun onResume() {
        super.onResume()
        try {
            val hide = Intent(FloatService.ACTION_HIDE_ALL)
            hide.setPackage(packageName)
            sendBroadcast(hide)
        } catch (e: Exception) {}
        if (pendingFloatStart) {
            pendingFloatStart = false
            if (hasOverlayPermission()) {
                doStartFloat()
            } else {
                evalUi("window.__androidFloatError && window.__androidFloatError('未授予悬浮窗权限');")
            }
        }
    }

    private fun readSettings(): JSONObject {
        val s = prefs.getString("settings", "{}") ?: "{}"
        return try { JSONObject(s) } catch (e: Exception) { JSONObject() }
    }

    private fun writeSettings(obj: JSONObject) {
        prefs.edit().putString("settings", obj.toString()).apply()
    }

    private fun readBookmarks(): JSONArray {
        val s = prefs.getString("bookmarks", "[]") ?: "[]"
        return try { JSONArray(s) } catch (e: Exception) { JSONArray() }
    }

    private fun writeBookmarks(arr: JSONArray) {
        prefs.edit().putString("bookmarks", arr.toString()).apply()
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

    private fun evalContent(js: String) {
        if (!this::contentWebView.isInitialized) return
        contentWebView.post { contentWebView.evaluateJavascript(js, null) }
    }

    private fun injectTtsScript() {
        try {
            val js = assets.open("shared/tts/content-tts.js").bufferedReader().use { it.readText() }
            evalContent(js)
            Log.d("BrowserBridge", "inject tts script ok, size=" + js.length)
        } catch (e: Exception) {
            Log.e("BrowserBridge", "inject tts script failed", e)
        }
    }

    private fun dp(v: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        v.toFloat(),
        resources.displayMetrics
    ).toInt()

    private fun evalUi(js: String) {
        if (!this::uiWebView.isInitialized) return
        uiWebView.post { uiWebView.evaluateJavascript(js, null) }
    }

    private fun pushNavState() {
        val cb = if (this::contentWebView.isInitialized) contentWebView.canGoBack() else false
        val cf = if (this::contentWebView.isInitialized) contentWebView.canGoForward() else false
        evalUi("window.__androidNavState && window.__androidNavState($cb,$cf);")
    }

    private fun pushPageInfo() {
        if (!this::contentWebView.isInitialized) return
        val url = contentWebView.url ?: ""
        val title = contentWebView.title ?: ""
        val urlJson = JSONObject.quote(url)
        val titleJson = JSONObject.quote(title)
        evalUi("window.__androidUrlChanged && window.__androidUrlChanged($urlJson);")
        evalUi("window.__androidTitleChanged && window.__androidTitleChanged($titleJson);")
    }

    inner class TtsBridge {
        @JavascriptInterface
        fun speak(text: String?, utteranceId: String?) {
            if (text.isNullOrBlank() || utteranceId.isNullOrBlank()) return
            if (!ttsReady) {
                Log.d("BrowserBridge", "TtsBridge.speak ignored: not ready")
                return
            }
            runOnUiThread {
                try {
                    tts?.setSpeechRate(ttsRate)
                    val params = android.os.Bundle()
                    tts?.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
                } catch (e: Exception) {
                    Log.e("BrowserBridge", "speak failed", e)
                }
            }
        }

        @JavascriptInterface
        fun stop() {
            runOnUiThread { try { tts?.stop() } catch (e: Exception) {} }
        }

        @JavascriptInterface
        fun setRate(rate: Double) {
            ttsRate = rate.toFloat()
        }

        @JavascriptInterface
        fun onNoContent() {
            evalUi("window.__androidTtsNoContent && window.__androidTtsNoContent();")
        }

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
            contentWebView.post {
                try {
                    contentWebView.loadUrl(url)
                    Log.d("BrowserBridge", "loadUrl dispatched: $url")
                } catch (e: Exception) {
                    Log.e("BrowserBridge", "loadUrl failed", e)
                    evalUi("window.__androidError && window.__androidError('navigate 失败：'+${JSONObject.quote(e.message ?: "未知")});")
                }
            }
        }

        @JavascriptInterface
        fun goBack() {
            contentWebView.post { if (contentWebView.canGoBack()) contentWebView.goBack() }
        }

        // 下面这些同步方法必须回到 UI 线程访问 WebView，
        // 否则会在 WebView 的 JS 调用线程抛 IllegalStateException。
        private fun onUiSync(block: () -> Unit) {
            runOnUiThread(block)
        }

        @JavascriptInterface
        fun goForward() {
            contentWebView.post { if (contentWebView.canGoForward()) contentWebView.goForward() }
        }

        @JavascriptInterface
        fun reload() {
            contentWebView.post { contentWebView.reload() }
        }

        @JavascriptInterface
        fun canGoBack(): Boolean = false

        @JavascriptInterface
        fun canGoForward(): Boolean = false

        @JavascriptInterface
        fun getCurrentUrl(): String = ""

        @JavascriptInterface
        fun getCurrentTitle(): String = ""

        // 安卓端只有一个网页视图，标签 UI 隐藏，
        // 直接返回空数组；地址栏和导航按钮状态由 __androidNavState / __androidUrlChanged 推送。
        @JavascriptInterface
        fun getTabList(): String = "[]"

        @JavascriptInterface
        fun moveToBack() {
            runOnUiThread { moveTaskToBack(true) }
        }

        @JavascriptInterface
        fun finishApp() {
            runOnUiThread { finish() }
        }

        @JavascriptInterface
        fun openDownloadFolder() {
            // 安卓下载目录由系统 Downloads 管理，先留空实现，后续版本补
        }

        @JavascriptInterface
        fun getBookmarks(): String = readBookmarks().toString()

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
                evalContent("window.__ttsSetOptions && window.__ttsSetOptions(" + opts.toString() + ");")
            } catch (e: Exception) {
                Log.e("BrowserBridge", "setSettings failed", e)
            }
        }

        @JavascriptInterface
        fun addBookmark(title: String?, url: String?): String {
            if (url.isNullOrBlank()) return readBookmarks().toString()
            val arr = readBookmarks()
            for (i in 0 until arr.length()) {
                try {
                    if (arr.getJSONObject(i).optString("url") == url) return arr.toString()
                } catch (e: Exception) {}
            }
            val obj = JSONObject()
            obj.put("title", title ?: url)
            obj.put("url", url)
            arr.put(obj)
            writeBookmarks(arr)
            return arr.toString()
        }

        @JavascriptInterface
        fun removeBookmark(index: Int): String {
            val arr = readBookmarks()
            if (index < 0 || index >= arr.length()) return arr.toString()
            val newArr = JSONArray()
            for (i in 0 until arr.length()) {
                if (i != index) newArr.put(arr.get(i))
            }
            writeBookmarks(newArr)
            return newArr.toString()
        }

        @JavascriptInterface
        fun setOverlayActive(active: Boolean) {
            runOnUiThread { uiOverlayActive = active }
        }

        @JavascriptInterface
        fun startFloatService() {
            runOnUiThread { doStartFloat() }
        }

        @JavascriptInterface
        fun stopFloatService() {
            runOnUiThread {
                try { stopService(Intent(this@MainActivity, FloatService::class.java)) } catch (e: Exception) {}
                evalUi("window.__androidFloatState && window.__androidFloatState(false);")
            }
        }

        @JavascriptInterface
        fun isFloatActive(): Boolean {
            return false
        }

        @JavascriptInterface
        fun setTtsBarActive(active: Boolean) {
            runOnUiThread { ttsBarActive = active }
        }

        @JavascriptInterface
        fun ttsStart() {
            evalContent("window.__ttsStart && window.__ttsStart();")
        }

        @JavascriptInterface
        fun ttsPause() {
            evalContent("window.__ttsPause && window.__ttsPause();")
        }

        @JavascriptInterface
        fun ttsStop() {
            evalContent("window.__ttsStop && window.__ttsStop();")
        }

        @JavascriptInterface
        fun ttsScrollToCurrent() {
            evalContent("window.__ttsScrollToCurrent && window.__ttsScrollToCurrent();")
        }

        @JavascriptInterface
        fun ttsSetRate(rate: Double) {
            ttsRate = rate.toFloat()
        }

        @JavascriptInterface
        fun ttsSetOptions(rate: Double, blockSize: Int, scrollRatio: Double) {
            ttsRate = rate.toFloat()
            val json = JSONObject()
            json.put("rate", rate)
            json.put("blockSize", blockSize)
            json.put("scrollRatio", scrollRatio)
            evalContent("window.__ttsSetOptions && window.__ttsSetOptions(" + json.toString() + ");")
        }

        @JavascriptInterface
        fun ttsGetEngines(): String = buildEnginesJson()

        @JavascriptInterface
        fun ttsSetEngine(packageName: String?) {
            runOnUiThread { initTts(packageName) }
        }

        @JavascriptInterface
        fun ttsCurrentEngine(): String = try { tts?.defaultEngine ?: "" } catch (e: Exception) { "" }
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (this::contentWebView.isInitialized && contentWebView.canGoBack()) {
            contentWebView.goBack()
        } else {
            super.onBackPressed()
        }
    }

    override fun onDestroy() {
        try { unregisterReceiver(downloadReceiver) } catch (e: Exception) {}
        try { tts?.stop(); tts?.shutdown() } catch (e: Exception) {}
        tts = null
        ttsReady = false
        if (this::contentWebView.isInitialized) contentWebView.destroy()
        if (this::uiWebView.isInitialized) uiWebView.destroy()
        super.onDestroy()
    }
}
