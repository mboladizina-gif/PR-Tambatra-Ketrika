package com.example.prbot

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var statusText: TextView
    private lateinit var toggleBtn: Button
    private lateinit var accBtn: Button

    private val uiHandler = Handler(Looper.getMainLooper())
    private val statusUpdater = object : Runnable {
        override fun run() {
            val accEnabled = isAccessibilityServiceEnabled()
            val done = PrAccessibilityService.completedTasks
            val max = PrAccessibilityService.maxTasks

            if (PrAccessibilityService.isRunning && done >= max) {
                PrAccessibilityService.isRunning = false
            }

            toggleBtn.text = if (PrAccessibilityService.isRunning) "STOP" else "START"
            statusText.text = if (!accEnabled) {
                "Asa: $done/$max • Alefaso Accessibilité"
            } else if (PrAccessibilityService.isRunning) {
                "Asa: $done/$max • ${PrAccessibilityService.lastAction}"
            } else {
                "Asa: $done/$max • Mijanona"
            }

            uiHandler.postDelayed(this, 600L)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        val controlBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#1E1E2E"))
            setPadding(20, 14, 20, 14)
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        statusText = TextView(this).apply {
            text = "Asa: 0/5 • Mijanona"
            setTextColor(Color.WHITE)
            textSize = 13f
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }

        accBtn = Button(this).apply {
            text = "ACC"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        toggleBtn = Button(this).apply {
            text = "START"
            setOnClickListener {
                if (!isAccessibilityServiceEnabled()) {
                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    return@setOnClickListener
                }
                if (PrAccessibilityService.isRunning) {
                    PrAccessibilityService.isRunning = false
                    PrAccessibilityService.lastAction = "Najanona"
                } else {
                    if (PrAccessibilityService.completedTasks >= PrAccessibilityService.maxTasks) {
                        PrAccessibilityService.completedTasks = 0
                    }
                    PrAccessibilityService.resetFlowState()
                    PrAccessibilityService.isRunning = true
                    PrAccessibilityService.lastAction = "Manomboka..."
                    val url = webView.url ?: ""
                    if (!url.contains("pr.social/tasks", ignoreCase = true)) {
                        webView.loadUrl("https://pr.social/tasks")
                    }
                }
            }
        }

        controlBar.addView(statusText)
        controlBar.addView(accBtn)
        controlBar.addView(toggleBtn)

        webView = WebView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.databaseEnabled = true
            settings.cacheMode = WebSettings.LOAD_DEFAULT
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW

            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

            webViewClient = WebViewClient()
            webChromeClient = WebChromeClient()

            loadUrl("https://pr.social/tasks")
        }

        rootLayout.addView(controlBar)
        rootLayout.addView(webView)
        setContentView(rootLayout)
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val expected = "$packageName/${PrAccessibilityService::class.java.canonicalName}"
        val enabledServices = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabledServices.split(':').any { it.equals(expected, ignoreCase = true) }
    }

    override fun onResume() {
        super.onResume()
        uiHandler.removeCallbacks(statusUpdater)
        uiHandler.post(statusUpdater)
    }

    override fun onPause() {
        uiHandler.removeCallbacks(statusUpdater)
        super.onPause()
    }

    @Deprecated("Use OnBackPressedCallback in future updates")
    override fun onBackPressed() {
        if (this::webView.isInitialized && webView.canGoBack()) {
            webView.goBack()
        } else {
            @Suppress("DEPRECATION")
            super.onBackPressed()
        }
    }
}
