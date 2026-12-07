package com.freebuff.subscribers.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.freebuff.subscribers.data.Currency
import com.freebuff.subscribers.data.Dates
import com.freebuff.subscribers.data.Subscriber
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

/**
 * تقرير PDF عصري بمقاس A4: ترويسة ملوّنة، بطاقات ملخّص،
 * جدول المشتركين مع سطر «المتبقي من اشتراكه» لكل مشترك.
 */
object PdfExporter {

    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val M = 34f

    private val NAVY = Color.rgb(16, 32, 74)
    private val NAVY_SOFT = Color.rgb(30, 52, 104)
    private val TEAL = Color.rgb(13, 148, 136)
    private val INK = Color.rgb(17, 24, 39)
    private val MUTED = Color.rgb(108, 122, 152)
    private val LINE = Color.rgb(226, 232, 244)
    private val SOFT = Color.rgb(246, 248, 252)
    private val GREEN = Color.rgb(5, 122, 85)
    private val RED = Color.rgb(190, 30, 60)
    private val WHITE = Color.WHITE

    private const val ROW_H = 48f

    fun export(context: Context, monthKey: String, day: Int, items: List<Subscriber>): File {
        val doc = PdfDocument()
        var pageNo = 0
        var page: PdfDocument.Page? = null
        var canvas: Canvas = Canvas()

        fun startPage() {
            pageNo++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNo).create())
            canvas = page!!.canvas
            canvas.drawColor(WHITE)
            drawHeader(canvas, monthKey, day, pageNo > 1)
        }

        fun finishPage() {
            drawFooter(canvas, pageNo)
            page?.let { doc.finishPage(it) }
            page = null
        }

        startPage()

        // ---------------- ملخص ----------------
        val paid = items.filter { it.isPaid(monthKey) }
        val unpaid = items.filterNot { it.isPaid(monthKey) }
        val paidTotals = totals(paid)
        val dueTotals = outstanding(items, monthKey)

        var y = 138f
        val gap = 9f
        val cardW = (PAGE_W - M * 2 - gap * 3) / 4f
        val cards = listOf(
            Triple("المشتركون", items.size.toString(), NAVY_SOFT),
            Triple("مدفوع", paid.size.toString(), GREEN),
            Triple("غير مدفوع", unpaid.size.toString(), RED),
            Triple("المحصّل", totalsText(paidTotals), TEAL)
        )
        cards.forEachIndexed { index, card ->
            val left = M + index * (cardW + gap)
            val rect = RectF(left, y, left + cardW, y + 58f)
            canvas.drawRoundRect(rect, 10f, 10f, fill(SOFT))
            canvas.drawRoundRect(rect, 10f, 10f, stroke(LINE))
            drawText(canvas, card.first, left + cardW - 10f, y + 20f, 8.2f, MUTED, right = true)
            drawText(canvas, card.second, left + cardW - 10f, y + 42f, 11.5f, card.third, bold = true, right = true)
        }

        y += 74f
        val dueRect = RectF(M, y, PAGE_W - M, y + 34f)
        canvas.drawRoundRect(dueRect, 9f, 9f, fill(Color.rgb(253, 245, 245)))
        drawText(canvas, "إجمالي المتبقي على المشتركين حتى " + Dates.monthLabel(monthKey),
            PAGE_W - M - 12f, y + 16f, 9f, MUTED, right = true)
        drawText(canvas, totalsText(dueTotals), PAGE_W - M - 12f, y + 29f, 11f, RED, bold = true, right = true)

        // ---------------- الجدول ----------------
        y += 52f
        y = drawTableHeader(canvas, y)

        if (items.isEmpty()) {
            drawText(canvas, "لا يوجد مشتركون مطابقون لهذا الشهر أو اليوم.", PAGE_W - M, y + 30f, 11f, MUTED, right = true)
            y += ROW_H
        }

        items.forEachIndexed { index, s ->
            if (y + ROW_H > PAGE_H - 64f) {
                finishPage()
                startPage()
                y = drawTableHeader(canvas, 138f)
            }
            val rect = RectF(M, y, PAGE_W - M, y + ROW_H)
            if (index % 2 == 1) canvas.drawRoundRect(rect, 6f, 6f, fill(SOFT))

            val right = PAGE_W - M - 10f
            drawText(canvas, s.name, right, y + 18f, 10.5f, INK, bold = true, right = true)
            val meta = buildString {
                append("حساب ").append(s.account)
                s.speedMbps?.let { append("  ·  ").append(it).append(" ميغا") }
            }
            drawText(canvas, meta, right, y + 33f, 8f, MUTED, right = true)

            drawText(canvas, s.method.label + " · " + s.currency.symbol, 420f, y + 18f, 8.8f, INK, right = true)
            drawText(canvas, s.sender.ifBlank { "—" }, 420f, y + 33f, 8f, MUTED, right = true)

            drawText(canvas, s.amount?.let { money(it, s.currency) } ?: "—",
                300f, y + 18f, 9.5f, INK, bold = true, right = true)
            drawText(canvas, remainingText(s, monthKey), 300f, y + 33f, 7.6f,
                if (s.remainingMonths(monthKey).isEmpty()) GREEN else RED, right = true)

            val paidThis = s.isPaid(monthKey)
            drawText(canvas, if (paidThis) "مدفوع" else "غير مدفوع", 176f, y + 25f, 8.8f,
                if (paidThis) GREEN else RED, bold = true, right = true)

            val dot = RectF(PAGE_W - M - 4f, y + 6f, PAGE_W - M - 1f, y + 45f)
            canvas.drawRoundRect(dot, 2f, 2f, fill(if (paidThis) GREEN else RED))

            canvas.drawLine(M, y + ROW_H, PAGE_W - M, y + ROW_H, stroke(LINE))
            y += ROW_H
        }

        // ---------------- الخاتمة ----------------
        if (y + 46f < PAGE_H - 64f) {
            y += 12f
            val box = RectF(M, y, PAGE_W - M, y + 38f)
            canvas.drawRoundRect(box, 9f, 9f, fill(Color.rgb(240, 249, 246)))
            drawText(canvas, "الخلاصة: " + items.size + " مشتركاً — " + paid.size + " مدفوع، " +
                unpaid.size + " غير مدفوع. المتبقي " + totalsText(dueTotals) + ".",
                PAGE_W - M - 12f, y + 24f, 8.6f, GREEN, right = true)
        }

        finishPage()

        val dir = File(context.getExternalFilesDir(null) ?: context.filesDir, "reports")
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, "record-" + monthKey + "-" + System.currentTimeMillis() + ".pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    private fun drawHeader(canvas: Canvas, monthKey: String, day: Int, continued: Boolean) {
        canvas.drawRect(0f, 0f, PAGE_W.toFloat(), 120f, fill(NAVY))
        canvas.drawRect(0f, 120f, PAGE_W.toFloat(), 126f, fill(TEAL))
        // شكل زخرفي
        canvas.drawCircle(PAGE_W - 52f, 34f, 92f, fill(Color.rgb(24, 44, 92)))
        canvas.drawCircle(PAGE_W - 40f, 96f, 40f, fill(Color.argb(60, 13, 148, 136)))

        drawText(canvas, "سجل المشتركين والحسابات", PAGE_W - M, 54f, 19f, WHITE, bold = true, right = true)
        val sub = if (continued) "تقرير السجل — تابع" else "تقرير السجل الشهري"
        drawText(canvas, sub, PAGE_W - M, 76f, 9.5f, Color.rgb(199, 213, 246), right = true)

        val filter = if (day > 0) " · اليوم $day" else ""
        drawText(canvas, Dates.monthLabel(monthKey) + filter, PAGE_W - M, 96f, 10.5f, WHITE, bold = true, right = true)
        drawText(canvas, "تاريخ الإصدار: " + Dates.today(), M, 96f, 8.5f, Color.rgb(199, 213, 246))
        canvas.drawRoundRect(RectF(M, 52f, M + 46f, 56f), 2f, 2f, fill(TEAL))
    }

    private fun drawTableHeader(canvas: Canvas, y: Float): Float {
        val rect = RectF(M, y, PAGE_W - M, y + 26f)
        canvas.drawRoundRect(rect, 8f, 8f, fill(NAVY_SOFT))
        drawText(canvas, "المشترك", PAGE_W - M - 10f, y + 17f, 8.6f, WHITE, bold = true, right = true)
        drawText(canvas, "طريقة الدفع", 420f, y + 17f, 8.6f, WHITE, bold = true, right = true)
        drawText(canvas, "الأجرة الشهرية", 300f, y + 17f, 8.6f, WHITE, bold = true, right = true)
        drawText(canvas, "الحالة", 176f, y + 17f, 8.6f, WHITE, bold = true, right = true)
        return y + 34f
    }

    private fun drawFooter(canvas: Canvas, pageNo: Int) {
        val y = PAGE_H - 42f
        canvas.drawLine(M, y, PAGE_W - M, y, stroke(LINE))
        drawText(canvas, "سجل المشتركين والحسابات — تقرير آلي", M, y + 16f, 7.8f, MUTED)
        val label = "صفحة $pageNo"
        drawText(canvas, label, PAGE_W - M, y + 16f, 7.8f, MUTED, right = true)
    }

    private fun paint(sizeSp: Float, color: Int, bold: Boolean, alignRight: Boolean): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = sizeSp * 1.33f
            this.color = color
            typeface = if (bold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            else Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = if (alignRight) Paint.Align.RIGHT else Paint.Align.LEFT
        }

    private fun drawText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        sizeSp: Float,
        color: Int,
        bold: Boolean = false,
        right: Boolean = false
    ) {
        canvas.drawText(text, x, y, paint(sizeSp, color, bold, right))
    }

    private fun fill(color: Int): Paint =
        Paint().apply { this.color = color; style = Paint.Style.FILL }

    private fun stroke(color: Int): Paint =
        Paint().apply { this.color = color; style = Paint.Style.STROKE; strokeWidth = 1f }
}
