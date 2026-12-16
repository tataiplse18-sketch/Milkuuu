package com.example.data.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.domain.model.BillingModel
import com.example.domain.model.InvoiceData
import com.example.domain.model.LedgerEngine
import java.io.File
import java.io.FileOutputStream

object InvoicePdfGenerator {
    // A4 at 72 DPI: 595 x 842 points
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f

    fun buildPdfDocument(invoice: InvoiceData): PdfDocument {
        val doc = PdfDocument()
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
        var canvas = page.canvas

        val emeraldPaint = Paint().apply { color = Color.rgb(6, 78, 59) }
        val lightEmeraldPaint = Paint().apply { color = Color.rgb(236, 253, 245) }
        val creamPaint = Paint().apply { color = Color.rgb(253, 248, 238) }
        val dividerPaint = Paint().apply {
            color = Color.rgb(209, 213, 219)
            strokeWidth = 1f
        }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val headerSubPaint = Paint().apply {
            color = Color.rgb(209, 250, 229)
            textSize = 10f
            isAntiAlias = true
        }
        val boldPaint = Paint().apply {
            color = Color.rgb(17, 24, 39)
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(55, 65, 81)
            textSize = 10f
            isAntiAlias = true
        }
        val rightPaint = Paint(bodyPaint).apply { textAlign = Paint.Align.RIGHT }
        val rightBoldPaint = Paint(boldPaint).apply { textAlign = Paint.Align.RIGHT }

        // Header banner
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 102f, emeraldPaint)
        canvas.drawText(invoice.profile.dairyName.ifBlank { "DairyLedger" }, MARGIN, 38f, titlePaint)
        val contactLine = listOfNotNull(
            invoice.profile.ownerName.takeIf { it.isNotBlank() }?.let { "Owner: $it" },
            invoice.profile.phone.takeIf { it.isNotBlank() }?.let { "Ph: $it" },
        ).joinToString("  •  ")
        if (contactLine.isNotBlank()) {
            canvas.drawText(contactLine, MARGIN, 56f, headerSubPaint)
        }
        if (invoice.profile.address.isNotBlank()) {
            canvas.drawText(invoice.profile.address, MARGIN, 72f, headerSubPaint)
        }
        val billLabelPaint = Paint(titlePaint).apply {
            textSize = 14f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("MONTHLY BILL", PAGE_WIDTH - MARGIN, 38f, billLabelPaint)
        val monthRightPaint = Paint(headerSubPaint).apply {
            textSize = 12f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(LedgerEngine.formatMonthLabel(invoice.yearMonth), PAGE_WIDTH - MARGIN, 58f, monthRightPaint)

        // Customer & Summary Box
        var y = 124f
        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 66f, creamPaint)
        canvas.drawText("Customer: ${invoice.customer.name}", MARGIN + 12f, y + 20f, boldPaint)
        canvas.drawText(
            "Phone: ${invoice.customer.phone.ifBlank { "-" }}  |  Model: ${invoice.customer.billingEnum.label}",
            MARGIN + 12f,
            y + 38f,
            bodyPaint,
        )
        canvas.drawText(
            "Milk: ${invoice.customer.milkTypeEnum.label}  |  Daily Qty: ${LedgerEngine.formatLiters(invoice.customer.dailyQuantity)}",
            MARGIN + 12f,
            y + 54f,
            bodyPaint,
        )
        val openingLabel = if (invoice.customer.billingEnum == BillingModel.POSTPAID) {
            "Purana Udhar: ${LedgerEngine.formatInr(invoice.openingDuesOrCredit)}"
        } else {
            "Opening Wallet: ${LedgerEngine.formatInr(invoice.openingDuesOrCredit)}"
        }
        canvas.drawText(openingLabel, PAGE_WIDTH - MARGIN - 12f, y + 20f, rightBoldPaint)
        canvas.drawText("Kul Doodh: ${LedgerEngine.formatLiters(invoice.totalLitersInMonth)}", PAGE_WIDTH - MARGIN - 12f, y + 38f, rightPaint)
        canvas.drawText("Jama: ${LedgerEngine.formatInr(invoice.totalPaidInMonth)}", PAGE_WIDTH - MARGIN - 12f, y + 54f, rightPaint)

        y += 88f

        fun drawTableHeader(topY: Float): Float {
            canvas.drawRect(MARGIN, topY, PAGE_WIDTH - MARGIN, topY + 24f, lightEmeraldPaint)
            canvas.drawText("Date", MARGIN + 8f, topY + 16f, boldPaint)
            canvas.drawText("Particulars", MARGIN + 92f, topY + 16f, boldPaint)
            canvas.drawText("Qty", PAGE_WIDTH - 195f, topY + 16f, rightBoldPaint)
            canvas.drawText("Rate", PAGE_WIDTH - 120f, topY + 16f, rightBoldPaint)
            canvas.drawText("Amount", PAGE_WIDTH - MARGIN - 8f, topY + 16f, rightBoldPaint)
            return topY + 32f
        }

        y = drawTableHeader(y)

        for (row in invoice.rows) {
            if (y > PAGE_HEIGHT - 140f) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
                canvas = page.canvas
                y = drawTableHeader(40f)
            }
            canvas.drawText(LedgerEngine.formatShortDate(row.date), MARGIN + 8f, y, bodyPaint)
            canvas.drawText(row.description.take(30), MARGIN + 92f, y, bodyPaint)
            canvas.drawText(LedgerEngine.formatLiters(row.quantity), PAGE_WIDTH - 195f, y, rightPaint)
            canvas.drawText(LedgerEngine.formatInr(row.rate), PAGE_WIDTH - 120f, y, rightPaint)
            canvas.drawText(LedgerEngine.formatInr(row.amount), PAGE_WIDTH - MARGIN - 8f, y, rightPaint)
            canvas.drawLine(MARGIN, y + 6f, PAGE_WIDTH - MARGIN, y + 6f, dividerPaint)
            y += 20f
        }

        if (invoice.rows.isEmpty()) {
            canvas.drawText("Is mahine koi delivery darj nahi hai.", MARGIN + 8f, y, bodyPaint)
            y += 24f
        }

        if (y > PAGE_HEIGHT - 170f) {
            doc.finishPage(page)
            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
            canvas = page.canvas
            y = 48f
        }

        y += 12f
        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 92f, lightEmeraldPaint)
        canvas.drawText("Mahine ka Doodh Kharch (${LedgerEngine.formatLiters(invoice.totalLitersInMonth)})", MARGIN + 12f, y + 22f, bodyPaint)
        canvas.drawText(LedgerEngine.formatInr(invoice.totalMilkCostInMonth), PAGE_WIDTH - MARGIN - 12f, y + 22f, rightPaint)

        canvas.drawText("Kul Jama Payments (${invoice.paymentsInMonth.size})", MARGIN + 12f, y + 42f, bodyPaint)
        canvas.drawText(LedgerEngine.formatInr(invoice.totalPaidInMonth), PAGE_WIDTH - MARGIN - 12f, y + 42f, rightPaint)

        canvas.drawLine(MARGIN + 12f, y + 54f, PAGE_WIDTH - MARGIN - 12f, y + 54f, dividerPaint)

        val finalLabel = if (invoice.customer.billingEnum == BillingModel.POSTPAID) {
            if (invoice.closingOutstanding > 0) "Bacha Kul Udhar" else "Advance Credit"
        } else {
            "Bacha Wallet Balance"
        }
        val finalValue = if (invoice.customer.billingEnum == BillingModel.POSTPAID) {
            if (invoice.closingOutstanding > 0) invoice.closingOutstanding else invoice.closingWallet
        } else {
            invoice.closingWallet
        }
        val finalPaint = Paint(boldPaint).apply { textSize = 13f }
        val finalRightPaint = Paint(rightBoldPaint).apply { textSize = 13f }
        canvas.drawText(finalLabel, MARGIN + 12f, y + 76f, finalPaint)
        canvas.drawText(LedgerEngine.formatInr(finalValue), PAGE_WIDTH - MARGIN - 12f, y + 76f, finalRightPaint)

        y += 122f
        canvas.drawLine(PAGE_WIDTH - MARGIN - 160f, y, PAGE_WIDTH - MARGIN, y, dividerPaint)
        canvas.drawText("Authorized Signature", PAGE_WIDTH - MARGIN, y + 14f, rightPaint)
        canvas.drawText("Generated by DairyLedger", MARGIN, y + 14f, bodyPaint)

        doc.finishPage(page)
        return doc
    }

    fun printInvoice(context: Context, invoice: InvoiceData) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val jobName = "DairyLedger_${invoice.customer.name}_${invoice.yearMonth}"
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?,
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback,
            ) {
                val pdf = buildPdfDocument(invoice)
                try {
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        pdf.writeTo(out)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.localizedMessage)
                } finally {
                    pdf.close()
                }
            }
        }
        printManager.print(
            jobName,
            adapter,
            PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build(),
        )
    }

    fun shareInvoicePdf(context: Context, invoice: InvoiceData): Result<Unit> = runCatching {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = invoice.customer.name.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val file = File(dir, "Bill_${safeName}_${invoice.yearMonth}.pdf")
        val pdf = buildPdfDocument(invoice)
        try {
            FileOutputStream(file).use { out -> pdf.writeTo(out) }
        } finally {
            pdf.close()
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${invoice.profile.dairyName} Bill - ${invoice.customer.name}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share PDF Bill"))
    }
}
