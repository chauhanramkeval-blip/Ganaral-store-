package com.example.core

import java.text.DecimalFormat
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object FormatUtils {
    private val inrFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply {
        maximumFractionDigits = 2
        minimumFractionDigits = 0
    }

    private val qtyFormat = DecimalFormat("0.###")
    private val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    private val dateTimeFormat = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
    private val dayStartFormat = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
    private val fileStampFormat = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault())

    fun currency(amount: Double): String {
        val safe = if (amount.isNaN() || amount.isInfinite()) 0.0 else amount
        return inrFormat.format(safe)
    }

    fun currencyShort(amount: Double): String {
        val safe = if (amount.isNaN() || amount.isInfinite()) 0.0 else amount
        return "₹" + DecimalFormat("#,##0.##").format(safe)
    }

    fun qtyWithUnit(qty: Double, unit: String): String {
        val formatted = qtyFormat.format(qty)
        return when {
            unit.equals("Kg", ignoreCase = true) && qty > 0 && qty < 1.0 ->
                "${(qty * 1000).toInt()} g"
            else -> "$formatted $unit"
        }
    }

    fun formatDate(millis: Long?): String {
        if (millis == null || millis <= 0L) return "—"
        return dateFormat.format(Date(millis))
    }

    fun formatDateTime(millis: Long): String = dateTimeFormat.format(Date(millis))

    fun fileTimestamp(): String = fileStampFormat.format(Date())

    fun isSameDay(a: Long, b: Long): Boolean =
        dayStartFormat.format(Date(a)) == dayStartFormat.format(Date(b))

    fun daysUntil(expiryMillis: Long?): Int? {
        if (expiryMillis == null || expiryMillis <= 0L) return null
        val diff = expiryMillis - System.currentTimeMillis()
        return TimeUnit.MILLISECONDS.toDays(diff).toInt()
    }

    val groceryCategories = listOf(
        "Atta/Dal",
        "Oil/Spices",
        "Snacks",
        "Personal Care",
        "Dairy"
    )

    fun categoryLabelHi(category: String): String = when (category) {
        "Atta/Dal" -> "आटा / दाल"
        "Oil/Spices" -> "तेल / मसाले"
        "Snacks" -> "नमकीन / स्नैक्स"
        "Personal Care" -> "पर्सनल केयर"
        "Dairy" -> "डेयरी"
        else -> category
    }

    val units = listOf("Pcs", "Kg", "Litre")
}
