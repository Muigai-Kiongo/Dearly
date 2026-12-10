package app.mkontech.dearly.core.billing.pdf

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
import app.mkontech.dearly.core.billing.InvoiceBranding
import app.mkontech.dearly.core.billing.InvoiceBrandingRepository
import app.mkontech.dearly.core.domain.model.BillingMode
import app.mkontech.dearly.core.domain.model.Client
import app.mkontech.dearly.core.domain.model.Invoice
import app.mkontech.dearly.core.domain.model.InvoiceStatus
import app.mkontech.dearly.core.domain.model.Task
import app.mkontech.dearly.core.ui.formatMoney
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

/**
 * Draws an A4 invoice using the business details, logo and accent colour set
 * in Settings › Invoice design. Long invoices continue on extra pages.
 */
class PdfInvoiceEngine(
    private val context: Context,
    private val brandingRepository: InvoiceBrandingRepository
) {
    private companion object {
        const val W = 595f
        const val H = 842f
        const val M = 40f // page margin
        const val BOTTOM = H - 70f
        val INK = Color.parseColor("#1A1A1A")
        val MUTED = Color.parseColor("#6B7280")
        val LINE = Color.parseColor("#E5E7EB")
        val ZEBRA = Color.parseColor("#F7F8FA")
    }

    suspend fun generateInvoicePdf(
        invoice: Invoice,
        client: Client,
        tasks: List<Task>,
        branding: InvoiceBranding? = null
    ): File? {
        val b = branding ?: brandingRepository.current()
        val items = linesFor(invoice, tasks)
        val accent = b.accentColor.toInt()
        val doc = PdfDocument()
        val df = SimpleDateFormat("d MMM yyyy", Locale.getDefault())

        var pageNo = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(W.toInt(), H.toInt(), pageNo).create())
        var c = page.canvas

        fun text(size: Float, color: Int = INK, bold: Boolean = false, align: Paint.Align = Paint.Align.LEFT) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
            textAlign = align
        }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)

        // ---------------- Header band
        fill.color = accent
        c.drawRect(0f, 0f, W, 8f, fill)

        var y = 50f
        var textLeft = M
        b.logoPath?.let { path ->
            BitmapFactory.decodeFile(path)?.let { logo ->
                val h = 56f
                val w = (logo.width * h / logo.height).coerceAtMost(140f)
                val dst = RectF(M, y - 14f, M + w, y - 14f + (logo.height * w / logo.width).coerceAtMost(h))
                c.drawBitmap(logo, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
                textLeft = M + w + 14f
            }
        }
        c.drawText(b.displayName, textLeft, y, text(20f, INK, bold = true))
        var hy = y + 16f
        listOf(b.tagline, b.address, listOf(b.phone, b.email).filter { it.isNotBlank() }.joinToString("  ·  "),
            b.taxId.takeIf { it.isNotBlank() }?.let { "PIN: $it" }.orEmpty())
            .filter { it.isNotBlank() }
            .forEach { line ->
                wrap(line, text(9.5f, MUTED), 250f).forEach { l -> c.drawText(l, textLeft, hy, text(9.5f, MUTED)); hy += 13f }
            }

        // Right side: title + number + dates
        c.drawText("INVOICE", W - M, y, text(26f, accent, bold = true, align = Paint.Align.RIGHT))
        c.drawText(b.number(invoice.id), W - M, y + 18f, text(11f, INK, bold = true, align = Paint.Align.RIGHT))
        c.drawText("Issued ${df.format(Date(invoice.issuedDate))}", W - M, y + 33f, text(9.5f, MUTED, align = Paint.Align.RIGHT))
        invoice.dueDate?.let { c.drawText("Due ${df.format(Date(it))}", W - M, y + 46f, text(9.5f, MUTED, align = Paint.Align.RIGHT)) }
        if (invoice.status == InvoiceStatus.PAID) {
            val p = text(10f, Color.parseColor("#16A34A"), bold = true, align = Paint.Align.RIGHT)
            c.drawText("PAID", W - M, y + 62f, p)
        }

        y = maxOf(hy, y + 70f) + 14f

        // ---------------- Bill to box
        fill.color = ZEBRA
        val boxH = 64f
        c.drawRoundRect(RectF(M, y, W - M, y + boxH), 8f, 8f, fill)
        fill.color = accent
        c.drawRoundRect(RectF(M, y, M + 4f, y + boxH), 2f, 2f, fill)
        c.drawText("BILL TO", M + 16f, y + 18f, text(8.5f, MUTED, bold = true))
        c.drawText(client.name, M + 16f, y + 35f, text(13f, INK, bold = true))
        c.drawText(listOfNotNull(client.contactPhone, client.email).joinToString("  ·  "), M + 16f, y + 51f, text(9.5f, MUTED))
        c.drawText("AMOUNT DUE", W - M - 16f, y + 18f, text(8.5f, MUTED, bold = true, align = Paint.Align.RIGHT))
        c.drawText(formatMoney(invoice.amount), W - M - 16f, y + 40f, text(16f, accent, bold = true, align = Paint.Align.RIGHT))
        y += boxH + 26f

        // ---------------- Items table
        val colNo = M + 10f
        val colDesc = M + 40f
        val colAmt = W - M - 10f
        val colQty = colAmt - 100f
        fun tableHeader() {
            fill.color = accent
            c.drawRoundRect(RectF(M, y, W - M, y + 24f), 6f, 6f, fill)
            val h = text(9f, Color.WHITE, bold = true)
            c.drawText("#", colNo, y + 16f, h)
            c.drawText("DESCRIPTION", colDesc, y + 16f, h)
            c.drawText("QTY × PRICE", colQty, y + 16f, text(9f, Color.WHITE, bold = true, align = Paint.Align.RIGHT))
            c.drawText("AMOUNT", colAmt, y + 16f, text(9f, Color.WHITE, bold = true, align = Paint.Align.RIGHT))
            y += 24f
        }
        fun newPage() {
            c.drawText("Continued on next page", W / 2, H - 40f, text(8.5f, MUTED, align = Paint.Align.CENTER))
            doc.finishPage(page)
            pageNo++
            page = doc.startPage(PdfDocument.PageInfo.Builder(W.toInt(), H.toInt(), pageNo).create())
            c = page.canvas
            fill.color = accent
            c.drawRect(0f, 0f, W, 8f, fill)
            c.drawText("${b.displayName} · ${b.number(invoice.id)} (continued)", M, 40f, text(10f, MUTED, bold = true))
            y = 60f
            tableHeader()
        }

        tableHeader()
        val descPaint = text(10.5f, INK)
        val subPaint = text(9f, MUTED)
        val descWidth = colQty - colDesc - 110f
        items.forEachIndexed { i, item ->
            val titleLines = wrap(item.description, descPaint, descWidth)
            val subLines = if (b.showTaskDescriptions && !item.details.isNullOrBlank())
                wrap(item.details, subPaint, descWidth).take(3) else emptyList()
            val rowH = 12f + titleLines.size * 14f + subLines.size * 12f + 6f
            if (y + rowH > BOTTOM - 120f) newPage()
            if (i % 2 == 1) { fill.color = ZEBRA; c.drawRect(M, y, W - M, y + rowH, fill) }
            var ty = y + 18f
            c.drawText("${i + 1}", colNo, ty, text(10f, MUTED))
            titleLines.forEach { c.drawText(it, colDesc, ty, descPaint); ty += 14f }
            subLines.forEach { c.drawText(it, colDesc, ty - 2f, subPaint); ty += 12f }
            c.drawText("${qty(item.quantity)} × ${formatMoney(item.unitPrice)}", colQty, y + 18f, text(9.5f, MUTED, align = Paint.Align.RIGHT))
            c.drawText(formatMoney(item.total), colAmt, y + 18f, text(10.5f, INK, bold = true, align = Paint.Align.RIGHT))
            y += rowH
            fill.color = LINE
            c.drawRect(M, y, W - M, y + 0.7f, fill)
        }
        if (items.isEmpty()) {
            c.drawText("No items", colDesc, y + 20f, subPaint); y += 30f
        }

        // ---------------- Invoice note
        invoice.notes?.takeIf { it.isNotBlank() }?.let { note ->
            val noteLines = note.lines().flatMap { wrap(it, text(10f), W - 2 * M - 20f) }
            if (y + 24f + noteLines.size * 14f > BOTTOM - 120f) newPage()
            y += 18f
            noteLines.forEach { c.drawText(it, M + 10f, y, text(10f, INK)); y += 14f }
        }

        // ---------------- Totals
        if (y + 140f > BOTTOM) newPage()
        y += 16f
        val tx = W - M - 220f
        c.drawText("Subtotal", tx, y + 12f, text(10f, MUTED))
        c.drawText(formatMoney(items.sumOf { it.total }), W - M - 10f, y + 12f, text(10f, INK, align = Paint.Align.RIGHT))
        y += 22f
        fill.color = accent
        c.drawRoundRect(RectF(tx - 10f, y, W - M, y + 34f), 8f, 8f, fill)
        c.drawText("TOTAL DUE", tx, y + 22f, text(11f, Color.WHITE, bold = true))
        c.drawText(formatMoney(invoice.amount), W - M - 10f, y + 22f, text(13f, Color.WHITE, bold = true, align = Paint.Align.RIGHT))
        y += 54f

        // ---------------- Payment details
        if (b.paymentDetails.isNotBlank()) {
            val lines = b.paymentDetails.lines().flatMap { wrap(it, text(10f), W - 2 * M - 32f) }
            val h = 30f + lines.size * 14f
            if (y + h > BOTTOM) newPage()
            fill.color = ZEBRA
            c.drawRoundRect(RectF(M, y, W - M, y + h), 8f, 8f, fill)
            c.drawText("HOW TO PAY", M + 16f, y + 18f, text(8.5f, accent, bold = true))
            var py = y + 34f
            lines.forEach { c.drawText(it, M + 16f, py, text(10f, INK)); py += 14f }
            y += h + 16f
        }

        // ---------------- Footer
        fill.color = LINE
        c.drawRect(M, H - 56f, W - M, H - 55.3f, fill)
        if (b.footerNote.isNotBlank()) c.drawText(b.footerNote, W / 2, H - 38f, text(10f, INK, bold = true, align = Paint.Align.CENTER))
        c.drawText("Page $pageNo", W - M, H - 22f, text(8f, MUTED, align = Paint.Align.RIGHT))

        doc.finishPage(page)

        val file = File(context.cacheDir, "${b.number(invoice.id)}.pdf")
        return try {
            FileOutputStream(file).use { doc.writeTo(it) }
            file
        } catch (e: Exception) {
            null
        } finally {
            doc.close()
        }
    }

    /** The invoice's saved lines, or (for older invoices) one line per billed task. */
    fun linesFor(invoice: Invoice, tasks: List<Task>): List<app.mkontech.dearly.core.domain.model.InvoiceLine> =
        invoice.items.ifEmpty {
            tasks.map { app.mkontech.dearly.core.domain.model.InvoiceLine(it.title, it.description, 1.0, amountOf(it), it.id) }
        }

    private fun qty(q: Double) = if (q % 1.0 == 0.0) q.toLong().toString() else q.toString()

    private fun amountOf(task: Task) = when (task.billingMode) {
        BillingMode.FIXED_PRICE -> task.fixedPriceAmount ?: task.amount ?: 0.0
        BillingMode.NON_BILLABLE -> 0.0
    }

    /** Word-wraps text to a width. */
    private fun wrap(text: String, paint: Paint, maxWidth: Float): List<String> {
        val out = mutableListOf<String>()
        var line = ""
        text.split(" ").forEach { word ->
            val candidate = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(candidate) <= maxWidth) line = candidate
            else {
                if (line.isNotEmpty()) out += line
                line = word
            }
        }
        if (line.isNotEmpty()) out += line
        return out.ifEmpty { listOf("") }
    }
}
