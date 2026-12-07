package com.freebuff.subscribers.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

/**
 * إعدادات ربط Firebase Realtime Database.
 * المصادقة مجهولة (Anonymous) ثم REST على قاعدة البيانات.
 */
data class FirebaseConfig(
    val dbUrl: String = "",
    val apiKey: String = "",
    val token: String = ""
) {
    val ready: Boolean get() = dbUrl.isNotBlank() && apiKey.isNotBlank()

    fun root(): String {
        var url = dbUrl.trim().trimEnd('/')
        if (url.isEmpty()) return ""
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "https://$url"
        }
        return url
    }
}

class FirebaseException(message: String) : Exception(message)

object FirebaseSync {

    private const val SIGN_UP = "https://identitytoolkit.googleapis.com/v1/accounts:signUp?key="

    private fun readAll(connection: HttpURLConnection): String {
        val stream = if (connection.responseCode in 200..299) {
            connection.inputStream
        } else {
            connection.errorStream
        }
        val text = stream?.let { input ->
            BufferedReader(InputStreamReader(input, Charsets.UTF_8)).use { it.readText() }
        } ?: ""
        return text
    }

    private fun errorMessage(raw: String, code: Int): String {
        val detail = runCatching {
            JSONObject(raw).getJSONObject("error").optString("message")
        }.getOrNull().orEmpty()
        return when {
            detail.contains("OPERATION_NOT_ALLOWED") ->
                "المصادقة المجهولة غير مفعّلة في Firebase (Authentication ← Anonymous)."
            detail.contains("API_KEY_INVALID") || detail.contains("INVALID_API_KEY") ->
                "مفتاح API غير صحيح."
            detail.contains("PERMISSION_DENIED") ->
                "قاعدة البيانات ترفض القراءة/الكتابة — عدّل قواعد Realtime Database."
            detail.isNotBlank() -> "$detail (HTTP $code)"
            else -> "فشل الاتصال بـ Firebase (HTTP $code)."
        }
    }

    suspend fun signIn(apiKey: String): String = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) throw FirebaseException("أدخل مفتاح API أولاً.")
        val connection = URL(SIGN_UP + apiKey).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 15000
            connection.readTimeout = 15000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            val body = """{"returnSecureToken":true}"""
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val raw = readAll(connection)
            if (code !in 200..299) throw FirebaseException(errorMessage(raw, code))
            val token = JSONObject(raw).optString("idToken")
            if (token.isBlank()) throw FirebaseException("لم يصل رمز الدخول من Firebase.")
            token
        } catch (e: FirebaseException) {
            throw e
        } catch (e: Exception) {
            throw FirebaseException("تعذر الوصول إلى Firebase: ${e.message ?: "خطأ شبكة"}")
        } finally {
            connection.disconnect()
        }
    }

    suspend fun pull(config: FirebaseConfig): String = withContext(Dispatchers.IO) {
        val url = config.root() + "/subscribers.json?auth=" + config.token
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 15000
            connection.readTimeout = 15000
            val code = connection.responseCode
            val raw = readAll(connection)
            if (code !in 200..299) throw FirebaseException(errorMessage(raw, code))
            raw
        } catch (e: FirebaseException) {
            throw e
        } catch (e: Exception) {
            throw FirebaseException("تعذر قراءة البيانات: ${e.message ?: "خطأ شبكة"}")
        } finally {
            connection.disconnect()
        }
    }

    suspend fun push(config: FirebaseConfig, payload: String): Unit = withContext(Dispatchers.IO) {
        val url = config.root() + "/subscribers.json?auth=" + config.token
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "PUT"
            connection.connectTimeout = 15000
            connection.readTimeout = 15000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val raw = readAll(connection)
            if (code !in 200..299) throw FirebaseException(errorMessage(raw, code))
        } catch (e: FirebaseException) {
            throw e
        } catch (e: Exception) {
            throw FirebaseException("تعذر رفع البيانات: ${e.message ?: "خطأ شبكة"}")
        } finally {
            connection.disconnect()
        }
    }
}
