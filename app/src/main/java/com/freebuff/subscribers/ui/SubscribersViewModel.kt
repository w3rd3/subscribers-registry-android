package com.freebuff.subscribers.ui

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.freebuff.subscribers.data.Currency
import com.freebuff.subscribers.data.Dates
import com.freebuff.subscribers.data.FirebaseConfig
import com.freebuff.subscribers.data.FirebaseException
import com.freebuff.subscribers.data.FirebaseSync
import com.freebuff.subscribers.data.PayMethod
import com.freebuff.subscribers.data.Subscriber
import com.freebuff.subscribers.data.SubscriberRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

class SubscribersViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = SubscriberRepository(app.applicationContext)
    private val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    var items by mutableStateOf(repository.load())
        private set

    var config by mutableStateOf(
        FirebaseConfig(
            dbUrl = prefs.getString(KEY_DB, "") ?: "",
            apiKey = prefs.getString(KEY_API_KEY, "") ?: "",
            token = prefs.getString(KEY_TOKEN, "") ?: ""
        )
    )
        private set

    var status by mutableStateOf(
        if (config.token.isNotBlank() && config.ready) "متصل بقاعدة البيانات" else "غير متصل"
    )
        private set

    var busy by mutableStateOf(false)
        private set

    var lastSync by mutableStateOf(prefs.getString(KEY_LAST, "") ?: "")
        private set

    var error by mutableStateOf<String?>(null)
        private set

    init {
        // بيانات تجريبية عند أول تشغيل فقط، لتوضيح طريقة العمل.
        if (!repository.exists()) {
            items = sampleData()
            repository.save(items)
        }
        startRealtimeLoop()
    }

    /* ----------------------------- Local data ----------------------------- */

    fun upsert(subscriber: Subscriber) {
        val current = items
        val index = current.indexOfFirst { it.id == subscriber.id }
        items = if (index >= 0) {
            current.toMutableList().also { it[index] = subscriber }
        } else {
            listOf(subscriber) + current
        }
        repository.save(items)
        pushSilently()
    }

    fun setMonthPaid(id: String, monthKey: String, paid: Boolean) {
        items = items.map { if (it.id == id) it.paidFor(monthKey, paid) else it }
        repository.save(items)
        pushSilently()
    }

    fun delete(id: String) {
        items = items.filterNot { it.id == id }
        repository.save(items)
        pushSilently()
    }

    /* ------------------------------ Firebase ------------------------------ */

    fun saveConfig(dbUrl: String, apiKey: String) {
        val cleaned = config.copy(
            dbUrl = dbUrl.trim(),
            apiKey = apiKey.trim(),
            token = if (dbUrl.trim() == config.dbUrl.trim() && apiKey.trim() == config.apiKey.trim()) config.token else ""
        )
        config = cleaned
        prefs.edit()
            .putString(KEY_DB, cleaned.dbUrl)
            .putString(KEY_API_KEY, cleaned.apiKey)
            .putString(KEY_TOKEN, cleaned.token)
            .apply()
        if (cleaned.token.isBlank()) status = "غير متصل"
    }

    fun connect() {
        if (!config.ready) {
            error = "أدخل رابط قاعدة البيانات ومفتاح API أولاً."
            return
        }
        if (busy) return
        busy = true
        error = null
        status = "جارٍ الاتصال..."
        viewModelScope.launch {
            try {
                val token = FirebaseSync.signIn(config.apiKey)
                config = config.copy(token = token)
                prefs.edit().putString(KEY_TOKEN, token).apply()
                status = "متصل بقاعدة البيانات"
                syncNow()
            } catch (e: Exception) {
                status = "فشل الاتصال"
                error = e.message ?: "تعذر الاتصال"
            } finally {
                busy = false
            }
        }
    }

    fun disconnect() {
        config = config.copy(token = "")
        prefs.edit().putString(KEY_TOKEN, "").apply()
        status = "غير متصل"
        error = null
    }

    fun syncNow() {
        if (!config.ready) {
            error = "أدخل رابط قاعدة البيانات ومفتاح API أولاً."
            return
        }
        if (busy) return
        busy = true
        error = null
        status = "جارٍ المزامنة..."
        viewModelScope.launch {
            try {
                if (config.token.isBlank()) {
                    val token = FirebaseSync.signIn(config.apiKey)
                    config = config.copy(token = token)
                    prefs.edit().putString(KEY_TOKEN, token).apply()
                }
                val raw = FirebaseSync.pull(config)
                if (raw.isBlank() || raw == "null") {
                    if (items.isNotEmpty()) pushInternal()
                    status = "متصل — البيانات محلية فقط"
                } else {
                    val remote = parse(raw)
                    if (remote.isNotEmpty()) {
                        items = remote.sortedByDescending { it.createdAt }
                        repository.save(items)
                    }
                    if (items.isNotEmpty()) pushInternal()
                    status = "متصل — آخر مزامنة " + nowLabel()
                }
                lastSync = nowLabel()
                prefs.edit().putString(KEY_LAST, lastSync).apply()
            } catch (e: Exception) {
                status = "تعذرت المزامنة"
                error = e.message ?: "خطأ غير معروف"
            } finally {
                busy = false
            }
        }
    }

    fun pushOnly() {
        if (!config.ready) {
            error = "أدخل رابط قاعدة البيانات ومفتاح API أولاً."
            return
        }
        if (busy) return
        busy = true
        error = null
        status = "جارٍ رفع البيانات..."
        viewModelScope.launch {
            try {
                if (config.token.isBlank()) {
                    val token = FirebaseSync.signIn(config.apiKey)
                    config = config.copy(token = token)
                    prefs.edit().putString(KEY_TOKEN, token).apply()
                }
                pushInternal()
                status = "تم رفع " + items.size + " مشترك — " + nowLabel()
                lastSync = nowLabel()
                prefs.edit().putString(KEY_LAST, lastSync).apply()
            } catch (e: Exception) {
                status = "فشل الرفع"
                error = e.message ?: "خطأ غير معروف"
            } finally {
                busy = false
            }
        }
    }

    fun clearError() {
        error = null
    }

    private suspend fun pushInternal() {
        val json = JSONObject()
        items.forEach { json.put(it.id, it.toJson()) }
        if (items.isEmpty()) {
            // افراغ العقدة عند حذف كل المشتركين.
            FirebaseSync.push(config, "{}")
        } else {
            FirebaseSync.push(config, json.toString())
        }
    }

    /** رفع صامت بعد كل تعديل محلي، دون تعطيل الواجهة. */
    private fun pushSilently() {
        val current = config
        if (!current.ready || current.token.isBlank()) return
        viewModelScope.launch {
            runCatching { pushInternal() }
                .onSuccess {
                    lastSync = nowLabel()
                    status = "متصل — آخر مزامنة " + lastSync
                    prefs.edit().putString(KEY_LAST, lastSync).apply()
                }
        }
    }

    /** مزامنة دورية لاسلكية كل 15 ثانية عندما يكون الربط مفعّلاً. */
    private fun startRealtimeLoop() {
        viewModelScope.launch {
            while (isActive) {
                delay(15_000)
                val current = config
                if (!current.ready || current.token.isBlank() || busy) continue
                runCatching {
                    val raw = FirebaseSync.pull(current)
                    if (raw.isBlank() || raw == "null") return@runCatching
                    val remote = parse(raw)
                    if (remote.isNotEmpty()) {
                        val differs = remote.size != items.size ||
                            remote.any { r -> items.none { it.id == r.id && it.toJson().toString() == r.toJson().toString() } }
                        if (differs) {
                            items = remote.sortedByDescending { it.createdAt }
                            withContext(Dispatchers.IO) { repository.save(items) }
                            status = "متصل — وردت تحديثات " + nowLabel()
                        }
                    }
                }
            }
        }
    }

    private fun parse(raw: String): List<Subscriber> = runCatching {
        val root = JSONObject(raw)
        root.keys().asSequence().mapNotNull { key ->
            val value = root.optJSONObject(key) ?: return@mapNotNull null
            if (!value.has("id")) value.put("id", key)
            runCatching { Subscriber.fromJson(value) }.getOrNull()
        }.toList()
    }.getOrElse { emptyList() }

    private fun nowLabel(): String {
        val cal = java.util.Calendar.getInstance()
        val h = cal.get(java.util.Calendar.HOUR_OF_DAY)
        val m = cal.get(java.util.Calendar.MINUTE)
        return String.format(java.util.Locale.US, "%02d:%02d", h, m)
    }

    /* ------------------------------ Sample data --------------------------- */

    private fun sampleData(): List<Subscriber> {
        val now = System.currentTimeMillis()
        val current = Dates.currentMonthKey()
        return listOf(
            Subscriber(
                name = "أحمد محمد",
                account = "1024",
                speedMbps = 20,
                method = PayMethod.SHAM_CASH,
                currency = Currency.SYP,
                sender = "أحمد محمد",
                amount = 150000.0,
                startDate = Dates.format(java.util.Date(now - 95L * 86_400_000L)),
                paidMonths = listOf(current),
                createdAt = now - 95L * 86_400_000L
            ),
            Subscriber(
                name = "سميرة خليل",
                account = "1025",
                speedMbps = 50,
                method = PayMethod.CASH,
                currency = Currency.USD,
                sender = "سميرة خليل",
                amount = 25.0,
                startDate = Dates.format(java.util.Date(now - 45L * 86_400_000L)),
                paidMonths = listOf(current),
                createdAt = now - 45L * 86_400_000L
            ),
            Subscriber(
                name = "كرم الحلبي",
                account = "1026",
                speedMbps = 10,
                method = PayMethod.CASH,
                currency = Currency.SYP,
                sender = "",
                amount = 75000.0,
                startDate = Dates.format(java.util.Date(now - 12L * 86_400_000L)),
                paidMonths = emptyList(),
                createdAt = now - 12L * 86_400_000L
            )
        )
    }

    companion object {
        private const val PREFS = "subscribers_cloud_v1"
        private const val KEY_DB = "dbUrl"
        private const val KEY_API_KEY = "apiKey"
        private const val KEY_TOKEN = "token"
        private const val KEY_LAST = "lastSync"
    }
}
