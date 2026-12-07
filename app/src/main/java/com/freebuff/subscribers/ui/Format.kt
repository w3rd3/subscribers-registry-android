package com.freebuff.subscribers.ui

import com.freebuff.subscribers.data.Currency
import com.freebuff.subscribers.data.Dates
import com.freebuff.subscribers.data.Subscriber
import java.text.NumberFormat
import java.util.Locale

internal fun fmt(value: Double?): String {
    if (value == null) return "—"
    val nf = NumberFormat.getNumberInstance(Locale.US)
    nf.maximumFractionDigits = 2
    nf.minimumFractionDigits = 0
    return nf.format(value)
}

internal fun money(value: Double, currency: Currency): String =
    fmt(value) + " " + currency.symbol

internal fun totals(list: List<Subscriber>): Map<Currency, Double> {
    val map = LinkedHashMap<Currency, Double>()
    list.forEach { s ->
        val amount = s.amount ?: 0.0
        if (amount > 0.0) map[s.currency] = (map[s.currency] ?: 0.0) + amount
    }
    return map
}

internal fun totalsText(map: Map<Currency, Double>): String {
    if (map.isEmpty()) return "0"
    return map.entries.joinToString("  +  ") { entry -> fmt(entry.value) + " " + entry.key.symbol }
}

/** المدفوع فعلياً في شهر معين. */
internal fun paidThisMonth(list: List<Subscriber>, monthKey: String): List<Subscriber> =
    list.filter { it.isPaid(monthKey) }

/** إجمالي المتبقي على المشتركين حتى شهر معين. */
internal fun outstanding(list: List<Subscriber>, monthKey: String): Map<Currency, Double> {
    val map = LinkedHashMap<Currency, Double>()
    list.forEach { s ->
        val due = s.remainingAmount(monthKey)
        if (due > 0.0) map[s.currency] = (map[s.currency] ?: 0.0) + due
    }
    return map
}

internal fun remainingText(subscriber: Subscriber, monthKey: String): String {
    val months = subscriber.remainingMonths(monthKey)
    if (months.isEmpty()) return "مسدَّد بالكامل حتى " + Dates.monthLabel(monthKey)
    val amount = (subscriber.amount ?: 0.0) * months.size
    val label = if (months.size == 1) "شهر واحد" else "${months.size} أشهر"
    return "المتبقي: ${money(amount, subscriber.currency)} — $label"
}
