package com.example.utils

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import com.example.core.FormatUtils
import com.example.core.ShopSettings
import com.example.data.SaleInvoiceEntity
import com.example.data.SaleLineItemEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID

data class PairedPrinter(
    val name: String,
    val address: String
)

object EscPosPrinterHelper {
    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    @SuppressLint("MissingPermission")
    fun getPairedDevices(context: Context): Result<List<PairedPrinter>> = runCatching {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter: BluetoothAdapter = manager?.adapter
            ?: error("Bluetooth is not available on this device.")
        if (!adapter.isEnabled) error("Please turn on Bluetooth first.")
        adapter.bondedDevices
            .map { PairedPrinter(it.name ?: "Thermal Printer", it.address) }
            .sortedBy { it.name }
    }

    @SuppressLint("MissingPermission")
    suspend fun printReceipt(
        context: Context,
        macAddress: String,
        settings: ShopSettings,
        invoice: SaleInvoiceEntity,
        items: List<SaleLineItemEntity>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            val adapter = manager?.adapter ?: error("Bluetooth adapter not found.")
            if (!adapter.isEnabled) error("Please turn on Bluetooth first.")
            val device: BluetoothDevice = adapter.getRemoteDevice(macAddress)
            val socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
            socket.use { s ->
                adapter.cancelDiscovery()
                s.connect()
                val bytes = buildEscPosBytes(settings, invoice, items)
                s.outputStream.write(bytes)
                s.outputStream.flush()
            }
        }
    }

    private fun buildEscPosBytes(
        settings: ShopSettings,
        invoice: SaleInvoiceEntity,
        items: List<SaleLineItemEntity>
    ): ByteArray {
        val out = ByteArrayOutputStream()
        fun writeCmd(vararg b: Int) = b.forEach { out.write(it) }
        fun line(text: String) {
            out.write((text + "\n").toByteArray(Charsets.ISO_8859_1))
        }

        // Initialize printer
        writeCmd(0x1B, 0x40)
        // Center align + Bold
        writeCmd(0x1B, 0x61, 0x01)
        writeCmd(0x1B, 0x45, 0x01)
        line(settings.shopName.take(32))
        writeCmd(0x1B, 0x45, 0x00)
        line(settings.shopAddress.take(32))
        line("Mob: ${settings.shopPhone}")
        if (invoice.isGstBill && settings.gstin.isNotBlank()) {
            line("GSTIN: ${settings.gstin}")
        }
        line("--------------------------------")
        // Left align
        writeCmd(0x1B, 0x61, 0x00)
        line("Bill: ${invoice.invoiceNumber}")
        line("Date: ${FormatUtils.formatDateTime(invoice.timestamp)}")
        line("Mode: ${invoice.paymentMode} (${if (invoice.isGstBill) "GST" else "Non-GST"})")
        val custName = invoice.customerName.trim()
            .takeIf { it.isNotBlank() && !it.equals("Walk-in Customer", ignoreCase = true) }
        val custMobile = invoice.customerMobile.filter { it.isDigit() }
        val custAddr = invoice.customerAddress.trim()
        if (custName != null) {
            line("Cust: ${custName.take(26)}")
        }
        if (custMobile.isNotBlank()) {
            val formattedMob = if (custMobile.length == 10) "+91 $custMobile" else custMobile
            line("Mob : ${formattedMob.take(26)}")
        }
        if (custAddr.isNotBlank()) {
            val addrChunks = custAddr.chunked(26).take(2)
            addrChunks.forEachIndexed { idx, chunk ->
                line(if (idx == 0) "Addr: $chunk" else "      $chunk")
            }
        }
        line("--------------------------------")
        line(String.format("%-16s %5s %9s", "ITEM", "QTY", "AMT"))
        line("--------------------------------")
        for (item in items) {
            val shortName = item.productNameEn.take(16)
            val qtyStr = "${if (item.quantity % 1.0 == 0.0) item.quantity.toInt() else item.quantity}${item.unit.take(2)}"
            val amtStr = String.format("%.2f", item.lineTotal)
            line(String.format("%-16s %5s %9s", shortName, qtyStr, amtStr))
        }
        line("--------------------------------")
        line(String.format("%-20s %11.2f", "Subtotal", invoice.subtotal))
        if (invoice.isGstBill && invoice.gstAmount > 0) {
            line(String.format("%-20s %11.2f", "GST", invoice.gstAmount))
        }
        if (invoice.discount > 0) {
            line(String.format("%-20s -%10.2f", "Discount", invoice.discount))
        }
        writeCmd(0x1B, 0x45, 0x01)
        line(String.format("%-20s Rs%9.2f", "GRAND TOTAL", invoice.grandTotal))
        writeCmd(0x1B, 0x45, 0x00)
        line("--------------------------------")
        writeCmd(0x1B, 0x61, 0x01)
        line("Thank you! Visit Again.")
        line("Chauhan Ganaral store")
        // Feed 4 lines & partial cut
        writeCmd(0x1B, 0x64, 0x04)
        writeCmd(0x1D, 0x56, 0x42, 0x00)
        return out.toByteArray()
    }
}
