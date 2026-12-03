package com.brokendream.uniappxpack

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.util.TypedValue
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout

class MainActivity : Activity() {
    private lateinit var contentWebView: WebView
    private lateinit var uiWebView: WebView

    // 与 shared/ui/index.html 的 Android 布局严格对应
    // 顶部地址栏 50dp、底部 dock 56dp；改动这里要同步改 HTML
    private val topBarHeightDp = 50
    private val bottomDockHeightDp = 56

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = FrameLayout(this)

        // 底层：网页内容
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
        contentWebView.webViewClient = WebViewClient()
        contentWebView.webChromeClient = WebChromeClient()
        contentWebView.loadUrl("about:blank")

        val contentParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        )
        contentParams.topMargin = dp(topBarHeightDp)
        contentParams.bottomMargin = dp(bottomDockHeightDp)
        root.addView(contentWebView, contentParams)

        // 上层：浏览器 UI（透明背景）
        uiWebView = WebView(this)
        val us: WebSettings = uiWebView.settings
        us.javaScriptEnabled = true
        us.domStorageEnabled = true
        us.allowFileAccess = true
        us.allowContentAccess = true
        uiWebView.setBackgroundColor(Color.TRANSPARENT)
        uiWebView.webViewClient = WebViewClient()
        uiWebView.webChromeClient = WebChromeClient()
        uiWebView.loadUrl("file:///android_asset/shared/ui/index.html")

        val uiParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        )
        root.addView(uiWebView, uiParams)

        setContentView(root)
    }

    private fun dp(v: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        v.toFloat(),
        resources.displayMetrics
    ).toInt()

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (this::contentWebView.isInitialized && contentWebView.canGoBack()) {
            contentWebView.goBack()
        } else {
            super.onBackPressed()
        }
    }

    override fun onDestroy() {
        if (this::contentWebView.isInitialized) contentWebView.destroy()
        if (this::uiWebView.isInitialized) uiWebView.destroy()
        super.onDestroy()
    }
}
