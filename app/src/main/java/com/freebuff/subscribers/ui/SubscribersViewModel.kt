package com.freebuff.subscribers.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.freebuff.subscribers.data.PayType
import com.freebuff.subscribers.data.Subscriber
import com.freebuff.subscribers.data.SubscriberRepository

class SubscribersViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = SubscriberRepository(app.applicationContext)

    var items by mutableStateOf(repository.load())
        private set

    init {
        // بيانات تجريبية عند أول تشغيل فقط، لتوضيح طريقة العمل.
        if (!repository.exists()) {
            items = sampleData()
            repository.save(items)
        }
    }

    fun upsert(subscriber: Subscriber) {
        val current = items
        val index = current.indexOfFirst { it.id == subscriber.id }
        items = if (index >= 0) {
            current.toMutableList().also { it[index] = subscriber }
        } else {
            listOf(subscriber) + current
        }
        repository.save(items)
    }

    fun togglePaid(id: String) {
        items = items.map { if (it.id == id) it.copy(paid = !it.paid) else it }
        repository.save(items)
    }

    fun delete(id: String) {
        items = items.filterNot { it.id == id }
        repository.save(items)
    }

    private fun sampleData(): List<Subscriber> {
        val now = System.currentTimeMillis()
        return listOf(
            Subscriber(
                name = "أحمد محمد",
                account = "1024",
                speedMbps = 20,
                payType = PayType.SHAM_CASH,
                sender = "أحمد محمد",
                amount = 150000.0,
                paid = true,
                createdAt = now - 3 * 86_400_000L
            ),
            Subscriber(
                name = "سميرة خليل",
                account = "1025",
                speedMbps = 50,
                payType = PayType.USD,
                sender = "سميرة خليل",
                amount = 25.0,
                paid = true,
                createdAt = now - 2 * 86_400_000L
            ),
            Subscriber(
                name = "كرم الحلبي",
                account = "1026",
                speedMbps = 10,
                payType = PayType.SYP_NEW,
                sender = "",
                amount = 75000.0,
                paid = false,
                createdAt = now - 86_400_000L
            )
        )
    }
}
