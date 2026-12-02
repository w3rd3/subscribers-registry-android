package com.freebuff.subscribers.data

import android.content.Context
import org.json.JSONArray
import java.io.File

/**
 * تخزين محلي بسيط: ملف JSON داخل ذاكرة التطبيق الخاصة، بلا إنترنت وبلا خادم.
 */
class SubscriberRepository(context: Context) {

    private val file = File(context.filesDir, "subscribers.json")

    fun exists(): Boolean = file.exists()

    fun load(): List<Subscriber> = runCatching {
        if (!file.exists()) return emptyList()
        val array = JSONArray(file.readText())
        (0 until array.length()).mapNotNull { index ->
            runCatching { Subscriber.fromJson(array.getJSONObject(index)) }.getOrNull()
        }.sortedByDescending { it.createdAt }
    }.getOrElse { emptyList() }

    fun save(items: List<Subscriber>) {
        runCatching {
            val array = JSONArray()
            items.forEach { array.put(it.toJson()) }
            file.writeText(array.toString())
        }
    }
}
