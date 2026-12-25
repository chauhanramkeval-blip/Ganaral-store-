package com.example.utils

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.core.FormatUtils
import com.example.core.ShopSettings
import com.example.data.SaleInvoiceEntity
import com.example.data.SaleLineItemEntity
import java.io.File
import java.io.FileOutputStream

object PdfInvoiceHelper {

    fun generateInvoicePdf(
        context: Context,
        settings: ShopSettings,
        invoice: SaleInvoiceEntity,
        items: List<SaleLineItemEntity>,
        isHindi: Boolean
    ): File {
        val dir = File(context.cacheDir, "invoices").apply { mkdirs() }
        val file = File(dir, "${invoice.invoiceNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")}.pdf")

        val pageWidth = 420
        val estimatedHeight = (360 + items.size * 34).coerceAtLeast(520)
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, estimatedHeight, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0E7C52")
            textSize = 19f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4A5A52")
            textSize = 10.5f
            textAlign = Paint.Align.CENTER
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#141E19")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F2933")
            textSize = 10.5f
        }
        val rightPaint = Paint(bodyPaint).apply { textAlign = Paint.Align.RIGHT }
        val rightBoldPaint = Paint(labelPaint).apply { textAlign = Paint.Align.RIGHT }
        val linePaint = Paint().apply {
            color = Color.parseColor("#D6DDD8")
            strokeWidth = 1f
        }
        val headerBgPaint = Paint().apply {
            color = Color.parseColor("#D5F2E4")
        }

        var y = 34f
        val cx = pageWidth / 2f
        val shopTitle = if (isHindi && settings.shopNameHi.isNotBlank()) settings.shopNameHi else settings.shopName
        canvas.drawText(shopTitle, cx, y, titlePaint)
        y += 16f
        canvas.drawText(settings.shopAddress, cx, y, subPaint)
        y += 14f
        canvas.drawText("Mob: ${settings.shopPhone}", cx, y, subPaint)
        if (invoice.isGstBill && settings.gstin.isNotBlank()) {
            y += 14f
            canvas.drawText("GSTIN: ${settings.gstin}", cx, y, subPaint)
        }
        y += 18f

        canvas.drawRect(20f, y, pageWidth - 20f, y + 22f, headerBgPaint)
        val billTag = when {
            invoice.isGstBill && isHindi -> "TAX INVOICE / GST बिल"
            invoice.isGstBill -> "TAX INVOICE (GST BILL)"
            isHindi -> "CASH MEMO / साधारण बिल"
            else -> "RETAIL INVOICE (NON-GST)"
        }
        canvas.drawText(
            billTag,
            cx,
            y + 15f,
            Paint(labelPaint).apply { textAlign = Paint.Align.CENTER; color = Color.parseColor("#053824") }
        )
        y += 38f

        canvas.drawText("Bill No: ${invoice.invoiceNumber}", 24f, y, labelPaint)
        canvas.drawText(FormatUtils.formatDateTime(invoice.timestamp), pageWidth - 24f, y, rightPaint)
        y += 16f
        canvas.drawText("Customer: ${invoice.customerName}", 24f, y, bodyPaint)
        canvas.drawText("Mode: ${invoice.paymentMode}", pageWidth - 24f, y, rightBoldPaint)
        y += 12f
        canvas.drawLine(20f, y, pageWidth - 20f, y, linePaint)
        y += 16f

        // Table Header
        canvas.drawText(if (isHindi) "आइटम" else "Item", 24f, y, labelPaint)
        canvas.drawText(if (isHindi) "मात्रा" else "Qty", 230f, y, labelPaint)
        canvas.drawText(if (isHindi) "दर" else "Rate", 315f, y, rightBoldPaint)
        canvas.drawText(if (isHindi) "राशि" else "Amount", pageWidth - 24f, y, rightBoldPaint)
        y += 8f
        canvas.drawLine(20f, y, pageWidth - 20f, y, linePaint)
        y += 16f

        for (item in items) {
            val itemName = if (isHindi && item.productNameHi.isNotBlank()) item.productNameHi else item.productNameEn
            val trimmed = if (itemName.length > 28) itemName.take(27) + "…" else itemName
            canvas.drawText(trimmed, 24f, y, bodyPaint)
            canvas.drawText(FormatUtils.qtyWithUnit(item.quantity, item.unit), 230f, y, bodyPaint)
            canvas.drawText(FormatUtils.currencyShort(item.unitPrice), 315f, y, rightPaint)
            canvas.drawText(FormatUtils.currencyShort(item.lineTotal), pageWidth - 24f, y, rightPaint)
            if (invoice.isGstBill && item.gstPercent > 0) {
                y += 11f
                canvas.drawText(
                    "GST ${item.gstPercent.toInt()}%",
                    24f,
                    y,
                    Paint(bodyPaint).apply { textSize = 8.5f; color = Color.parseColor("#6B7280") }
                )
            }
            y += 18f
        }

        canvas.drawLine(20f, y, pageWidth - 20f, y, linePaint)
        y += 18f

        canvas.drawText(if (isHindi) "उप-योग (Subtotal)" else "Subtotal", 200f, y, bodyPaint)
        canvas.drawText(FormatUtils.currencyShort(invoice.subtotal), pageWidth - 24f, y, rightPaint)
        y += 16f

        if (invoice.isGstBill && invoice.gstAmount > 0.0) {
            canvas.drawText("GST (CGST+SGST)", 200f, y, bodyPaint)
            canvas.drawText(FormatUtils.currencyShort(invoice.gstAmount), pageWidth - 24f, y, rightPaint)
            y += 16f
        }

        if (invoice.discount > 0.0) {
            canvas.drawText(if (isHindi) "छूट (Discount)" else "Discount", 200f, y, bodyPaint)
            canvas.drawText("-${FormatUtils.currencyShort(invoice.discount)}", pageWidth - 24f, y, rightPaint)
            y += 16f
        }

        canvas.drawLine(190f, y, pageWidth - 20f, y, linePaint)
        y += 20f

        val totalPaint = Paint(labelPaint).apply { textSize = 14f; color = Color.parseColor("#0E7C52") }
        val totalRightPaint = Paint(totalPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText(if (isHindi) "कुल देय राशि" else "GRAND TOTAL", 200f, y, totalPaint)
        canvas.drawText(FormatUtils.currencyShort(invoice.grandTotal), pageWidth - 24f, y, totalRightPaint)
        y += 34f

        canvas.drawText(
            if (isHindi) "धन्यवाद! फिर से पधारें 🙏" else "Thank you for shopping with us!",
            cx,
            y,
            subPaint
        )
        y += 14f
        canvas.drawText("Powered by KiranaPro", cx, y, Paint(subPaint).apply { textSize = 9f })

        document.finishPage(page)
        FileOutputStream(file).use { out -> document.writeTo(out) }
        document.close()
        return file
    }

    fun sharePdfToWhatsApp(
        context: Context,
        pdfFile: File,
        invoice: SaleInvoiceEntity,
        shopName: String,
        isHindi: Boolean
    ): Result<Unit> = runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val caption = if (isHindi) {
            "नमस्ते! $shopName से आपका बिल #${invoice.invoiceNumber} (${FormatUtils.currencyShort(invoice.grandTotal)}) संलग्न है। धन्यवाद!"
        } else {
            "Hello! Here is your invoice #${invoice.invoiceNumber} (${FormatUtils.currencyShort(invoice.grandTotal)}) from $shopName. Thank you!"
        }

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            clipData = ClipData.newRawUri("Invoice PDF", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            setPackage("com.whatsapp")
        }

        val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            clipData = ClipData.newRawUri("Invoice PDF", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val chooserIntent = Intent.createChooser(fallbackIntent, "Share Invoice PDF").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        try {
            context.startActivity(shareIntent)
        } catch (_: ActivityNotFoundException) {
            try {
                context.startActivity(chooserIntent)
            } catch (e: Exception) {
                error("No app available to share PDF: ${e.message}")
            }
        } catch (_: Exception) {
            try {
                context.startActivity(chooserIntent)
            } catch (e: Exception) {
                error("Failed to open share sheet: ${e.message}")
            }
        }
    }
}
