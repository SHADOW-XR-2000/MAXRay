package com.shadowxr.maxray

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

import org.json.JSONObject
import org.json.JSONTokener

import com.shadowxr.maxray.security.AccessCheck
import com.shadowxr.maxray.security.CheckResult
import com.shadowxr.maxray.security.RegionConfig

class MainActivity : Activity() {

    private var webView: WebView? = null
    private var launchStarted = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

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
                    is CheckResult.Allowed -> openMax()
                    is CheckResult.Blocked -> {
                        launchStarted = false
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

    private fun openMax() {
        if (launchStarted) return
        launchStarted = true

        val browser = WebView(this)

        browser.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            loadsImagesAutomatically = true
            javaScriptCanOpenWindowsAutomatically = true
            setSupportMultipleWindows(false)
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            allowFileAccess = false
            allowContentAccess = false

            if (android.os.Build.VERSION.SDK_INT >= 26) {
                safeBrowsingEnabled = true
            }
        }

        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(browser, true)
        }

        browser.webChromeClient = WebChromeClient()

        browser.webViewClient = object : WebViewClient() {

            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest
            ): Boolean {
                val scheme = request.url.scheme?.lowercase()
                return scheme != "https" && scheme != "http"
            }

            override fun onPageFinished(
                view: WebView,
                url: String?
            ) {
                super.onPageFinished(view, url)

                if (url?.startsWith("https://web.max.ru") == true) {
                    view.postDelayed({
                        diagnosePushSupport(view)
                    }, 8000)
                }
            }

            override fun onReceivedError(
                view: WebView,
                request: WebResourceRequest,
                error: WebResourceError
            ) {
                if (request.isForMainFrame) {
                    Toast.makeText(
                        this@MainActivity,
                        "Ошибка загрузки. Проверьте интернет и обновите страницу.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }

        webView = browser

        setContentView(
            browser,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        browser.loadUrl("https://web.max.ru/")
    }

    private fun diagnosePushSupport(view: WebView) {
        val script = """
            (async function() {
                try {
                    const swAvailable =
                        'serviceWorker' in navigator;

                    const pushAvailable =
                        typeof window.PushManager !== 'undefined';

                    const notificationAvailable =
                        typeof window.Notification !== 'undefined';

                    const permission = notificationAvailable
                        ? Notification.permission
                        : 'unavailable';

                    let registrations = [];

                    if (swAvailable) {
                        const regs =
                            await navigator.serviceWorker.getRegistrations();

                        registrations = await Promise.all(
                            regs.map(async (r) => {
                                let subscribed = false;

                                try {
                                    if (r.pushManager) {
                                        const sub =
                                            await r.pushManager.getSubscription();

                                        subscribed = sub !== null;
                                    }
                                } catch (e) {}

                                return {
                                    scope: r.scope,
                                    pushManager: !!r.pushManager,
                                    subscribed: subscribed
                                };
                            })
                        );
                    }

                    return JSON.stringify({
                        serviceWorker: swAvailable,
                        pushManager: pushAvailable,
                        notification: notificationAvailable,
                        notificationPermission: permission,
                        registrations: registrations.length,
                        activeSubscription:
                            registrations.some(r => r.subscribed),
                        details: registrations
                    });

                } catch (e) {
                    return JSON.stringify({
                        error: String(e)
                    });
                }
            })();
        """.trimIndent()

        view.evaluateJavascript(script) { result ->
            try {
                val decoded =
                    JSONTokener(result).nextValue() as? String ?: result

                Log.i("MaxRayPushDiag", decoded)

                val data = JSONObject(decoded)

                val message = """
                    Service Worker: ${data.optBoolean("serviceWorker")}
                    PushManager: ${data.optBoolean("pushManager")}
                    Notifications: ${data.optBoolean("notification")}
                    Permission: ${data.optString("notificationPermission")}
                    Registrations: ${data.optInt("registrations")}
                    Active subscription: ${data.optBoolean("activeSubscription")}
                """.trimIndent()

                runOnUiThread {
                    Toast.makeText(
                        this,
                        message,
                        Toast.LENGTH_LONG
                    ).show()
                }

            } catch (e: Exception) {
                Log.e("MaxRayPushDiag", "Diagnostic error", e)
            }
        }
    }

    private fun showMessage(
        title: String,
        message: String,
        buttonText: String? = null,
        action: (() -> Unit)? = null
    ) {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(36, 36, 36, 36)
            setBackgroundColor(Color.rgb(17, 24, 39))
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
                    setOnClickListener { action() }
                }
            )
        }

        setContentView(
            panel,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
    }

    @Deprecated("Deprecated in Android API 33")
    override fun onBackPressed() {
        val browser = webView

        if (browser != null && browser.canGoBack()) {
            browser.goBack()
        } else {
            super.onBackPressed()
        }
    }

    override fun onDestroy() {
        webView?.apply {
            stopLoading()
            webChromeClient = null
            webViewClient = WebViewClient()
            (parent as? ViewGroup)?.removeView(this)
            destroy()
        }

        webView = null
        super.onDestroy()
    }
}
