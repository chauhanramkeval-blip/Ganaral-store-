package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "products",
    indices = [Index(value = ["barcode"]), Index(value = ["itemCode"])]
)
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val itemCode: String,
    val barcode: String,
    val nameEn: String,
    val nameHi: String,
    val category: String,
    val unit: String, // Pcs, Kg, Litre
    val purchasePrice: Double,
    val sellingPrice: Double,
    val gstPercent: Double = 5.0,
    val currentStock: Double,
    val minStockLevel: Double,
    val expiryDateMillis: Long? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val imageUri: String? = null
)

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val mobile: String,
    val address: String,
    val totalBalance: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "khata_transactions",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["customerId"])]
)
data class KhataTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: Long,
    val type: String, // CREDIT (Udhar diya) or PAYMENT (Jama mila)
    val amount: Double,
    val note: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "sale_invoices")
data class SaleInvoiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceNumber: String,
    val timestamp: Long = System.currentTimeMillis(),
    val customerId: Long? = null,
    val customerName: String = "",
    val customerMobile: String = "",
    val customerAddress: String = "",
    val subtotal: Double,
    val gstAmount: Double,
    val discount: Double,
    val grandTotal: Double,
    val totalCost: Double,
    val paymentMode: String, // CASH, UPI, UDHAR
    val isGstBill: Boolean = true
)

@Entity(
    tableName = "sale_line_items",
    foreignKeys = [
        ForeignKey(
            entity = SaleInvoiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["invoiceId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["invoiceId"]), Index(value = ["productId"])]
)
data class SaleLineItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceId: Long,
    val productId: Long,
    val productNameEn: String,
    val productNameHi: String,
    val unit: String,
    val quantity: Double,
    val unitPrice: Double,
    val purchasePrice: Double,
    val gstPercent: Double,
    val lineTotal: Double
)

@Entity(tableName = "customer_orders")
data class CustomerOrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderNumber: String,
    val customerName: String,
    val mobile: String,
    val address: String,
    val deliveryType: String, // DELIVERY or PICKUP
    val paymentMethod: String, // UPI or COD
    val status: String, // PENDING, PACKED, COMPLETED, CANCELLED
    val itemsJson: String, // JSON array of {productId, nameEn, nameHi, unit, qty, price}
    val totalAmount: Double,
    val parchhiImagePath: String? = null,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class TopSellingSummary(
    val productId: Long,
    val productNameEn: String,
    val productNameHi: String,
    val unit: String,
    val totalQty: Double,
    val totalRevenue: Double,
    val totalProfit: Double
)

@Entity(
    tableName = "users",
    indices = [
        Index(value = ["mobile"]),
        Index(value = ["email"]),
        Index(value = ["uid"], unique = true)
    ]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uid: String,
    val fullName: String,
    val email: String = "",
    val mobile: String = "", // Optional 10-digit Indian mobile number
    val countryCode: String = "+91",
    val role: String, // SHOPKEEPER or CUSTOMER
    val shopName: String = "",
    val isEmailVerified: Boolean = false,
    val passwordHash: String = "",
    val passwordSalt: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val lastLoginAt: Long = System.currentTimeMillis()
)
