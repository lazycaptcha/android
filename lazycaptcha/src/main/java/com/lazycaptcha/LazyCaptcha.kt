package com.lazycaptcha

import android.content.Context
import android.content.Intent

/**
 * LazyCaptcha Android SDK — main entry point.
 *
 * Usage:
 *     LazyCaptcha.configure(
 *         siteKey = "your-site-key",
 *         baseUrl = "https://lazycaptcha.com",
 *     )
 *     LazyCaptcha.present(context) { result ->
 *         when (result) {
 *             is LazyCaptchaResult.Success -> sendToServer(result.token)
 *             is LazyCaptchaResult.Failure -> handleError(result.reason)
 *             LazyCaptchaResult.Cancelled -> handleCancel()
 *         }
 *     }
 */
object LazyCaptcha {
    @Volatile private var config: LazyCaptchaConfig? = null
    @Volatile internal var pendingCallback: ((LazyCaptchaResult) -> Unit)? = null

    /**
     * Configure the SDK once at app startup (typically in Application.onCreate).
     */
    fun configure(
        siteKey: String,
        baseUrl: String = "https://lazycaptcha.com",
        type: String = "auto",
        theme: String = "auto",
        widget: String = "standard",
        width: String? = null,
    ) {
        require(siteKey.isNotBlank()) { "siteKey cannot be blank" }
        config = LazyCaptchaConfig(siteKey, baseUrl.trimEnd('/'), type, theme, widget, width)
    }

    internal fun requireConfig(): LazyCaptchaConfig {
        return config ?: error(
            "LazyCaptcha is not configured. Call LazyCaptcha.configure(siteKey = ...) first."
        )
    }

    /**
     * Present the CAPTCHA challenge in a modal activity.
     */
    fun present(
        context: Context,
        onResult: (LazyCaptchaResult) -> Unit,
    ) {
        val cfg = requireConfig()
        pendingCallback = onResult
        val intent = Intent(context, LazyCaptchaActivity::class.java).apply {
            putExtra(LazyCaptchaActivity.EXTRA_SITE_KEY, cfg.siteKey)
            putExtra(LazyCaptchaActivity.EXTRA_BASE_URL, cfg.baseUrl)
            putExtra(LazyCaptchaActivity.EXTRA_TYPE, cfg.type)
            putExtra(LazyCaptchaActivity.EXTRA_THEME, cfg.theme)
            putExtra(LazyCaptchaActivity.EXTRA_WIDGET, cfg.widget)
            putExtra(LazyCaptchaActivity.EXTRA_WIDTH, cfg.width)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

data class LazyCaptchaConfig(
    val siteKey: String,
    val baseUrl: String,
    val type: String,
    val theme: String,
    val widget: String,
    val width: String?,
)

sealed class LazyCaptchaResult {
    data class Success(val token: String) : LazyCaptchaResult()
    data class Failure(val reason: String) : LazyCaptchaResult()
    data object Cancelled : LazyCaptchaResult()
}
