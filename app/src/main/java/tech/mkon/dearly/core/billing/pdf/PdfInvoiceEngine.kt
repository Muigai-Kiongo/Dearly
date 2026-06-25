package tech.mkon.dearly.core.billing.pdf

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.graphics.toColorInt
import tech.mkon.dearly.core.domain.model.BillingMode
import tech.mkon.dearly.core.domain.model.Client
import tech.mkon.dearly.core.domain.model.Invoice
import tech.mkon.dearly.core.domain.model.Task
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

class PdfInvoiceEngine(private val context: Context) {

    private val brandColor = "#0A0A0A".toColorInt() // Obsidian Black
    private val accentColor = "#00F0FF".toColorInt() // Electric Cyan
    
    fun generateInvoicePdf(
        invoice: Invoice,
        client: Client,
        tasks: List<Task>
    ): File? {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 Size
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas
        
        val paint = Paint()
        val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())

        // Header - Brand
        paint.color = brandColor
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 24f
        canvas.drawText("MKON DEARLY", 40f, 60f, paint)

        paint.textSize = 12f
        paint.typeface = Typeface.DEFAULT
        canvas.drawText("Digital Solutions & Consulting", 40f, 80f, paint)

        // Invoice Info
        paint.textAlign = Paint.Align.RIGHT
        paint.textSize = 18f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("INVOICE #${invoice.id}", 555f, 60f, paint)
        
        paint.textSize = 12f
        paint.typeface = Typeface.DEFAULT
        canvas.drawText("Date: ${dateFormat.format(Date(invoice.issuedDate))}", 555f, 80f, paint)
        invoice.dueDate?.let {
            canvas.drawText("Due: ${dateFormat.format(Date(it))}", 555f, 100f, paint)
        }

        // Client Info
        paint.textAlign = Paint.Align.LEFT
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("BILL TO:", 40f, 140f, paint)
        paint.typeface = Typeface.DEFAULT
        canvas.drawText(client.name, 40f, 160f, paint)
        client.email?.let { canvas.drawText(it, 40f, 180f, paint) }

        // Table Header
        paint.color = brandColor
        canvas.drawRect(40f, 220f, 555f, 245f, paint)
        paint.color = Color.WHITE
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("Description", 50f, 237f, paint)
        paint.textAlign = Paint.Align.RIGHT
        canvas.drawText("Amount", 545f, 237f, paint)

        // Table Content
        paint.color = Color.BLACK
        paint.typeface = Typeface.DEFAULT
        paint.textAlign = Paint.Align.LEFT
        var currentY = 270f
        
        tasks.forEach { task ->
            canvas.drawText(task.title, 50f, currentY, paint)
            
            val amount = when (task.billingMode) {
                BillingMode.FIXED_PRICE -> task.fixedPriceAmount ?: 0.0
                BillingMode.NON_BILLABLE -> 0.0
            }
            
            paint.textAlign = Paint.Align.RIGHT
            canvas.drawText(String.format(Locale.US, "$%.2f", amount), 545f, currentY, paint)
            paint.textAlign = Paint.Align.LEFT
            
            currentY += 25f
            
            // Draw description if exists
            if (!task.description.isNullOrBlank()) {
                paint.textSize = 10f
                paint.color = Color.GRAY
                canvas.drawText(task.description.take(60), 60f, currentY, paint)
                currentY += 20f
                paint.textSize = 12f
                paint.color = Color.BLACK
            }
            
            if (currentY > 750) {
                // Should handle pagination in a real app
            }
        }

        // Footer / Total
        paint.color = accentColor
        canvas.drawRect(350f, currentY + 20f, 555f, currentY + 60f, paint)
        
        paint.color = brandColor
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textAlign = Paint.Align.LEFT
        canvas.drawText("TOTAL DUE", 360f, currentY + 45f, paint)
        
        paint.textAlign = Paint.Align.RIGHT
        canvas.drawText(String.format(Locale.US, "$%.2f", invoice.amount), 545f, currentY + 45f, paint)

        pdfDocument.finishPage(page)

        val file = File(context.cacheDir, "Invoice_${invoice.id}.pdf")
        return try {
            pdfDocument.writeTo(FileOutputStream(file))
            pdfDocument.close()
            file
        } catch (e: Exception) {
            pdfDocument.close()
            null
        }
    }
}
