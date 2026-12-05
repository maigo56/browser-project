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
        showBall()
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

    private fun hideCard() {
        cardWebView?.let { try { it.destroy() } catch (e: Exception) {} }
        cardWebView = null
        cardView?.let { try { wm.removeView(it) } catch (e: Exception) {} }
        cardView = null
        cardLp = null
    }

    private fun showBall() {
        hideCard()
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
        hideCard()
        val sw = resources.displayMetrics.widthPixels
        val sh = resources.displayMetrics.heightPixels
        val cw = (sw * 0.85).toInt()
        val ch = (sh * 0.6).toInt()

        val root = FrameLayout(this)
        root.setBackgroundColor(Color.WHITE)

        val wv = WebView(this)
        val ws: WebSettings = wv.settings
        ws.javaScriptEnabled = true
        ws.domStorageEnabled = true
        ws.useWideViewPort = true
        ws.loadWithOverviewMode = true
        wv.webViewClient = WebViewClient()
        wv.loadUrl(lastUrl)
        root.addView(wv, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        cardWebView = wv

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
            startActivity(i)
        } catch (e: Exception) {
            Log.e("FloatService", "open main failed", e)
        }
    }

    override fun onDestroy() {
        try { unregisterReceiver(receiver) } catch (e: Exception) {}
        hideAll()
        super.onDestroy()
    }
}
