package com.example.data

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.google.firebase.FirebaseApp
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.util.Date

@Keep
@IgnoreExtraProperties
data class CloudOrder(
    val orderId: String = "",
    val orderNumber: String = "",
    val customerUid: String = "",
    val customerEmail: String = "",
    val customerName: String = "",
    val mobile: String = "",
    val address: String = "",
    val deliveryType: String = "DELIVERY",
    val paymentMethod: String = "COD",
    val status: String = "PENDING",
    val itemsJson: String = "[]",
    val totalAmount: Double = 0.0,
    val parchhiImagePath: String? = null,
    val notes: String = "",
    val timestamp: Long = 0L
) {
    /**
     * Converts a cloud order into [CustomerOrderEntity] so existing POS cart loading
     * (`MainViewModel.loadOrderIntoPos`) works without duplicating cart parsing logic.
     */
    fun toEntity(): CustomerOrderEntity = CustomerOrderEntity(
        id = orderId.hashCode().toLong().let { if (it == 0L) 1L else kotlin.math.abs(it) },
        orderNumber = orderNumber.ifBlank { orderId },
        customerName = customerName.ifBlank { "Customer" },
        mobile = mobile,
        address = address,
        deliveryType = deliveryType,
        paymentMethod = paymentMethod,
        status = status,
        itemsJson = itemsJson,
        totalAmount = totalAmount,
        parchhiImagePath = parchhiImagePath,
        notes = notes,
        createdAt = if (timestamp > 0L) timestamp else System.currentTimeMillis()
    )
}

/**
 * Single source of truth for real-time customer orders using Firebase Firestore
 * collection `"orders"`. Room is updated only as a secondary local cache after
 * Firestore succeeds so failures are never hidden.
 */
class OrderRepository(
    private val context: Context,
    private val database: AppDatabase
) {
    companion object {
        const val COLLECTION_ORDERS = "orders"
        private const val TAG = "OrderRepository"

        fun ensureFirebaseInitialized(context: Context): Boolean {
            return try {
                val appContext = context.applicationContext
                if (FirebaseApp.getApps(appContext).isNotEmpty()) {
                    true
                } else {
                    FirebaseApp.initializeApp(appContext) != null ||
                        FirebaseApp.getApps(appContext).isNotEmpty()
                }
            } catch (t: Throwable) {
                Log.e(TAG, "FirebaseApp initialization failed: ${t.message}", t)
                false
            }
        }
    }

    private fun getFirestoreOrThrow(): FirebaseFirestore {
        if (!ensureFirebaseInitialized(context)) {
            throw IllegalStateException("Firebase is not initialized. Check app/google-services.json.")
        }
        return FirebaseFirestore.getInstance()
    }

    /**
     * Writes the new order directly to `FirebaseFirestore.getInstance().collection("orders").document(orderId).set(orderMap)`.
     * Never silently falls back to Room on failure — returns the exact Firebase exception inside [Result.failure].
     */
    suspend fun placeOrder(
        customerUid: String,
        customerEmail: String,
        customerName: String,
        mobile: String,
        address: String,
        deliveryType: String,
        paymentMethod: String,
        cart: List<CartLine>,
        parchhiPath: String?,
        notes: String
    ): Result<String> {
        return try {
            val firestore = getFirestoreOrThrow()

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

            val now = System.currentTimeMillis()
            val suffix = (100..999).random()
            val orderId = "ORD-${now % 100000}-$suffix"
            val totalAmount = cart.sumOf { it.lineSubtotal }
            val resolvedName = customerName.trim().ifBlank { "Customer" }

            val orderMap = hashMapOf<String, Any>(
                "orderId" to orderId,
                "orderNumber" to orderId,
                "customerUid" to customerUid.trim(),
                "customerEmail" to customerEmail.trim().lowercase(),
                "customerName" to resolvedName,
                "mobile" to mobile.trim(),
                "address" to address.trim(),
                "deliveryType" to deliveryType,
                "paymentMethod" to paymentMethod,
                "status" to "PENDING",
                "itemsJson" to arr.toString(),
                "totalAmount" to totalAmount,
                "notes" to notes.trim(),
                "timestamp" to now,
                "createdAt" to now,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!parchhiPath.isNullOrBlank()) {
                orderMap["parchhiImagePath"] = parchhiPath
            }

            firestore.collection(COLLECTION_ORDERS)
                .document(orderId)
                .set(orderMap)
                .await()

            Log.d(TAG, "Order saved to Firestore: $orderId")

            // Best-effort local cache copy for offline backup/history (never masks Firestore errors).
            try {
                database.orderDao().insertOrder(
                    CustomerOrderEntity(
                        orderNumber = orderId,
                        customerName = resolvedName,
                        mobile = mobile.trim(),
                        address = address.trim(),
                        deliveryType = deliveryType,
                        paymentMethod = paymentMethod,
                        status = "PENDING",
                        itemsJson = arr.toString(),
                        totalAmount = totalAmount,
                        parchhiImagePath = parchhiPath,
                        notes = notes.trim(),
                        createdAt = now
                    )
                )
            } catch (cacheErr: Exception) {
                Log.w(TAG, "Local Room order cache write failed: ${cacheErr.message}")
            }

            Result.success(orderId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send order to Firestore: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Attaches a real-time snapshot listener to the ENTIRE `orders` collection with NO
     * `uid`/`email` filter and NO `.orderBy(...)` so documents with missing or mixed-type
     * timestamps are never hidden. Sorting is performed safely in Kotlin via `sortedByDescending`.
     */
    fun listenToAllOrders(
        onOrdersChanged: (List<CloudOrder>) -> Unit,
        onError: (String) -> Unit
    ): ListenerRegistration? {
        val firestore = try {
            getFirestoreOrThrow()
        } catch (e: Exception) {
            onError(e.message ?: "Firebase init error")
            return null
        }

        return firestore.collection(COLLECTION_ORDERS)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    val detail = error.message?.takeIf { it.isNotBlank() } ?: error.code.name
                    Log.e(TAG, "Orders snapshot listener error: $detail", error)
                    onError(detail)
                    return@addSnapshotListener
                }

                val docs = snapshot?.documents.orEmpty()
                val orders = docs.mapNotNull { doc ->
                    try {
                        parseOrderDocument(doc)
                    } catch (parseErr: Exception) {
                        Log.w(TAG, "Skipping malformed order doc ${doc.id}: ${parseErr.message}")
                        null
                    }
                }.sortedByDescending { it.timestamp }

                Log.d(TAG, "Received ${orders.size} orders from Firestore")
                onOrdersChanged(orders)
            }
    }

    suspend fun updateOrderStatus(orderId: String, status: String): Result<Unit> {
        return try {
            val firestore = getFirestoreOrThrow()
            firestore.collection(COLLECTION_ORDERS)
                .document(orderId)
                .update(
                    mapOf(
                        "status" to status,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update status for $orderId: ${e.message}", e)
            Result.failure(e)
        }
    }

    private fun parseOrderDocument(doc: DocumentSnapshot): CloudOrder {
        val data = doc.data.orEmpty()
        val id = (data["orderId"] as? String)?.takeIf { it.isNotBlank() } ?: doc.id
        val number = (data["orderNumber"] as? String)?.takeIf { it.isNotBlank() } ?: id

        val ts = parseTimestampMillis(
            data["timestamp"] ?: data["createdAt"] ?: data["updatedAt"]
        )

        val total = when (val raw = data["totalAmount"]) {
            is Number -> raw.toDouble()
            is String -> raw.toDoubleOrNull() ?: 0.0
            else -> 0.0
        }

        val itemsStr = when (val rawItems = data["itemsJson"]) {
            is String -> rawItems
            is List<*> -> {
                val arr = JSONArray()
                rawItems.forEach { item ->
                    if (item is Map<*, *>) arr.put(JSONObject(item))
                }
                arr.toString()
            }
            else -> "[]"
        }

        return CloudOrder(
            orderId = id,
            orderNumber = number,
            customerUid = (data["customerUid"] as? String).orEmpty(),
            customerEmail = (data["customerEmail"] as? String).orEmpty(),
            customerName = (data["customerName"] as? String)?.ifBlank { "Customer" } ?: "Customer",
            mobile = (data["mobile"] as? String).orEmpty(),
            address = (data["address"] as? String).orEmpty(),
            deliveryType = (data["deliveryType"] as? String)?.ifBlank { "DELIVERY" } ?: "DELIVERY",
            paymentMethod = (data["paymentMethod"] as? String)?.ifBlank { "COD" } ?: "COD",
            status = (data["status"] as? String)?.ifBlank { "PENDING" } ?: "PENDING",
            itemsJson = itemsStr,
            totalAmount = total,
            parchhiImagePath = (data["parchhiImagePath"] as? String)?.takeIf { it.isNotBlank() },
            notes = (data["notes"] as? String).orEmpty(),
            timestamp = ts
        )
    }

    private fun parseTimestampMillis(raw: Any?): Long {
        return when (raw) {
            is Timestamp -> raw.toDate().time
            is Date -> raw.time
            is Number -> raw.toLong()
            is String -> raw.toLongOrNull() ?: 0L
            else -> 0L
        }
    }
}
