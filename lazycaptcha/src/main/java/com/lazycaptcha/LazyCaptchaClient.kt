package com.lazycaptcha

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Server-side verification client for use inside your own backend code (e.g.
 * in an Android app that has its own secret key baked in — which you should
 * avoid). For production, verify tokens on your server, not the device.
 *
 * Included here for local testing and for Kotlin Multiplatform projects where
 * the Android module shares code with a backend.
 */
class LazyCaptchaClient(
    private val secretKey: String,
    private val baseUrl: String = "https://lazycaptcha.com",
    private val timeoutSeconds: Long = 5,
) {
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(timeoutSeconds, TimeUnit.SECONDS)
        .readTimeout(timeoutSeconds, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json".toMediaType()

    suspend fun verify(token: String, remoteIp: String? = null): VerifyResult = withContext(Dispatchers.IO) {
        if (token.isBlank()) return@withContext VerifyResult.Failure("missing_token")

        val payload = JSONObject().apply {
            put("secret", secretKey)
            put("token", token)
            remoteIp?.let { put("remote_ip", it) }
        }.toString()

        val request = Request.Builder()
            .url("${baseUrl.trimEnd('/')}/api/captcha/v1/verify")
            .post(payload.toRequestBody(jsonMedia))
            .header("Accept", "application/json")
            .build()

        try {
            http.newCall(request).execute().use { response ->
                val body = response.body?.string() ?: return@withContext VerifyResult.Failure("empty_response")
                val json = JSONObject(body)
                val success = json.optBoolean("success", false)
                if (success) {
                    VerifyResult.Success(
                        score = json.optDouble("score", -1.0).takeIf { it >= 0 },
                        hostname = json.optString("hostname").ifBlank { null },
                        challengeTs = json.optString("challenge_ts").ifBlank { null },
                    )
                } else {
                    VerifyResult.Failure(json.optString("error", "verification_failed"))
                }
            }
        } catch (e: Exception) {
            VerifyResult.Failure("request_failed: ${e.message}")
        }
    }

    sealed class VerifyResult {
        data class Success(val score: Double?, val hostname: String?, val challengeTs: String?) : VerifyResult()
        data class Failure(val reason: String) : VerifyResult()
    }
}
