package com.shadowxr.maxray

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

import com.shadowxr.maxray.security.AccessCheck
import com.shadowxr.maxray.security.CheckResult
import com.shadowxr.maxray.security.RegionConfig

class MainActivity : Activity() {

    private lateinit var root: FrameLayout

    private var webView: WebView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        root = FrameLayout(this)
        setContentView(root)

        showMessage(
            "MaxRay",
            "Проверяем VPN, прокси и регион..."
        )

        checkAccess()
    }

    private fun checkAccess() {

        Thread {

            val result = AccessCheck(
                this,
                RegionConfig.ALLOWED_COUNTRIES
            ).run()

            runOnUiThread {

                when (result) {

                    is CheckResult.Allowed -> {
                        openMax()
                    }

                    is CheckResult.Blocked -> {

                        showMessage(
                            "Доступ ограничен",
                            result.reason,
                            "Повторить проверку"
                        ) {
                            checkAccess()
                        }
                    }
                }
            }

        }.start()
    }

    private fun showMessage(
        title: String,
        message: String,
        buttonText: String? = null,
        action: (() -> Unit)? = null
    ) {

        webView?.stopLoading()
        webView?.destroy()
        webView = null

        root.removeAllViews()

        val panel = LinearLayout(this).apply {

            orientation = LinearLayout.VERTICAL

            gravity = Gravity.CENTER

            setPadding(36, 36, 36, 36)

            setBackgroundColor(
                Color.rgb(17, 24, 39)
            )
        }

        panel.addView(
            TextView(this).apply {

                text = title
                textSize = 26f

                setTextColor(Color.WHITE)

                gravity = Gravity.CENTER
            }
        )

        panel.addView(
            TextView(this).apply {

                text = message
                textSize = 16f

                setTextColor(Color.LTGRAY)

                gravity = Gravity.CENTER

                setPadding(0, 20, 0, 20)
            }
        )

        if (buttonText != null && action != null) {

            panel.addView(
                Button(this).apply {

                    text = buttonText

                    setOnClickListener {
                        action()
                    }
                }
            )
        }

        root.addView(
            panel,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun openMax() {

        root.removeAllViews()

        val view = WebView(this)

        webView = view

        view.settings.apply {

            javaScriptEnabled = true
            domStorageEnabled = true

            allowFileAccess = false
            allowContentAccess = false

            javaScriptCanOpenWindowsAutomatically = false

            setSupportMultipleWindows(false)
        }

        CookieManager.getInstance().setAcceptCookie(true)

        CookieManager.getInstance()
            .setAcceptThirdPartyCookies(view, true)

        view.webViewClient = object : WebViewClient() {

            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest
            ): Boolean {

                val uri: Uri = request.url

                val host = uri.host.orEmpty()

                val isMaxHost =
                    host == "max.ru" ||
                    host.endsWith(".max.ru")

                return uri.scheme != "https" || !isMaxHost
            }
        }

        view.webChromeClient = WebChromeClient()

        root.addView(
            view,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        view.loadUrl("https://web.max.ru/")
    }

    @Deprecated("Deprecated in Android")
    override fun onBackPressed() {

        if (webView?.canGoBack() == true) {
            webView?.goBack()
        } else {
            super.onBackPressed()
        }
    }

    override fun onDestroy() {

        webView?.stopLoading()
        webView?.destroy()

        webView = null

        super.onDestroy()
    }
}