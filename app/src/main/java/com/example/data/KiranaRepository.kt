package com.example.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

data class CartLine(
    val product: ProductEntity,
    val quantity: Double // for Kg: e.g., 0.25, 0.5, 1.5; for Pcs/Litre: e.g., 1.0, 2.0
) {
    val lineSubtotal: Double get() = product.sellingPrice * quantity
    val lineGst: Double get() = lineSubtotal * (product.gstPercent / 100.0)
    val lineCost: Double get() = product.purchasePrice * quantity
}

class KiranaRepository(private val db: AppDatabase) {

    private val productDao = db.productDao()
    private val customerDao = db.customerDao()
    private val saleDao = db.saleDao()
    private val orderDao = db.orderDao()
    private val userDao = db.userDao()

    val products: Flow<List<ProductEntity>> = productDao.getAllProducts()
    val customers: Flow<List<CustomerEntity>> = customerDao.getAllCustomers()
    val allTransactions: Flow<List<KhataTransactionEntity>> = customerDao.getAllTransactions()
    val invoices: Flow<List<SaleInvoiceEntity>> = saleDao.getAllInvoices()
    val allLineItems: Flow<List<SaleLineItemEntity>> = saleDao.getAllLineItems()
    val topSelling: Flow<List<TopSellingSummary>> = saleDao.getTopSellingProducts()
    val orders: Flow<List<CustomerOrderEntity>> = orderDao.getAllOrders()

    fun transactionsForCustomer(customerId: Long): Flow<List<KhataTransactionEntity>> =
        customerDao.getTransactionsForCustomer(customerId)

    suspend fun findByBarcode(barcode: String): ProductEntity? =
        productDao.getProductByBarcode(barcode.trim())

    suspend fun saveProduct(product: ProductEntity): Long =
        productDao.insertProduct(product.copy(updatedAt = System.currentTimeMillis()))

    suspend fun updateProduct(product: ProductEntity) =
        productDao.updateProduct(product.copy(updatedAt = System.currentTimeMillis()))

    suspend fun deleteProduct(product: ProductEntity) =
        productDao.deleteProduct(product)

    suspend fun importProductsUpsert(incoming: List<ProductEntity>): Int {
        var count = 0
        db.withTransaction {
            for (p in incoming) {
                val existing = when {
                    p.barcode.isNotBlank() -> productDao.getProductByBarcode(p.barcode)
                    p.itemCode.isNotBlank() -> productDao.getProductByCode(p.itemCode)
                    else -> null
                }
                if (existing != null) {
                    productDao.updateProduct(
                        p.copy(id = existing.id, updatedAt = System.currentTimeMillis())
                    )
                } else {
                    productDao.insertProduct(p.copy(id = 0, updatedAt = System.currentTimeMillis()))
                }
                count++
            }
        }
        return count
    }

    suspend fun saveCustomer(customer: CustomerEntity): Long =
        customerDao.insertCustomer(customer)

    suspend fun deleteCustomer(customer: CustomerEntity) =
        customerDao.deleteCustomer(customer)

    suspend fun recordKhataTransaction(
        customerId: Long,
        type: String, // "CREDIT" or "PAYMENT"
        amount: Double,
        note: String
    ) {
        if (amount <= 0.0) return
        db.withTransaction {
            customerDao.insertTransaction(
                KhataTransactionEntity(
                    customerId = customerId,
                    type = type,
                    amount = amount,
                    note = note.trim().ifBlank {
                        if (type == "CREDIT") "Udhar given" else "Payment received"
                    },
                    timestamp = System.currentTimeMillis()
                )
            )
            val delta = if (type == "CREDIT") amount else -amount
            customerDao.adjustBalance(customerId, delta)
        }
    }

    suspend fun completePosSale(
        cart: List<CartLine>,
        isGstBill: Boolean,
        discount: Double,
        paymentMode: String, // CASH, UPI, UDHAR
        customer: CustomerEntity?,
        customerName: String = "",
        customerMobile: String = "",
        customerAddress: String = ""
    ): Pair<SaleInvoiceEntity, List<SaleLineItemEntity>> {
        val subtotal = cart.sumOf { it.lineSubtotal }
        val gstAmount = if (isGstBill) cart.sumOf { it.lineGst } else 0.0
        val totalCost = cart.sumOf { it.lineCost }
        val safeDiscount = discount.coerceIn(0.0, subtotal + gstAmount)
        val grandTotal = (subtotal + gstAmount - safeDiscount).coerceAtLeast(0.0)

        val resolvedName = customerName.trim().ifBlank { customer?.name?.trim().orEmpty() }
        val resolvedMobile = customerMobile.filter { it.isDigit() }.ifBlank {
            customer?.mobile?.filter { it.isDigit() }.orEmpty()
        }
        val resolvedAddress = customerAddress.trim().ifBlank { customer?.address?.trim().orEmpty() }

        return db.withTransaction {
            val invNum = "INV-${1001 + saleDao.invoiceCount() + (System.currentTimeMillis() % 100)}"
            val invoice = SaleInvoiceEntity(
                invoiceNumber = invNum,
                timestamp = System.currentTimeMillis(),
                customerId = customer?.id,
                customerName = resolvedName,
                customerMobile = resolvedMobile,
                customerAddress = resolvedAddress,
                subtotal = subtotal,
                gstAmount = gstAmount,
                discount = safeDiscount,
                grandTotal = grandTotal,
                totalCost = totalCost,
                paymentMode = paymentMode,
                isGstBill = isGstBill
            )
            val invoiceId = saleDao.insertInvoice(invoice)
            val lineItems = cart.map { line ->
                SaleLineItemEntity(
                    invoiceId = invoiceId,
                    productId = line.product.id,
                    productNameEn = line.product.nameEn,
                    productNameHi = line.product.nameHi,
                    unit = line.product.unit,
                    quantity = line.quantity,
                    unitPrice = line.product.sellingPrice,
                    purchasePrice = line.product.purchasePrice,
                    gstPercent = if (isGstBill) line.product.gstPercent else 0.0,
                    lineTotal = line.lineSubtotal
                )
            }
            saleDao.insertLineItems(lineItems)
            cart.forEach { line ->
                productDao.deductStock(line.product.id, line.quantity)
            }
            if (paymentMode == "UDHAR" && customer != null) {
                customerDao.insertTransaction(
                    KhataTransactionEntity(
                        customerId = customer.id,
                        type = "CREDIT",
                        amount = grandTotal,
                        note = "POS Bill #$invNum",
                        timestamp = System.currentTimeMillis()
                    )
                )
                customerDao.adjustBalance(customer.id, grandTotal)
            }
            invoice.copy(id = invoiceId) to lineItems
        }
    }

    suspend fun placeCustomerOrder(
        customerName: String,
        mobile: String,
        address: String,
        deliveryType: String,
        paymentMethod: String,
        cart: List<CartLine>,
        parchhiPath: String?,
        notes: String
    ): Long {
        val arr = JSONArray()
        cart.forEach { line ->
            val obj = JSONObject()
                .put("productId", line.product.id)
                .put("nameEn", line.product.nameEn)
                .put("nameHi", line.product.nameHi)
                .put("unit", line.product.unit)
                .put("qty", line.quantity)
                .put("price", line.product.sellingPrice)
            arr.put(obj)
        }
        val orderNum = "ORD-${(200..999).random()}-${System.currentTimeMillis() % 100}"
        val order = CustomerOrderEntity(
            orderNumber = orderNum,
            customerName = customerName.trim().ifBlank { "Customer" },
            mobile = mobile.trim(),
            address = address.trim(),
            deliveryType = deliveryType,
            paymentMethod = paymentMethod,
            status = "PENDING",
            itemsJson = arr.toString(),
            totalAmount = cart.sumOf { it.lineSubtotal },
            parchhiImagePath = parchhiPath,
            notes = notes.trim(),
            createdAt = System.currentTimeMillis()
        )
        return orderDao.insertOrder(order)
    }

    suspend fun updateOrderStatus(orderId: Long, status: String) =
        orderDao.updateStatus(orderId, status)

    suspend fun getAllProductsOnce() = productDao.getAllProductsOnce()
    suspend fun getAllCustomersOnce() = customerDao.getAllCustomersOnce()
    suspend fun getAllTransactionsOnce() = customerDao.getAllTransactionsOnce()
    suspend fun getAllInvoicesOnce() = saleDao.getAllInvoicesOnce()
    suspend fun getAllLineItemsOnce() = saleDao.getAllLineItemsOnce()
    suspend fun getAllOrdersOnce() = orderDao.getAllOrdersOnce()

    suspend fun restoreSnapshot(
        products: List<ProductEntity>,
        customers: List<CustomerEntity>,
        transactions: List<KhataTransactionEntity>,
        invoices: List<SaleInvoiceEntity>,
        lineItems: List<SaleLineItemEntity>,
        orders: List<CustomerOrderEntity>
    ) {
        db.withTransaction {
            saleDao.clearAllLineItems()
            saleDao.clearAllInvoices()
            customerDao.clearAllTransactions()
            customerDao.clearAllCustomers()
            orderDao.clearAll()
            productDao.clearAll()

            if (products.isNotEmpty()) productDao.insertProducts(products)
            if (customers.isNotEmpty()) customerDao.insertCustomers(customers)
            if (transactions.isNotEmpty()) customerDao.insertTransactions(transactions)
            if (invoices.isNotEmpty()) saleDao.insertInvoices(invoices)
            if (lineItems.isNotEmpty()) saleDao.insertLineItems(lineItems)
            if (orders.isNotEmpty()) orderDao.insertOrders(orders)
        }
    }

    suspend fun getUserByMobile(mobile: String): UserEntity? =
        userDao.getUserByMobile(mobile.trim())

    suspend fun getUserByEmail(email: String): UserEntity? =
        userDao.getUserByEmail(email.trim().lowercase())

    suspend fun getUserByUid(uid: String): UserEntity? =
        userDao.getUserByUid(uid.trim())

    suspend fun saveUser(user: UserEntity): Long =
        userDao.upsertUser(user)

    suspend fun updateUserLoginSession(mobile: String, uid: String) =
        userDao.updateLoginSession(mobile.trim(), uid.trim())

    suspend fun updateUserEmailSession(email: String, uid: String, verified: Boolean) =
        userDao.updateEmailSession(email.trim().lowercase(), uid.trim(), verified)
}
