package com.freebuff.subscribers.data

import org.json.JSONObject
import java.util.UUID

/**
 * أنواع الدفع المدعومة: شام كاش، ليرة سورية جديدة كاش، دولار أمريكي.
 */
enum class PayType(val code: String, val label: String, val currency: String) {
    SHAM_CASH("sham_cash", "شام كاش", "ل.س"),
    SYP_NEW("syp_new", "ليرة سورية جديدة كاش", "ل.س"),
    USD("usd", "دولار أمريكي", "$");

    companion object {
        fun fromCode(code: String?): PayType =
            entries.firstOrNull { it.code == code } ?: SHAM_CASH
    }
}

data class Subscriber(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val account: String,
    val speedMbps: Int? = null,
    val payType: PayType = PayType.SHAM_CASH,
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
        put("payType", payType.code)
        put("sender", sender)
        put("amount", amount ?: JSONObject.NULL)
        put("paid", paid)
        put("createdAt", createdAt)
    }

    companion object {
        fun fromJson(json: JSONObject): Subscriber = Subscriber(
            id = json.optString("id").ifBlank { UUID.randomUUID().toString() },
            name = json.optString("name"),
            account = json.optString("account"),
            speedMbps = if (json.isNull("speed")) null else json.optInt("speed"),
            payType = PayType.fromCode(json.optString("payType")),
            sender = json.optString("sender"),
            amount = if (json.isNull("amount")) null else json.optDouble("amount"),
            paid = json.optBoolean("paid"),
            createdAt = json.optLong("createdAt", System.currentTimeMillis())
        )
    }
}
