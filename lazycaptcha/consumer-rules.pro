# Preserve the JavaScript interface bridge
-keepclassmembers class com.lazycaptcha.LazyCaptchaActivity$TokenBridge {
    @android.webkit.JavascriptInterface <methods>;
}
