package com.example.utils

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.core.FormatUtils
import com.example.data.CustomerEntity
import com.example.data.KhataTransactionEntity
import com.example.data.ProductEntity
import com.example.data.SaleInvoiceEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.poi.ss.usermodel.BorderStyle
import org.apache.poi.ss.usermodel.CellType
import org.apache.poi.ss.usermodel.FillPatternType
import org.apache.poi.ss.usermodel.IndexedColors
import org.apache.poi.ss.usermodel.Row
import org.apache.poi.ss.usermodel.WorkbookFactory
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ExcelHelper {

    /**
     * Imports products from either `.xlsx` (Apache POI) or `.csv` Uri.
     * Expected columns:
     * ItemCode, Barcode, NameEN, NameHI, Category, Unit, PurchasePrice, SellingPrice, GST%, CurrentStock, MinStock, Expiry(yyyy-MM-dd)
     */
    suspend fun importProducts(context: Context, uri: Uri): Result<List<ProductEntity>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val fileName = uri.lastPathSegment?.lowercase(Locale.ROOT).orEmpty()
                val mime = context.contentResolver.getType(uri)?.lowercase(Locale.ROOT).orEmpty()
                val isCsv = fileName.endsWith(".csv") || mime.contains("csv") || mime.contains("text/")

                val parsed = mutableListOf<ProductEntity>()
                if (isCsv) {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
                            var first = true
                            reader.forEachLine { line ->
                                val trimmed = line.trim()
                                if (trimmed.isEmpty()) return@forEachLine
                                if (first && trimmed.lowercase(Locale.ROOT).contains("name")) {
                                    first = false
                                    return@forEachLine
                                }
                                first = false
                                val cols = splitCsvLine(trimmed)
                                rowToProduct(cols)?.let(parsed::add)
                            }
                        }
                    } ?: error("Unable to open selected file.")
                } else {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        WorkbookFactory.create(stream).use { workbook ->
                            val sheet = workbook.getSheetAt(0)
                            for (i in 1..sheet.lastRowNum) {
                                val row = sheet.getRow(i) ?: continue
                                val cols = (0..11).map { idx -> cellToString(row, idx) }
                                rowToProduct(cols)?.let(parsed::add)
                            }
                        }
                    } ?: error("Unable to open selected Excel file.")
                }
                if (parsed.isEmpty()) error("No valid product rows found. Check column order.")
                parsed
            }
        }

    /**
     * Exports a formatted multi-sheet `.xlsx` report directly to the device Downloads folder:
     * 1. Daily Sales
     * 2. Net Profit Summary
     * 3. Current Stock
     * 4. Khata Ledger
     * Avoids `autoSizeColumn` so it executes safely on Android without `java.awt`.
     */
    suspend fun exportFullReportToDownloads(
        context: Context,
        products: List<ProductEntity>,
        invoices: List<SaleInvoiceEntity>,
        customers: List<CustomerEntity>,
        transactions: List<KhataTransactionEntity>
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val workbook = XSSFWorkbook()
            val headerStyle = workbook.createCellStyle().apply {
                fillForegroundColor = IndexedColors.SEA_GREEN.index
                fillPattern = FillPatternType.SOLID_FOREGROUND
                borderBottom = BorderStyle.THIN
                val font = workbook.createFont().apply {
                    bold = true
                    color = IndexedColors.WHITE.index
                }
                setFont(font)
            }

            fun writeHeader(row: Row, headers: List<String>) {
                headers.forEachIndexed { idx, title ->
                    val c = row.createCell(idx)
                    c.setCellValue(title)
                    c.cellStyle = headerStyle
                }
            }

            // Sheet 1: Daily Sales
            val salesSheet = workbook.createSheet("Daily Sales")
            writeHeader(
                salesSheet.createRow(0),
                listOf("Invoice #", "Date", "Customer", "Payment", "Bill Type", "Subtotal", "GST", "Discount", "Grand Total", "Cost", "Profit")
            )
            invoices.forEachIndexed { i, inv ->
                val r = salesSheet.createRow(i + 1)
                r.createCell(0).setCellValue(inv.invoiceNumber)
                r.createCell(1).setCellValue(FormatUtils.formatDateTime(inv.timestamp))
                r.createCell(2).setCellValue(inv.customerName.ifBlank { "Walk-in Customer" })
                r.createCell(3).setCellValue(inv.paymentMode)
                r.createCell(4).setCellValue(if (inv.isGstBill) "GST" else "Non-GST")
                r.createCell(5).setCellValue(inv.subtotal)
                r.createCell(6).setCellValue(inv.gstAmount)
                r.createCell(7).setCellValue(inv.discount)
                r.createCell(8).setCellValue(inv.grandTotal)
                r.createCell(9).setCellValue(inv.totalCost)
                r.createCell(10).setCellValue(inv.grandTotal - inv.gstAmount - inv.totalCost)
            }
            listOf(4200, 5200, 5400, 3200, 3200, 3400, 2800, 3000, 3800, 3400, 3400)
                .forEachIndexed { idx, w -> salesSheet.setColumnWidth(idx, w) }

            // Sheet 2: Net Profit Summary
            val profitSheet = workbook.createSheet("Net Profit")
            writeHeader(profitSheet.createRow(0), listOf("Metric", "Value (INR / Count)"))
            val totalRevenue = invoices.sumOf { it.grandTotal }
            val totalGst = invoices.sumOf { it.gstAmount }
            val totalCost = invoices.sumOf { it.totalCost }
            val netProfit = totalRevenue - totalGst - totalCost
            val today = System.currentTimeMillis()
            val todayInvoices = invoices.filter { FormatUtils.isSameDay(it.timestamp, today) }
            val summaryRows = listOf(
                "Total Invoices" to invoices.size.toDouble(),
                "Today's Sales" to todayInvoices.sumOf { it.grandTotal },
                "Today's Net Profit" to todayInvoices.sumOf { it.grandTotal - it.gstAmount - it.totalCost },
                "Total Revenue" to totalRevenue,
                "Total GST Collected" to totalGst,
                "Total Purchase Cost" to totalCost,
                "Total Net Profit" to netProfit,
                "Total Pending Udhar" to customers.sumOf { it.totalBalance },
                "Total Stock Valuation (Cost)" to products.sumOf { it.purchasePrice * it.currentStock }
            )
            summaryRows.forEachIndexed { i, pair ->
                val r = profitSheet.createRow(i + 1)
                r.createCell(0).setCellValue(pair.first)
                r.createCell(1).setCellValue(pair.second)
            }
            profitSheet.setColumnWidth(0, 7800)
            profitSheet.setColumnWidth(1, 5200)

            // Sheet 3: Current Stock
            val stockSheet = workbook.createSheet("Current Stock")
            writeHeader(
                stockSheet.createRow(0),
                listOf("Item Code", "Barcode", "Name (EN)", "Name (HI)", "Category", "Unit", "Purchase Price", "MRP", "GST %", "Stock", "Min Alert", "Expiry Date")
            )
            products.forEachIndexed { i, p ->
                val r = stockSheet.createRow(i + 1)
                r.createCell(0).setCellValue(p.itemCode)
                r.createCell(1).setCellValue(p.barcode)
                r.createCell(2).setCellValue(p.nameEn)
                r.createCell(3).setCellValue(p.nameHi)
                r.createCell(4).setCellValue(p.category)
                r.createCell(5).setCellValue(p.unit)
                r.createCell(6).setCellValue(p.purchasePrice)
                r.createCell(7).setCellValue(p.sellingPrice)
                r.createCell(8).setCellValue(p.gstPercent)
                r.createCell(9).setCellValue(p.currentStock)
                r.createCell(10).setCellValue(p.minStockLevel)
                r.createCell(11).setCellValue(FormatUtils.formatDate(p.expiryDateMillis))
            }
            listOf(3200, 4800, 7200, 7200, 4200, 2600, 3800, 3200, 2400, 2800, 3000, 4000)
                .forEachIndexed { idx, w -> stockSheet.setColumnWidth(idx, w) }

            // Sheet 4: Khata Ledger
            val khataSheet = workbook.createSheet("Khata Ledger")
            val customerMap = customers.associateBy { it.id }
            writeHeader(
                khataSheet.createRow(0),
                listOf("Customer", "Mobile", "Type", "Amount", "Note", "Date", "Current Balance")
            )
            transactions.forEachIndexed { i, tx ->
                val c = customerMap[tx.customerId]
                val r = khataSheet.createRow(i + 1)
                r.createCell(0).setCellValue(c?.name ?: "Unknown")
                r.createCell(1).setCellValue(c?.mobile ?: "")
                r.createCell(2).setCellValue(if (tx.type == "CREDIT") "Udhar Diya" else "Jama Mila")
                r.createCell(3).setCellValue(tx.amount)
                r.createCell(4).setCellValue(tx.note)
                r.createCell(5).setCellValue(FormatUtils.formatDateTime(tx.timestamp))
                r.createCell(6).setCellValue(c?.totalBalance ?: 0.0)
            }
            listOf(5200, 4000, 3600, 3200, 6800, 5000, 4000)
                .forEachIndexed { idx, w -> khataSheet.setColumnWidth(idx, w) }

            val fileName = "KiranaPro_Report_${FormatUtils.fileTimestamp()}.xlsx"
            saveBytesToDownloads(
                context = context,
                fileName = fileName,
                mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            ) { out -> workbook.write(out) }
            workbook.close()
            "Downloads/$fileName"
        }
    }

    suspend fun exportCsvTemplateToDownloads(context: Context, products: List<ProductEntity>): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val sb = StringBuilder()
                sb.appendLine("ItemCode,Barcode,NameEN,NameHI,Category,Unit,PurchasePrice,SellingPrice,GSTPercent,CurrentStock,MinStock,ExpiryDate")
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                products.take(25).forEach { p ->
                    val exp = p.expiryDateMillis?.let { sdf.format(Date(it)) } ?: ""
                    sb.appendLine(
                        "${escapeCsv(p.itemCode)},${escapeCsv(p.barcode)},${escapeCsv(p.nameEn)},${escapeCsv(p.nameHi)},${escapeCsv(p.category)},${p.unit},${p.purchasePrice},${p.sellingPrice},${p.gstPercent},${p.currentStock},${p.minStockLevel},$exp"
                    )
                }
                val fileName = "KiranaPro_Stock_Template_${FormatUtils.fileTimestamp()}.csv"
                saveBytesToDownloads(context, fileName, "text/csv") { out ->
                    out.write(sb.toString().toByteArray(Charsets.UTF_8))
                }
                "Downloads/$fileName"
            }
        }

    private fun saveBytesToDownloads(
        context: Context,
        fileName: String,
        mimeType: String,
        writer: (java.io.OutputStream) -> Unit
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("Failed to create file in Downloads.")
            context.contentResolver.openOutputStream(uri)?.use(writer)
                ?: error("Failed to write file stream.")
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            context.contentResolver.update(uri, values, null, null)
        } else {
            @Suppress("DEPRECATION")
            val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            dir.mkdirs()
            val file = File(dir, fileName)
            FileOutputStream(file).use(writer)
        }
    }

    private fun cellToString(row: Row, idx: Int): String {
        val cell = row.getCell(idx) ?: return ""
        return when (cell.cellType) {
            CellType.NUMERIC -> {
                val d = cell.numericCellValue
                if (d == d.toLong().toDouble()) d.toLong().toString() else d.toString()
            }
            CellType.STRING -> cell.stringCellValue.trim()
            CellType.BOOLEAN -> cell.booleanCellValue.toString()
            else -> cell.toString().trim()
        }
    }

    private fun rowToProduct(cols: List<String>): ProductEntity? {
        val nameEn = cols.getOrNull(2)?.trim().orEmpty()
        if (nameEn.isBlank()) return null
        val itemCode = cols.getOrNull(0)?.trim().orEmpty().ifBlank { "IMP-${(100..999).random()}" }
        val barcode = cols.getOrNull(1)?.trim().orEmpty()
        val nameHi = cols.getOrNull(3)?.trim().orEmpty().ifBlank { nameEn }
        val category = cols.getOrNull(4)?.trim().orEmpty().ifBlank { "Atta/Dal" }
        val unit = cols.getOrNull(5)?.trim().orEmpty().ifBlank { "Pcs" }
        val purchase = cols.getOrNull(6)?.toDoubleOrNull() ?: 0.0
        val selling = cols.getOrNull(7)?.toDoubleOrNull() ?: purchase
        val gst = cols.getOrNull(8)?.toDoubleOrNull() ?: 5.0
        val stock = cols.getOrNull(9)?.toDoubleOrNull() ?: 0.0
        val minStock = cols.getOrNull(10)?.toDoubleOrNull() ?: 5.0
        val expiryMillis = parseDate(cols.getOrNull(11)?.trim().orEmpty())

        return ProductEntity(
            itemCode = itemCode,
            barcode = barcode,
            nameEn = nameEn,
            nameHi = nameHi,
            category = category,
            unit = unit,
            purchasePrice = purchase,
            sellingPrice = selling,
            gstPercent = gst,
            currentStock = stock,
            minStockLevel = minStock,
            expiryDateMillis = expiryMillis
        )
    }

    private fun parseDate(text: String): Long? {
        if (text.isBlank()) return null
        val formats = listOf("yyyy-MM-dd", "dd-MM-yyyy", "dd/MM/yyyy", "dd MMM yyyy")
        for (fmt in formats) {
            try {
                return SimpleDateFormat(fmt, Locale.getDefault()).parse(text)?.time
            } catch (_: Exception) {
            }
        }
        return null
    }

    private fun splitCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    result.add(current.toString().trim())
                    current.clear()
                }
                else -> current.append(ch)
            }
        }
        result.add(current.toString().trim())
        return result
    }

    private fun escapeCsv(s: String): String =
        if (s.contains(",") || s.contains("\"")) "\"${s.replace("\"", "\"\"")}\"" else s
}
