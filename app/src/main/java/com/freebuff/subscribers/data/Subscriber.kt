package com.freebuff.subscribers.data

import org.json.JSONObject
import java.util.UUID

/**
 * طريقة الدفع: نقد أو شام كاش. والعملة مستقلة: ليرة سورية أو دولار أمريكي.
 */
enum class PayMethod(val code: String, val label: String) {
    CASH("cash", "نقد"),
    SHAM_CASH("sham", "شام كاش");

    companion object {
        fun fromCode(code: String?): PayMethod =
            entries.firstOrNull { it.code == code } ?: CASH
    }
}

enum class Currency(val code: String, val label: String, val symbol: String) {
    SYP("syp", "ليرة سورية", "ل.س"),
    USD("usd", "دولار أمريكي", "$");

    companion object {
        fun fromCode(code: String?): Currency =
            entries.firstOrNull { it.code == code } ?: SYP
    }
}

data class Subscriber(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val account: String,
    val speedMbps: Int? = null,
    val method: PayMethod = PayMethod.CASH,
    val currency: Currency = Currency.SYP,
    val sender: String = "",
    val amount: Double? = null,
    val paid: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("account", account)
        put("speed", speedMbps ?: JSONObject.NULL)
        put("method", method.code)
        put("currency", currency.code)
        put("sender", sender)
        put("amount", amount ?: JSONObject.NULL)
        put("paid", paid)
        put("createdAt", createdAt)
    }

    companion object {
        fun fromJson(json: JSONObject): Subscriber {
            // توافق مع السجلات القديمة التي كانت تحمل حقلاً واحداً payType.
            val legacy = json.optString("payType")
            val hasNew = json.has("method") || json.has("currency")
            val method = if (hasNew) {
                PayMethod.fromCode(json.optString("method"))
            } else {
                when (legacy) {
                    "sham_cash" -> PayMethod.SHAM_CASH
                    else -> PayMethod.CASH
                }
            }
            val currency = if (hasNew) {
                Currency.fromCode(json.optString("currency"))
            } else {
                when (legacy) {
                    "usd" -> Currency.USD
                    else -> Currency.SYP
                }
            }
            return Subscriber(
                id = json.optString("id").ifBlank { UUID.randomUUID().toString() },
                name = json.optString("name"),
                account = json.optString("account"),
                speedMbps = if (json.isNull("speed")) null else json.optInt("speed"),
                method = method,
                currency = currency,
                sender = json.optString("sender"),
                amount = if (json.isNull("amount")) null else json.optDouble("amount"),
                paid = json.optBoolean("paid"),
                createdAt = json.optLong("createdAt", System.currentTimeMillis())
            )
        }
    }
}
