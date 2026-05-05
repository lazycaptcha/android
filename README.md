# LazyCaptcha Android SDK

Self-hostable CAPTCHA for Android apps. Pure Kotlin, WebView-based, AndroidX.

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)
[![minSdk](https://img.shields.io/badge/minSdk-24-blue.svg)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-1.9-purple.svg)](https://kotlinlang.org/)

## Installation

### Maven Central

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
    repositories { mavenCentral() }
}

// app/build.gradle.kts
dependencies {
    implementation("com.lazycaptcha:lazycaptcha:2.0.0")
}
```

### JitPack (alternative)

```kotlin
dependencyResolutionManagement {
    repositories {
        maven("https://jitpack.io")
    }
}
dependencies {
    implementation("com.github.yourusername:lazycaptcha-android-sdk:v2.0.0")
}
```

## Setup

In your `Application.onCreate()` (or anywhere early):

```kotlin
import com.lazycaptcha.LazyCaptcha

class MyApp : Application() {
    override fun onCreate() {
        super.onCreate()
        LazyCaptcha.configure(
            siteKey = "your-site-key-uuid",
            baseUrl = "https://lazycaptcha.com",  // or self-hosted
            type = "auto",
            theme = "light",
            widget = "standard",
            width = "420px",
        )
    }
}
```

`widget` accepts `standard`, `compact`, `newsletter`, or `login`. `newsletter` stays intentionally skinny, and `width` is capped at `500px` by the hosted widget.

## Usage

### Present a CAPTCHA challenge

```kotlin
import com.lazycaptcha.LazyCaptcha
import com.lazycaptcha.LazyCaptchaResult

LazyCaptcha.present(context) { result ->
    when (result) {
        is LazyCaptchaResult.Success -> {
            val token = result.token
            // Send to your backend for verification
            lifecycleScope.launch {
                submitFormWithToken(token)
            }
        }
        is LazyCaptchaResult.Failure -> {
            Toast.makeText(context, "Captcha failed: ${result.reason}", Toast.LENGTH_SHORT).show()
        }
        LazyCaptchaResult.Cancelled -> {
            // User hit back
        }
    }
}
```

The SDK opens a modal `LazyCaptchaActivity` with the widget. When the user completes the challenge flow, the activity closes and your callback fires with the token.

### Verify on your backend

Do this server-side. Your backend calls:

```
POST {base_url}/api/captcha/v1/verify
Content-Type: application/json

{
  "secret": "YOUR_SECRET_KEY",
  "token": "<token from SDK>",
  "remote_ip": "<optional client IP>"
}
```

A sample Kotlin client (`LazyCaptchaClient`) is bundled for local testing and shared-code projects — **do not embed your secret key in the app**.

## AndroidManifest

The SDK's own manifest already declares `LazyCaptchaActivity`. You only need to ensure your app has:

```xml
<uses-permission android:name="android.permission.INTERNET" />
```

which most apps already have.

## ProGuard / R8

No extra rules needed — the SDK ships a `consumer-rules.pro` that Gradle picks up automatically.

## Compatibility

- Min SDK: 24 (Android 7.0)
- Target SDK: 34
- Kotlin: 1.9+
- AndroidX only (no support-library variants)

## License

[MIT](LICENSE)
