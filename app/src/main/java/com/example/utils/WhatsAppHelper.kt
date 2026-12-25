package com.example.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.core.FormatUtils
import com.example.data.CustomerEntity
import java.net.URLEncoder

object WhatsAppHelper {

    fun sendUdharReminder(
        context: Context,
        customer: CustomerEntity,
        shopName: String,
        shopNameHi: String,
        isHindi: Boolean
    ): Result<Unit> = runCatching {
        val rawDigits = customer.mobile.filter { it.isDigit() }
        val phoneWithCountry = when {
            rawDigits.length == 10 -> "91$rawDigits"
            rawDigits.length > 10 -> rawDigits
            else -> rawDigits
        }
        val balanceText = FormatUtils.currencyShort(customer.totalBalance)
        val message = if (isHindi) {
            "नमस्ते ${customer.name} जी,\n${shopNameHi.ifBlank { shopName }} में आपका उधार खाता बकाया $balanceText है।\nकृपया सुविधा अनुसार भुगतान करें। धन्यवाद!"
        } else {
            "Hello ${customer.name},\nYour pending Udhar balance at $shopName is $balanceText.\nKindly clear the payment at your convenience. Thank you!"
        }
        val encoded = URLEncoder.encode(message, "UTF-8")
        val uri = if (phoneWithCountry.isNotBlank()) {
            Uri.parse("https://api.whatsapp.com/send?phone=$phoneWithCountry&text=$encoded")
        } else {
            Uri.parse("https://api.whatsapp.com/send?text=$encoded")
        }
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
