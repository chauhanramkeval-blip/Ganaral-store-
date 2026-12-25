package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY nameEn ASC")
    fun getAllProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products ORDER BY nameEn ASC")
    suspend fun getAllProductsOnce(): List<ProductEntity>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getProductById(id: Long): ProductEntity?

    @Query("SELECT * FROM products WHERE barcode = :barcode LIMIT 1")
    suspend fun getProductByBarcode(barcode: String): ProductEntity?

    @Query("SELECT * FROM products WHERE itemCode = :code LIMIT 1")
    suspend fun getProductByCode(code: String): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<ProductEntity>)

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Delete
    suspend fun deleteProduct(product: ProductEntity)

    @Query("UPDATE products SET currentStock = MAX(0.0, currentStock - :deductQty), updatedAt = :now WHERE id = :productId")
    suspend fun deductStock(productId: Long, deductQty: Double, now: Long = System.currentTimeMillis())

    @Query("SELECT COUNT(*) FROM products")
    suspend fun count(): Int

    @Query("DELETE FROM products")
    suspend fun clearAll()
}

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers ORDER BY totalBalance DESC, name ASC")
    fun getAllCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers ORDER BY name ASC")
    suspend fun getAllCustomersOnce(): List<CustomerEntity>

    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    suspend fun getCustomerById(id: Long): CustomerEntity?

    @Query("SELECT * FROM khata_transactions WHERE customerId = :customerId ORDER BY timestamp DESC")
    fun getTransactionsForCustomer(customerId: Long): Flow<List<KhataTransactionEntity>>

    @Query("SELECT * FROM khata_transactions ORDER BY timestamp DESC")
    fun getAllTransactions(): Flow<List<KhataTransactionEntity>>

    @Query("SELECT * FROM khata_transactions ORDER BY timestamp DESC")
    suspend fun getAllTransactionsOnce(): List<KhataTransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: CustomerEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomers(customers: List<CustomerEntity>)

    @Update
    suspend fun updateCustomer(customer: CustomerEntity)

    @Delete
    suspend fun deleteCustomer(customer: CustomerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(tx: KhataTransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(txs: List<KhataTransactionEntity>)

    @Query("UPDATE customers SET totalBalance = totalBalance + :delta WHERE id = :customerId")
    suspend fun adjustBalance(customerId: Long, delta: Double)

    @Query("DELETE FROM khata_transactions")
    suspend fun clearAllTransactions()

    @Query("DELETE FROM customers")
    suspend fun clearAllCustomers()
}

@Dao
interface SaleDao {
    @Query("SELECT * FROM sale_invoices ORDER BY timestamp DESC")
    fun getAllInvoices(): Flow<List<SaleInvoiceEntity>>

    @Query("SELECT * FROM sale_invoices ORDER BY timestamp DESC")
    suspend fun getAllInvoicesOnce(): List<SaleInvoiceEntity>

    @Query("SELECT * FROM sale_line_items WHERE invoiceId = :invoiceId")
    suspend fun getLineItemsForInvoice(invoiceId: Long): List<SaleLineItemEntity>

    @Query("SELECT * FROM sale_line_items")
    fun getAllLineItems(): Flow<List<SaleLineItemEntity>>

    @Query("SELECT * FROM sale_line_items")
    suspend fun getAllLineItemsOnce(): List<SaleLineItemEntity>

    @Query(
        """
        SELECT productId, productNameEn, productNameHi, unit,
               SUM(quantity) AS totalQty,
               SUM(lineTotal) AS totalRevenue,
               SUM((unitPrice - purchasePrice) * quantity) AS totalProfit
        FROM sale_line_items
        GROUP BY productId, productNameEn, productNameHi, unit
        ORDER BY totalRevenue DESC
        LIMIT 10
        """
    )
    fun getTopSellingProducts(): Flow<List<TopSellingSummary>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoice(invoice: SaleInvoiceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoices(invoices: List<SaleInvoiceEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLineItems(items: List<SaleLineItemEntity>)

    @Query("SELECT COUNT(*) FROM sale_invoices")
    suspend fun invoiceCount(): Int

    @Query("DELETE FROM sale_line_items")
    suspend fun clearAllLineItems()

    @Query("DELETE FROM sale_invoices")
    suspend fun clearAllInvoices()
}

@Dao
interface OrderDao {
    @Query("SELECT * FROM customer_orders ORDER BY createdAt DESC")
    fun getAllOrders(): Flow<List<CustomerOrderEntity>>

    @Query("SELECT * FROM customer_orders ORDER BY createdAt DESC")
    suspend fun getAllOrdersOnce(): List<CustomerOrderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: CustomerOrderEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrders(orders: List<CustomerOrderEntity>)

    @Query("UPDATE customer_orders SET status = :status WHERE id = :orderId")
    suspend fun updateStatus(orderId: Long, status: String)

    @Delete
    suspend fun deleteOrder(order: CustomerOrderEntity)

    @Query("DELETE FROM customer_orders")
    suspend fun clearAll()
}

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE mobile = :mobile LIMIT 1")
    suspend fun getUserByMobile(mobile: String): UserEntity?

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE uid = :uid LIMIT 1")
    suspend fun getUserByUid(uid: String): UserEntity?

    @Query("SELECT * FROM users WHERE mobile = :mobile LIMIT 1")
    fun observeUserByMobile(mobile: String): Flow<UserEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUser(user: UserEntity): Long

    @Query("UPDATE users SET lastLoginAt = :now, uid = :uid WHERE mobile = :mobile")
    suspend fun updateLoginSession(mobile: String, uid: String, now: Long = System.currentTimeMillis())

    @Query("UPDATE users SET lastLoginAt = :now, uid = :uid, isEmailVerified = :verified WHERE LOWER(email) = LOWER(:email)")
    suspend fun updateEmailSession(email: String, uid: String, verified: Boolean, now: Long = System.currentTimeMillis())

    @Query("SELECT COUNT(*) FROM users")
    suspend fun count(): Int
}
