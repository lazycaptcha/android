package com.lazycaptcha

/**
 * HTML shell that loads the LazyCaptcha widget and posts the resulting token
 * back to the Android host via the `AndroidBridge.onSuccess` JS interface.
 */
internal object LazyCaptchaHtml {

    fun render(
        siteKey: String,
        baseUrl: String,
        type: String,
        theme: String,
        widget: String,
        width: String?
    ): String {
        val scriptUrl = "$baseUrl/api/captcha/v1/lazycaptcha.js"
        val widthAttr = width?.let { " data-width=\"${it.htmlEscape()}\"" } ?: ""
        return """
<!DOCTYPE html>
<html>
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<style>
    body { margin:0; padding:24px; display:flex; align-items:center; justify-content:center;
           min-height:100vh; font-family:-apple-system,BlinkMacSystemFont,sans-serif;
           background:${if (theme == "dark") "#1a1a2e" else "#ffffff"}; }
    #container { width:100%; max-width:500px; }
</style>
</head>
<body>
    <div id="container">
        <div class="lazycaptcha"
             data-sitekey="${siteKey.htmlEscape()}"
             data-type="${type.htmlEscape()}"
             data-theme="${theme.htmlEscape()}"
             data-widget="${widget.htmlEscape()}"$widthAttr></div>
    </div>
    <script src="${scriptUrl.htmlEscape()}" async defer></script>
    <script>
        // Wait for widget to render + user to solve, then bridge the token back.
        (function waitForToken() {
            var el = document.querySelector('.lazycaptcha');
            if (!el) { setTimeout(waitForToken, 200); return; }

            // Poll for a token injected by the widget into a parent form (or on itself).
            // LazyCaptcha's widget doesn't require a form in this shell, so we use its
            // public getToken() API instead.
            var check = setInterval(function () {
                if (window.LazyCaptcha && typeof window.LazyCaptcha.getToken === 'function') {
                    var t = window.LazyCaptcha.getToken(el);
                    if (t) {
                        clearInterval(check);
                        if (window.AndroidBridge && AndroidBridge.onSuccess) {
                            AndroidBridge.onSuccess(t);
                        }
                    }
                }
            }, 300);
        })();
    </script>
</body>
</html>
        """.trimIndent()
    }

    private fun String.htmlEscape() =
        replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
            .replace("\"", "&quot;").replace("'", "&#39;")
}
