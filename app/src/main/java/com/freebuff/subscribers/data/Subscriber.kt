package com.freebuff.subscribers.data

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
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

/**
 * أدوات التواريخ: تاريخ الاشتراك يوم/شهر، والدفعات شهرية من تاريخ الاشتراك.
 */
object Dates {
    const val PATTERN = "yyyy-MM-dd"
    private const val MONTH_PATTERN = "yyyy-MM"

    private val arabicMonths = arrayOf(
        "كانون الثاني", "شباط", "آذار", "نيسان", "أيار", "حزيران",
        "تموز", "آب", "أيلول", "تشرين الأول", "تشرين الثاني", "كانون الأول"
    )

    fun today(): String = format(Date())

    fun format(date: Date): String = SimpleDateFormat(PATTERN, Locale.US).format(date)

    fun parse(value: String): Date? = runCatching {
        SimpleDateFormat(PATTERN, Locale.US).parse(value)
    }.getOrNull()

    fun monthOf(date: Date): String = SimpleDateFormat(MONTH_PATTERN, Locale.US).format(date)

    fun monthKeyOf(dateText: String, fallback: Long = System.currentTimeMillis()): String =
        monthOf(parse(dateText) ?: Date(fallback))

    fun currentMonthKey(): String = monthOf(Date())

    fun monthLabel(key: String): String {
        val date = runCatching { SimpleDateFormat(MONTH_PATTERN, Locale.US).parse(key) }.getOrNull()
            ?: return key
        val cal = Calendar.getInstance().apply { time = date }
        return arabicMonths[cal.get(Calendar.MONTH)] + " " + cal.get(Calendar.YEAR)
    }

    /** كل الأشهر من شهر البداية حتى شهر النهاية (شامل الطرفين). */
    fun monthsBetween(startMonth: String, endMonth: String): List<String> {
        val start = runCatching { SimpleDateFormat(MONTH_PATTERN, Locale.US).parse(startMonth) }.getOrNull()
            ?: return emptyList()
        val end = runCatching { SimpleDateFormat(MONTH_PATTERN, Locale.US).parse(endMonth) }.getOrNull()
            ?: return emptyList()
        if (start.after(end)) return emptyList()

        val out = ArrayList<String>()
        val cal = Calendar.getInstance().apply {
            time = start
            set(Calendar.DAY_OF_MONTH, 1)
        }
        var guard = 0
        while (!cal.time.after(end) && guard < 600) {
            out.add(monthOf(cal.time))
            cal.add(Calendar.MONTH, 1)
            guard++
        }
        return out
    }

    /** آخر [count] شهراً تنتهي بالشهر الحالي. */
    fun recentMonths(count: Int): List<String> {
        val out = ArrayList<String>()
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        repeat(count) {
            out.add(monthOf(cal.time))
            cal.add(Calendar.MONTH, -1)
        }
        return out
    }

    fun dayOf(dateText: String, fallback: Long = System.currentTimeMillis()): Int {
        val date = parse(dateText) ?: Date(fallback)
        return Calendar.getInstance().apply { time = date }.get(Calendar.DAY_OF_MONTH)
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
    /** الأجرة الشهرية. */
    val amount: Double? = null,
    /** تاريخ الاشتراك بصيغة yyyy-MM-dd. */
    val startDate: String = Dates.today(),
    /** الأشهر المدفوعة بصيغة yyyy-MM. */
    val paidMonths: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
) {
    fun isPaid(monthKey: String): Boolean = paidMonths.contains(monthKey)

    /** الأشهر المستحقة من تاريخ الاشتراك حتى الشهر المطلوب. */
    fun dueMonths(monthKey: String): List<String> =
        Dates.monthsBetween(Dates.monthKeyOf(startDate, createdAt), monthKey)

    /** الأشهر غير المدفوعة حتى الشهر المطلوب. */
    fun remainingMonths(monthKey: String): List<String> =
        dueMonths(monthKey).filterNot { paidMonths.contains(it) }

    fun remainingAmount(monthKey: String): Double =
        (amount ?: 0.0) * remainingMonths(monthKey).size

    fun paidFor(monthKey: String, paid: Boolean): Subscriber = copy(
        paidMonths = if (paid) {
            (paidMonths + monthKey).distinct().sorted()
        } else {
            paidMonths.filterNot { it == monthKey }
        }
    )

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("account", account)
        put("speed", speedMbps ?: JSONObject.NULL)
        put("method", method.code)
        put("currency", currency.code)
        put("sender", sender)
        put("amount", amount ?: JSONObject.NULL)
        put("startDate", startDate)
        put("paidMonths", JSONArray(paidMonths))
        // للتوافق مع النسخة الويب والنسخ القديمة.
        put("paid", isPaid(Dates.currentMonthKey()))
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

            val createdAt = json.optLong("createdAt", System.currentTimeMillis())
            val startDate = json.optString("startDate").takeIf { Dates.parse(it) != null }
                ?: Dates.format(Date(createdAt))

            val months = ArrayList<String>()
            val array = json.optJSONArray("paidMonths")
            if (array != null) {
                for (i in 0 until array.length()) {
                    val value = array.optString(i)
                    if (value.isNotBlank()) months.add(value)
                }
            }
            // السجلات القديمة: paid=true تعني أن شهر الاشتراك مدفوع.
            if (months.isEmpty() && json.optBoolean("paid")) {
                months.add(Dates.monthKeyOf(startDate, createdAt))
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
                startDate = startDate,
                paidMonths = months.distinct().sorted(),
                createdAt = createdAt
            )
        }
    }
}
