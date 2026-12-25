package com.example.utils

import android.content.Context
import android.net.Uri
import com.example.data.CustomerEntity
import com.example.data.CustomerOrderEntity
import com.example.data.KhataTransactionEntity
import com.example.data.KiranaRepository
import com.example.data.ProductEntity
import com.example.data.SaleInvoiceEntity
import com.example.data.SaleLineItemEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object BackupHelper {

    suspend fun exportBackupJson(
        context: Context,
        uri: Uri,
        repository: KiranaRepository
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val products = repository.getAllProductsOnce()
            val customers = repository.getAllCustomersOnce()
            val txs = repository.getAllTransactionsOnce()
            val invoices = repository.getAllInvoicesOnce()
            val lineItems = repository.getAllLineItemsOnce()
            val orders = repository.getAllOrdersOnce()

            val root = JSONObject()
                .put("app", "KiranaPro")
                .put("version", 1)
                .put("exportedAt", System.currentTimeMillis())
                .put("products", JSONArray().apply {
                    products.forEach { p ->
                        put(
                            JSONObject()
                                .put("id", p.id)
                                .put("itemCode", p.itemCode)
                                .put("barcode", p.barcode)
                                .put("nameEn", p.nameEn)
                                .put("nameHi", p.nameHi)
                                .put("category", p.category)
                                .put("unit", p.unit)
                                .put("purchasePrice", p.purchasePrice)
                                .put("sellingPrice", p.sellingPrice)
                                .put("gstPercent", p.gstPercent)
                                .put("currentStock", p.currentStock)
                                .put("minStockLevel", p.minStockLevel)
                                .put("expiryDateMillis", p.expiryDateMillis ?: JSONObject.NULL)
                                .put("updatedAt", p.updatedAt)
                                .put("imageUri", p.imageUri ?: JSONObject.NULL)
                        )
                    }
                })
                .put("customers", JSONArray().apply {
                    customers.forEach { c ->
                        put(
                            JSONObject()
                                .put("id", c.id)
                                .put("name", c.name)
                                .put("mobile", c.mobile)
                                .put("address", c.address)
                                .put("totalBalance", c.totalBalance)
                                .put("createdAt", c.createdAt)
                        )
                    }
                })
                .put("transactions", JSONArray().apply {
                    txs.forEach { t ->
                        put(
                            JSONObject()
                                .put("id", t.id)
                                .put("customerId", t.customerId)
                                .put("type", t.type)
                                .put("amount", t.amount)
                                .put("note", t.note)
                                .put("timestamp", t.timestamp)
                        )
                    }
                })
                .put("invoices", JSONArray().apply {
                    invoices.forEach { inv ->
                        put(
                            JSONObject()
                                .put("id", inv.id)
                                .put("invoiceNumber", inv.invoiceNumber)
                                .put("timestamp", inv.timestamp)
                                .put("customerId", inv.customerId ?: JSONObject.NULL)
                                .put("customerName", inv.customerName)
                                .put("customerMobile", inv.customerMobile)
                                .put("customerAddress", inv.customerAddress)
                                .put("subtotal", inv.subtotal)
                                .put("gstAmount", inv.gstAmount)
                                .put("discount", inv.discount)
                                .put("grandTotal", inv.grandTotal)
                                .put("totalCost", inv.totalCost)
                                .put("paymentMode", inv.paymentMode)
                                .put("isGstBill", inv.isGstBill)
                        )
                    }
                })
                .put("lineItems", JSONArray().apply {
                    lineItems.forEach { li ->
                        put(
                            JSONObject()
                                .put("id", li.id)
                                .put("invoiceId", li.invoiceId)
                                .put("productId", li.productId)
                                .put("productNameEn", li.productNameEn)
                                .put("productNameHi", li.productNameHi)
                                .put("unit", li.unit)
                                .put("quantity", li.quantity)
                                .put("unitPrice", li.unitPrice)
                                .put("purchasePrice", li.purchasePrice)
                                .put("gstPercent", li.gstPercent)
                                .put("lineTotal", li.lineTotal)
                        )
                    }
                })
                .put("orders", JSONArray().apply {
                    orders.forEach { o ->
                        put(
                            JSONObject()
                                .put("id", o.id)
                                .put("orderNumber", o.orderNumber)
                                .put("customerName", o.customerName)
                                .put("mobile", o.mobile)
                                .put("address", o.address)
                                .put("deliveryType", o.deliveryType)
                                .put("paymentMethod", o.paymentMethod)
                                .put("status", o.status)
                                .put("itemsJson", o.itemsJson)
                                .put("totalAmount", o.totalAmount)
                                .put("parchhiImagePath", o.parchhiImagePath ?: JSONObject.NULL)
                                .put("notes", o.notes)
                                .put("createdAt", o.createdAt)
                        )
                    }
                })

            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(root.toString(2).toByteArray(Charsets.UTF_8))
            } ?: error("Cannot open backup destination.")
            products.size + customers.size + invoices.size + orders.size
        }
    }

    suspend fun restoreBackupJson(
        context: Context,
        uri: Uri,
        repository: KiranaRepository
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: error("Cannot read selected backup file.")
            val root = JSONObject(raw)
            if (root.optString("app") != "KiranaPro") error("Invalid KiranaPro backup file.")

            val products = mutableListOf<ProductEntity>()
            root.optJSONArray("products")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    products.add(
                        ProductEntity(
                            id = o.getLong("id"),
                            itemCode = o.optString("itemCode"),
                            barcode = o.optString("barcode"),
                            nameEn = o.optString("nameEn"),
                            nameHi = o.optString("nameHi"),
                            category = o.optString("category"),
                            unit = o.optString("unit", "Pcs"),
                            purchasePrice = o.optDouble("purchasePrice"),
                            sellingPrice = o.optDouble("sellingPrice"),
                            gstPercent = o.optDouble("gstPercent", 5.0),
                            currentStock = o.optDouble("currentStock"),
                            minStockLevel = o.optDouble("minStockLevel", 5.0),
                            expiryDateMillis = if (o.isNull("expiryDateMillis")) null else o.optLong("expiryDateMillis"),
                            updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                            imageUri = if (o.isNull("imageUri")) null else o.optString("imageUri").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }

            val customers = mutableListOf<CustomerEntity>()
            root.optJSONArray("customers")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    customers.add(
                        CustomerEntity(
                            id = o.getLong("id"),
                            name = o.optString("name"),
                            mobile = o.optString("mobile"),
                            address = o.optString("address"),
                            totalBalance = o.optDouble("totalBalance"),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            val transactions = mutableListOf<KhataTransactionEntity>()
            root.optJSONArray("transactions")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    transactions.add(
                        KhataTransactionEntity(
                            id = o.getLong("id"),
                            customerId = o.getLong("customerId"),
                            type = o.optString("type"),
                            amount = o.optDouble("amount"),
                            note = o.optString("note"),
                            timestamp = o.optLong("timestamp", System.currentTimeMillis())
                        )
                    )
                }
            }

            val invoices = mutableListOf<SaleInvoiceEntity>()
            root.optJSONArray("invoices")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    invoices.add(
                        SaleInvoiceEntity(
                            id = o.getLong("id"),
                            invoiceNumber = o.optString("invoiceNumber"),
                            timestamp = o.optLong("timestamp", System.currentTimeMillis()),
                            customerId = if (o.isNull("customerId")) null else o.optLong("customerId"),
                            customerName = o.optString("customerName", ""),
                            customerMobile = o.optString("customerMobile", ""),
                            customerAddress = o.optString("customerAddress", ""),
                            subtotal = o.optDouble("subtotal"),
                            gstAmount = o.optDouble("gstAmount"),
                            discount = o.optDouble("discount"),
                            grandTotal = o.optDouble("grandTotal"),
                            totalCost = o.optDouble("totalCost"),
                            paymentMode = o.optString("paymentMode", "CASH"),
                            isGstBill = o.optBoolean("isGstBill", true)
                        )
                    )
                }
            }

            val lineItems = mutableListOf<SaleLineItemEntity>()
            root.optJSONArray("lineItems")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    lineItems.add(
                        SaleLineItemEntity(
                            id = o.getLong("id"),
                            invoiceId = o.getLong("invoiceId"),
                            productId = o.getLong("productId"),
                            productNameEn = o.optString("productNameEn"),
                            productNameHi = o.optString("productNameHi"),
                            unit = o.optString("unit", "Pcs"),
                            quantity = o.optDouble("quantity"),
                            unitPrice = o.optDouble("unitPrice"),
                            purchasePrice = o.optDouble("purchasePrice"),
                            gstPercent = o.optDouble("gstPercent", 5.0),
                            lineTotal = o.optDouble("lineTotal")
                        )
                    )
                }
            }

            val orders = mutableListOf<CustomerOrderEntity>()
            root.optJSONArray("orders")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    orders.add(
                        CustomerOrderEntity(
                            id = o.getLong("id"),
                            orderNumber = o.optString("orderNumber"),
                            customerName = o.optString("customerName"),
                            mobile = o.optString("mobile"),
                            address = o.optString("address"),
                            deliveryType = o.optString("deliveryType", "DELIVERY"),
                            paymentMethod = o.optString("paymentMethod", "COD"),
                            status = o.optString("status", "PENDING"),
                            itemsJson = o.optString("itemsJson", "[]"),
                            totalAmount = o.optDouble("totalAmount"),
                            parchhiImagePath = if (o.isNull("parchhiImagePath")) null else o.optString("parchhiImagePath"),
                            notes = o.optString("notes"),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            repository.restoreSnapshot(products, customers, transactions, invoices, lineItems, orders)
            products.size + customers.size + invoices.size + orders.size
        }
    }
}
