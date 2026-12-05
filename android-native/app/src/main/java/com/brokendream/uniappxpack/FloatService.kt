package com.brokendream.uniappxpack

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import kotlin.math.abs

class FloatService : Service() {
    private lateinit var wm: WindowManager
    private var ball: View? = null
    private var lp: WindowManager.LayoutParams? = null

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
        showBall()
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

    private fun showBall() {
        val size = dp(56)
        val tv = TextView(this).apply {
            text = "🌐"
            setTextColor(Color.WHITE)
            textSize = 22f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#4A90E2"))
            }
        }
        val p = WindowManager.LayoutParams(
            size, size,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )
        p.gravity = Gravity.TOP or Gravity.START
        p.x = dp(12)
        p.y = resources.displayMetrics.heightPixels / 3
        tv.setOnTouchListener(Touch())
        ball = tv
        lp = p
        try { wm.addView(tv, p) } catch (e: Exception) {
            Log.e("FloatService", "addView failed", e)
            stopSelf()
        }
    }

    private inner class Touch : View.OnTouchListener {
        var sx = 0
        var sy = 0
        var tx = 0f
        var ty = 0f
        var moved = false
        override fun onTouch(v: View, e: MotionEvent): Boolean {
            val p = lp ?: return false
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
                    if (!moved) { open(); return true }
                    snap(v, p)
                    return true
                }
            }
            return false
        }
    }

    private fun snap(v: View, p: WindowManager.LayoutParams) {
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

    private fun open() {
        try {
            val i = Intent(this, MainActivity::class.java)
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            startActivity(i)
        } catch (e: Exception) {
            Log.e("FloatService", "open failed", e)
        }
    }

    override fun onDestroy() {
        ball?.let { try { wm.removeView(it) } catch (e: Exception) {} }
        ball = null
        super.onDestroy()
    }
}
