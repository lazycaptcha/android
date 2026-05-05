package com.lazycaptcha

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.ProgressBar
import androidx.appcompat.app.AppCompatActivity

/**
 * Hosts a WebView that renders the LazyCaptcha widget and posts the token
 * back via a JavaScript interface.
 */
class LazyCaptchaActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_SITE_KEY = "site_key"
        const val EXTRA_BASE_URL = "base_url"
        const val EXTRA_TYPE = "type"
        const val EXTRA_THEME = "theme"
        const val EXTRA_WIDGET = "widget"
        const val EXTRA_WIDTH = "width"
    }

    private var resolved = false

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = FrameLayout(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        val progress = ProgressBar(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                android.view.Gravity.CENTER
            )
        }
        root.addView(progress)

        val webView = WebView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadWithOverviewMode = true

            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    progress.visibility = View.GONE
                }

                override fun onReceivedError(view: WebView?, req: WebResourceRequest?, error: WebResourceError?) {
                    finishWithResult(LazyCaptchaResult.Failure(
                        error?.description?.toString() ?: "network_error"
                    ))
                }
            }

            addJavascriptInterface(TokenBridge { token ->
                finishWithResult(LazyCaptchaResult.Success(token))
            }, "AndroidBridge")
        }
        root.addView(webView)
        setContentView(root)

        val siteKey = intent.getStringExtra(EXTRA_SITE_KEY) ?: run {
            finishWithResult(LazyCaptchaResult.Failure("missing_site_key")); return
        }
        val baseUrl = intent.getStringExtra(EXTRA_BASE_URL) ?: "https://lazycaptcha.com"
        val type = intent.getStringExtra(EXTRA_TYPE) ?: "auto"
        val theme = intent.getStringExtra(EXTRA_THEME) ?: "auto"
        val widget = intent.getStringExtra(EXTRA_WIDGET) ?: "standard"
        val width = intent.getStringExtra(EXTRA_WIDTH)

        val html = LazyCaptchaHtml.render(siteKey, baseUrl, type, theme, widget, width)
        webView.loadDataWithBaseURL(baseUrl, html, "text/html", "utf-8", null)
    }

    override fun onBackPressed() {
        finishWithResult(LazyCaptchaResult.Cancelled)
    }

    private fun finishWithResult(result: LazyCaptchaResult) {
        if (resolved) return
        resolved = true
        LazyCaptcha.pendingCallback?.invoke(result)
        LazyCaptcha.pendingCallback = null
        finish()
    }

    private class TokenBridge(val onToken: (String) -> Unit) {
        @JavascriptInterface
        fun onSuccess(token: String) {
            onToken(token)
        }
    }
}
