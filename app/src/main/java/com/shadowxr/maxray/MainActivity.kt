package com.shadowxr.maxray

import android.app.Activity
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

import androidx.browser.trusted.TrustedWebActivityIntentBuilder

import com.google.androidbrowserhelper.trusted.QualityEnforcer
import com.google.androidbrowserhelper.trusted.TwaLauncher
import com.shadowxr.maxray.security.AccessCheck
import com.shadowxr.maxray.security.CheckResult
import com.shadowxr.maxray.security.RegionConfig

class MainActivity : Activity() {

    private var twaLauncher: TwaLauncher? = null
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
                    is CheckResult.Blocked -> showMessage(
                        "Доступ ограничен",
                        result.reason,
                        "Повторить проверку"
                    ) {
                        checkAccess()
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

    private fun openMax() {
        if (launchStarted) return
        launchStarted = true

        val launcher = TwaLauncher(this)
        twaLauncher = launcher

        val builder = TrustedWebActivityIntentBuilder(
            Uri.parse("https://web.max.ru/")
        )

        // If MAX's origin does not publish the matching Digital Asset Links
        // statement, Chrome will safely fall back to a Custom Tab with browser UI.
        launcher.launch(
            builder,
            QualityEnforcer(),
            null,
            Runnable {
                finish()
            }
        )
    }

    override fun onDestroy() {
        twaLauncher?.destroy()
        twaLauncher = null
        super.onDestroy()
    }
}
