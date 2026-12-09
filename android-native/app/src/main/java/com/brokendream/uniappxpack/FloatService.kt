package com.brokendream.uniappxpack

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.text.TextUtils
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs

class FloatService : Service() {
    companion object {
        const val ACTION_HIDE_ALL = "com.brokendream.portablebrowser.HIDE_ALL"
        const val ACTION_SHOW_CARD = "com.brokendream.portablebrowser.SHOW_CARD"
        const val EXTRA_URL = "url"
        const val EXTRA_TITLE = "title"
    }

    private lateinit var wm: WindowManager
    private var ballView: View? = null
    private var ballLp: WindowManager.LayoutParams? = null
    private var cardView: FrameLayout? = null
    private var cardLp: WindowManager.LayoutParams? = null
    private var cardWebView: WebView? = null
    private var lastUrl: String = "about:blank"
    private var lastTitle: String = "浮窗浏览器"
    private var tts: android.speech.tts.TextToSpeech? = null
    @Volatile private var ttsReady = false
    @Volatile private var ttsRate = 1.0f
    private var cardTtsBtn: TextView? = null
    @Volatile private var cardTtsState: String = "idle"
    private val prefs by lazy { getSharedPreferences("browser", MODE_PRIVATE) }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                ACTION_HIDE_ALL -> hideAll()
                ACTION_SHOW_CARD -> {
                    val u = intent.getStringExtra(EXTRA_URL)
                    val t = intent.getStringExtra(EXTRA_TITLE)
                    if (!u.isNullOrBlank()) lastUrl = u
                    if (!t.isNullOrBlank()) lastTitle = t
                    showCard()
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        startForeground(1001, notif())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            Log.w("FloatService", "no overlay permission")
            stopSelf()
            return
        }
        val f = IntentFilter().apply {
            addAction(ACTION_HIDE_ALL)
            addAction(ACTION_SHOW_CARD)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(receiver, f, Context.RECEIVER_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(receiver, f)
        }
        initTts()
        showBall()
    }

    private fun initTts() {
        try { tts?.shutdown() } catch (e: Exception) {}
        tts = android.speech.tts.TextToSpeech(this) { status ->
            ttsReady = (status == android.speech.tts.TextToSpeech.SUCCESS)
            Log.d("FloatService", "TTS init status=$status ready=$ttsReady")
            if (ttsReady) {
                applySavedTtsRate()
                try { tts?.language = java.util.Locale.CHINA } catch (e: Exception) {}
                tts?.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        if (utteranceId != null) {
                            val j = org.json.JSONObject.quote(utteranceId)
                            cardWebView?.post { cardWebView?.evaluateJavascript("window.__ttsOnDone && window.__ttsOnDone($j);", null) }
                        }
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        if (utteranceId != null) {
                            val j = org.json.JSONObject.quote(utteranceId)
                            cardWebView?.post { cardWebView?.evaluateJavascript("window.__ttsOnDone && window.__ttsOnDone($j);", null) }
                        }
                    }
                })
            }
        }
    }

    private fun applySavedTtsRate() {
        try {
            val s = prefs.getString("settings", "{}") ?: "{}"
            val obj = org.json.JSONObject(s)
            if (obj.has("rate")) {
                ttsRate = Math.max(0.5f, Math.min(2f, obj.optDouble("rate", 1.0).toFloat()))
            }
        } catch (e: Exception) {}
    }

    private fun readSettingsForJs(): org.json.JSONObject? {
        return try {
            val s = prefs.getString("settings", "{}") ?: "{}"
            val obj = org.json.JSONObject(s)
            if (obj.length() == 0) null else obj
        } catch (e: Exception) { null }
    }

    inner class TtsBridge {
        @android.webkit.JavascriptInterface
        fun speak(text: String?, utteranceId: String?) {
            if (text.isNullOrBlank() || utteranceId.isNullOrBlank() || !ttsReady) return
            try {
                tts?.setSpeechRate(ttsRate)
                val p = android.os.Bundle()
                tts?.speak(text, android.speech.tts.TextToSpeech.QUEUE_FLUSH, p, utteranceId)
            } catch (e: Exception) {}
        }
        @android.webkit.JavascriptInterface
        fun stop() { try { tts?.stop() } catch (e: Exception) {} }
        @android.webkit.JavascriptInterface
        fun setRate(rate: Double) { ttsRate = rate.toFloat() }
        @android.webkit.JavascriptInterface
        fun onStateChanged(state: String?, index: Int, total: Int) {
            val st = state ?: "idle"
            cardTtsState = st
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                val b = cardTtsBtn ?: return@post
                when (st) {
                    "reading" -> b.text = "⏸"
                    "paused" -> b.text = "▶"
                    else -> b.text = "🔊"
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val u = intent?.getStringExtra(EXTRA_URL)
        val t = intent?.getStringExtra(EXTRA_TITLE)
        if (!u.isNullOrBlank()) {
            lastUrl = u
            if (!t.isNullOrBlank()) lastTitle = t
            showCard()
        }
        return START_STICKY
    }

    private fun notif(): Notification {
        val cid = "float_service"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(cid) == null) {
                nm.createNotificationChannel(NotificationChannel(cid, "浮窗服务", NotificationManager.IMPORTANCE_LOW))
            }
            return Notification.Builder(this, cid)
                .setContentTitle("浮窗运行中")
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .setOngoing(true)
                .build()
        }
        return Notification.Builder(this)
            .setContentTitle("浮窗运行中")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setOngoing(true)
            .build()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun updateFloatNav(back: TextView, fwd: TextView, wv: WebView) {
        back.alpha = if (wv.canGoBack()) 1f else 0.35f
        fwd.alpha = if (wv.canGoForward()) 1f else 0.35f
    }

    private fun overlayType(): Int = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
    else
        @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE

    private fun hideAll() {
        hideBall()
        hideCard()
    }

    private fun hideBall() {
        ballView?.let { try { wm.removeView(it) } catch (e: Exception) {} }
        ballView = null
        ballLp = null
    }

    private fun hideCard(destroy: Boolean = true) {
        try { tts?.stop() } catch (e: Exception) {}
        cardTtsBtn = null
        cardTtsState = "idle"
        cardView?.let { try { wm.removeView(it) } catch (e: Exception) {} }
        if (destroy) {
            cardWebView?.let { try { it.destroy() } catch (e: Exception) {} }
            cardWebView = null
            cardView = null
            cardLp = null
        }
    }

    private fun showBall() {
        hideCard(destroy = false)
        if (ballView != null) return
        val size = dp(56)
        val tv = TextView(this).apply {
            text = "🌐"
            setTextColor(Color.WHITE)
            textSize = 22f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#4A90E2"))
                alpha = 160
            }
        }
        val p = WindowManager.LayoutParams(
            size, size, overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )
        p.gravity = Gravity.TOP or Gravity.START
        p.x = dp(12)
        p.y = resources.displayMetrics.heightPixels / 3
        tv.setOnTouchListener(BallTouch())
        ballView = tv
        ballLp = p
        try { wm.addView(tv, p) } catch (e: Exception) {
            Log.e("FloatService", "addView ball failed", e)
            stopSelf()
        }
    }

    private fun showCard() {
        hideBall()
        var reuseWv: WebView? = null
        val existingWv = cardWebView
        if (existingWv != null) {
            val cur = existingWv.url ?: ""
            if (cur == lastUrl || (cur == "about:blank" && lastUrl == "about:blank")) {
                try { (existingWv.parent as? FrameLayout)?.removeView(existingWv) } catch (e: Exception) {}
                reuseWv = existingWv
            }
        }
        cardView?.let { try { wm.removeView(it) } catch (e: Exception) {} }
        cardView = null
        cardLp = null
        try { tts?.stop() } catch (e: Exception) {}
        cardTtsBtn = null
        cardTtsState = "idle"
        if (reuseWv == null) {
            cardWebView?.let { try { it.destroy() } catch (e: Exception) {} }
            cardWebView = null
        }
        val sw = resources.displayMetrics.widthPixels
        val sh = resources.displayMetrics.heightPixels
        val cw = (sw * 0.85).toInt()
        val ch = (sh * 0.6).toInt()

        val root = FrameLayout(this)
        root.setBackgroundColor(Color.WHITE)

        val wv: WebView
        if (reuseWv != null) {
            wv = reuseWv
            cardWebView = wv
        } else {
            wv = WebView(this)
            val ws: WebSettings = wv.settings
            ws.javaScriptEnabled = true
            ws.domStorageEnabled = true
            ws.useWideViewPort = true
            ws.loadWithOverviewMode = true
            cardWebView = wv
            wv.addJavascriptInterface(TtsBridge(), "TtsBridge")
        }
        val wvLp = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        // 顶部让位：44dp 标题栏 + 40dp 地址栏
        wvLp.topMargin = dp(44 + 40)
        root.addView(wv, wvLp)

        val bh = dp(44)
        val bar = LinearLayout(this)
        bar.orientation = LinearLayout.HORIZONTAL
        bar.setBackgroundColor(Color.parseColor("#F0F5F6F7"))
        bar.gravity = Gravity.CENTER_VERTICAL

        val title = TextView(this)
        title.text = lastTitle
        title.textSize = 12f
        title.setTextColor(Color.parseColor("#333333"))
        title.maxLines = 1
        title.ellipsize = TextUtils.TruncateAt.END
        val tlp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        tlp.setMargins(dp(10), 0, dp(6), 0)
        bar.addView(title, tlp)

        fun addBtn(label: String, cb: () -> Unit) {
            val b = TextView(this)
            b.text = label
            b.textSize = 13f
            b.setTextColor(Color.parseColor("#2B5D8A"))
            b.gravity = Gravity.CENTER
            b.setOnClickListener { cb() }
            bar.addView(b, LinearLayout.LayoutParams(dp(44), bh))
        }
        addBtn("收起") { showBall() }
        addBtn("展开") { openMain(); hideAll() }
        addBtn("✕") { hideAll() }
        root.addView(bar, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, bh, Gravity.TOP))

        val addrH = dp(40)
        val addrBar = LinearLayout(this)
        addrBar.orientation = LinearLayout.HORIZONTAL
        addrBar.setBackgroundColor(Color.WHITE)
        addrBar.gravity = Gravity.CENTER_VERTICAL
        addrBar.setPadding(dp(4), 0, dp(4), 0)

        val backBtn = TextView(this).apply {
            text = "←"
            textSize = 16f
            setTextColor(Color.parseColor("#555555"))
            gravity = Gravity.CENTER
        }
        val fwdBtn = TextView(this).apply {
            text = "→"
            textSize = 16f
            setTextColor(Color.parseColor("#555555"))
            gravity = Gravity.CENTER
        }
        val refreshBtn = TextView(this).apply {
            text = "↻"
            textSize = 16f
            setTextColor(Color.parseColor("#555555"))
            gravity = Gravity.CENTER
        }
        val input = android.widget.EditText(this).apply {
            hint = "输入网址或搜索"
            textSize = 13f
            setSingleLine(true)
            setBackgroundColor(Color.parseColor("#F0F5F6F7"))
            setPadding(dp(10), 0, dp(10), 0)
            imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_GO
        }

        addrBar.addView(backBtn, LinearLayout.LayoutParams(dp(36), dp(36)))
        addrBar.addView(fwdBtn, LinearLayout.LayoutParams(dp(36), dp(36)))
        addrBar.addView(refreshBtn, LinearLayout.LayoutParams(dp(36), dp(36)))
        val ilp = LinearLayout.LayoutParams(0, dp(32), 1f)
        ilp.setMargins(dp(4), 0, dp(4), 0)
        addrBar.addView(input, ilp)

        val ttsBtn = TextView(this).apply {
            text = "🔊"
            textSize = 16f
            gravity = Gravity.CENTER
        }
        addrBar.addView(ttsBtn, LinearLayout.LayoutParams(dp(36), dp(36)))
        cardTtsBtn = ttsBtn
        cardTtsState = "idle"
        ttsBtn.setOnClickListener {
            when (cardTtsState) {
                "reading" -> wv.evaluateJavascript("window.__ttsPause && window.__ttsPause();", null)
                "paused" -> wv.evaluateJavascript("window.__ttsStart && window.__ttsStart();", null)
                else -> wv.evaluateJavascript("window.__ttsStart && window.__ttsStart();", null)
            }
        }


        wv.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                super.onPageStarted(view, url, favicon)
                updateFloatNav(backBtn, fwdBtn, wv)
            }
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                updateFloatNav(backBtn, fwdBtn, wv)
                try {
                    val js = assets.open("shared/tts/content-tts.js").bufferedReader().use { it.readText() }
                    val opts = readSettingsForJs()
                    val full = if (opts != null) js + "\n;window.__ttsSetOptions && window.__ttsSetOptions(" + opts.toString() + ");" else js
                    wv.evaluateJavascript(full, null)
                } catch (e: Exception) {
                    Log.e("FloatService", "inject tts failed", e)
                }
                if (!url.isNullOrBlank() && url != "about:blank") {
                    lastUrl = url
                    if (!input.hasFocus()) input.setText(url)
                }
            }
            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                super.doUpdateVisitedHistory(view, url, isReload)
                updateFloatNav(backBtn, fwdBtn, wv)
                if (!url.isNullOrBlank() && url != "about:blank") {
                    lastUrl = url
                    if (!input.hasFocus()) input.setText(url)
                }
                wv.postDelayed({ updateFloatNav(backBtn, fwdBtn, wv) }, 100)
            }
        }

        backBtn.setOnClickListener {
            if (wv.canGoBack()) {
                wv.goBack()
                wv.postDelayed({ updateFloatNav(backBtn, fwdBtn, wv) }, 300)
            }
        }
        fwdBtn.setOnClickListener {
            if (wv.canGoForward()) {
                wv.goForward()
                wv.postDelayed({ updateFloatNav(backBtn, fwdBtn, wv) }, 300)
            }
        }
        refreshBtn.setOnClickListener { wv.reload() }
        input.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_GO) {
                val raw = input.text.toString().trim()
                if (raw.isNotEmpty()) {
                    var u = raw
                    if (!u.startsWith("http://") && !u.startsWith("https://") && !u.startsWith("about:") && !u.startsWith("file:")) {
                        u = if (u.contains(".") && !u.contains(" ")) "https://$u" else "https://www.baidu.com/s?wd=${android.net.Uri.encode(u)}"
                    }
                    wv.loadUrl(u)
                }
                true
            } else false
        }

        if (!lastUrl.isNullOrBlank() && lastUrl != "about:blank") input.setText(lastUrl)
        updateFloatNav(backBtn, fwdBtn, wv)
        if (reuseWv == null) {
            wv.loadUrl(lastUrl)
        } else {
            wv.postDelayed({ updateFloatNav(backBtn, fwdBtn, wv) }, 100)
        }

        val addrLp = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, addrH, Gravity.TOP)
        addrLp.topMargin = bh
        root.addView(addrBar, addrLp)

        val p = WindowManager.LayoutParams(
            cw, ch, overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        )
        p.gravity = Gravity.TOP or Gravity.START
        p.x = (sw - cw) / 2
        p.y = (sh - ch) / 3
        bar.setOnTouchListener(CardDrag(root, p))

        cardView = root
        cardLp = p
        try { wm.addView(root, p) } catch (e: Exception) {
            Log.e("FloatService", "addView card failed", e)
            showBall()
        }
    }

    private inner class BallTouch : View.OnTouchListener {
        var sx = 0
        var sy = 0
        var tx = 0f
        var ty = 0f
        var moved = false
        override fun onTouch(v: View, e: MotionEvent): Boolean {
            val p = ballLp ?: return false
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    sx = p.x
                    sy = p.y
                    tx = e.rawX
                    ty = e.rawY
                    moved = false
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (e.rawX - tx).toInt()
                    val dy = (e.rawY - ty).toInt()
                    if (abs(dx) > dp(6) || abs(dy) > dp(6)) moved = true
                    p.x = sx + dx
                    p.y = sy + dy
                    try { wm.updateViewLayout(v, p) } catch (x: Exception) {}
                    return true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        showCard()
                        return true
                    }
                    snapBall(v, p)
                    return true
                }
            }
            return false
        }
    }

    private fun snapBall(v: View, p: WindowManager.LayoutParams) {
        val sw = resources.displayMetrics.widthPixels
        val sh = resources.displayMetrics.heightPixels
        val bw = dp(56)
        val m = dp(8)
        val targetX = if (p.x + bw / 2 < sw / 2) m else sw - bw - m
        val a = android.animation.ValueAnimator.ofInt(p.x, targetX)
        a.duration = 180
        a.addUpdateListener { anim ->
            p.x = anim.animatedValue as Int
            try { wm.updateViewLayout(v, p) } catch (e: Exception) {}
        }
        a.start()
        if (p.y < 0) p.y = 0
        if (p.y + bw > sh) p.y = sh - bw
        try { wm.updateViewLayout(v, p) } catch (e: Exception) {}
    }

    private inner class CardDrag(val view: FrameLayout, val p: WindowManager.LayoutParams) : View.OnTouchListener {
        var sx = 0
        var sy = 0
        var tx = 0f
        var ty = 0f
        override fun onTouch(v: View, e: MotionEvent): Boolean {
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    sx = p.x
                    sy = p.y
                    tx = e.rawX
                    ty = e.rawY
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    p.x = sx + (e.rawX - tx).toInt()
                    p.y = sy + (e.rawY - ty).toInt()
                    try { wm.updateViewLayout(view, p) } catch (x: Exception) {}
                    return true
                }
            }
            return false
        }
    }

    private fun openMain() {
        try {
            val i = Intent(this, MainActivity::class.java)
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            val curUrl = cardWebView?.url
            if (!curUrl.isNullOrBlank() && curUrl != "about:blank") {
                i.putExtra("float_open_url", curUrl)
            } else if (lastUrl.isNotBlank() && lastUrl != "about:blank") {
                i.putExtra("float_open_url", lastUrl)
            }
            hideCard(destroy = false)
            startActivity(i)
        } catch (e: Exception) {
            Log.e("FloatService", "open main failed", e)
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        Log.d("FloatService", "onTaskRemoved: try restart")
        try {
            val restart = Intent(applicationContext, FloatService::class.java)
            restart.setPackage(packageName)
            val pi = android.app.PendingIntent.getService(
                this, 1, restart,
                android.app.PendingIntent.FLAG_ONE_SHOT or android.app.PendingIntent.FLAG_IMMUTABLE
            )
            val am = getSystemService(ALARM_SERVICE) as android.app.AlarmManager
            am.set(android.app.AlarmManager.RTC, System.currentTimeMillis() + 1000, pi)
        } catch (e: Exception) {
            Log.e("FloatService", "onTaskRemoved restart failed", e)
        }
    }

    override fun onDestroy() {
        try { tts?.stop(); tts?.shutdown() } catch (e: Exception) {}
        tts = null
        ttsReady = false
        try { unregisterReceiver(receiver) } catch (e: Exception) {}
        hideAll()
        super.onDestroy()
    }
}
