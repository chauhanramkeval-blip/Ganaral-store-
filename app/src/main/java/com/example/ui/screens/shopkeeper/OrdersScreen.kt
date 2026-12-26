package com.example.ui.screens.shopkeeper

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.core.AppLang
import com.example.core.FormatUtils
import com.example.core.LocalStrings
import com.example.data.CloudOrder
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.OrdersUiState
import org.json.JSONArray
import java.io.File

@Composable
fun OrdersScreen(
    uiState: OrdersUiState,
    onUpdateStatus: (String, String) -> Unit,
    onLoadIntoPos: (CloudOrder) -> Unit,
    onRetrySync: () -> Unit
) {
    val s = LocalStrings.current
    val semantic = LocalSemanticColors.current
    var statusFilter by remember { mutableStateOf("ALL") }
    var viewPhotoPath by remember { mutableStateOf<String?>(null) }

    val filtered = remember(uiState.orders, statusFilter) {
        if (statusFilter == "ALL") uiState.orders
        else uiState.orders.filter { it.status == statusFilter }
    }

    val statusTint = when {
        uiState.errorMessage != null -> semantic.danger
        uiState.isConnected -> semantic.success
        else -> semantic.warning
    }
    val statusBg = when {
        uiState.errorMessage != null -> semantic.dangerContainer
        uiState.isConnected -> semantic.successContainer
        else -> semantic.warningContainer
    }
    val statusIcon = when {
        uiState.errorMessage != null -> Icons.Default.CloudOff
        uiState.isConnected -> Icons.Default.CloudDone
        else -> Icons.Default.CloudSync
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Live Firebase Diagnostic Line (never hides errors or empty cloud state)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = statusBg.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, statusTint.copy(alpha = 0.4f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("orders_firebase_status_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = statusIcon,
                    contentDescription = uiState.firebaseStatus,
                    tint = statusTint,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Firebase Status: ${uiState.firebaseStatus}",
                        style = MaterialTheme.typography.labelMedium,
                        color = statusTint,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("orders_firebase_status_text")
                    )
                    Text(
                        text = "Total Orders from Cloud: ${uiState.totalCloudOrders}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("orders_cloud_count_text")
                    )
                }
                IconButton(
                    onClick = onRetrySync,
                    modifier = Modifier.testTag("orders_retry_sync_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh orders",
                        tint = statusTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "ALL" to "${s.filterAll} (${uiState.orders.size})",
                "PENDING" to s.statusPending,
                "PACKED" to s.statusPacked,
                "COMPLETED" to s.statusCompleted
            ).forEach { (key, label) ->
                item {
                    FilterChip(
                        selected = statusFilter == key,
                        onClick = { statusFilter = key },
                        label = { Text(label) }
                    )
                }
            }
        }

        when {
            uiState.isLoading && uiState.orders.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Firebase Status: ${uiState.firebaseStatus}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            filtered.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    EmptyStateCard(
                        Icons.Default.ReceiptLong,
                        s.noOrdersYet,
                        if (uiState.errorMessage != null) {
                            "Firebase Status: Error (${uiState.errorMessage})"
                        } else if (s.lang == AppLang.HI) {
                            "ग्राहक मोड से भेजे गए ऑर्डर और पर्ची यहाँ रियल-टाइम दिखेंगे।"
                        } else {
                            "Orders and Parchhi lists submitted from Customer Mode appear here in real time."
                        }
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("shopkeeper_orders_list"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filtered, key = { it.orderId }) { order ->
                        val statusColor = when (order.status) {
                            "PENDING" -> semantic.warning
                            "PACKED" -> semantic.info
                            "COMPLETED" -> semantic.success
                            else -> semantic.danger
                        }
                        val statusBgColor = when (order.status) {
                            "PENDING" -> semantic.warningContainer
                            "PACKED" -> semantic.infoContainer
                            "COMPLETED" -> semantic.successContainer
                            else -> semantic.dangerContainer
                        }
                        val statusLabel = when (order.status) {
                            "PENDING" -> s.statusPending
                            "PACKED" -> s.statusPacked
                            "COMPLETED" -> s.statusCompleted
                            else -> s.statusCancelled
                        }

                        val parsedItems = remember(order.itemsJson, s.lang) {
                            buildList {
                                try {
                                    val arr = JSONArray(order.itemsJson)
                                    for (i in 0 until arr.length()) {
                                        val o = arr.getJSONObject(i)
                                        val name = if (s.lang == AppLang.HI) {
                                            o.optString("nameHi").ifBlank { o.optString("nameEn") }
                                        } else {
                                            o.optString("nameEn").ifBlank { o.optString("nameHi") }
                                        }
                                        val qty = o.optDouble("qty", 1.0)
                                        val unit = o.optString("unit", "Pcs")
                                        add("${FormatUtils.qtyWithUnit(qty, unit)} × $name")
                                    }
                                } catch (_: Exception) {
                                }
                            }
                        }

                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("order_card_${order.orderId}")
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            order.orderNumber.ifBlank { order.orderId },
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            if (order.timestamp > 0L) FormatUtils.formatDateTime(order.timestamp) else "Recent",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(shape = CircleShape, color = statusBgColor) {
                                        Text(
                                            statusLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = statusColor,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Spacer(Modifier.height(10.dp))
                                Text(
                                    listOf(order.customerName, order.mobile)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" • "),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                if (order.address.isNotBlank()) {
                                    Text(
                                        order.address,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.height(6.dp))

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                if (order.deliveryType == "DELIVERY") Icons.Default.LocalShipping else Icons.Default.Store,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                if (order.deliveryType == "DELIVERY") s.delivery else s.selfPickup,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    }
                                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                                        Text(
                                            if (order.paymentMethod == "UPI") s.upi else s.cod,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                if (!order.parchhiImagePath.isNullOrBlank()) {
                                    Spacer(Modifier.height(10.dp))
                                    OutlinedButton(
                                        onClick = { viewPhotoPath = order.parchhiImagePath },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(s.viewParchhiPhoto)
                                    }
                                }

                                if (parsedItems.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            parsedItems.forEach { line ->
                                                Text("• $line", style = MaterialTheme.typography.bodySmall)
                                            }
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                "${s.grandTotal}: ${FormatUtils.currencyShort(order.totalAmount)}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                if (order.notes.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        "Note: ${order.notes}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }

                                if (order.status == "PENDING" || order.status == "PACKED") {
                                    Spacer(Modifier.height(12.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { onLoadIntoPos(order) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.PointOfSale, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(s.loadIntoPos, maxLines = 1)
                                        }
                                        Button(
                                            onClick = {
                                                val next = if (order.status == "PENDING") "PACKED" else "COMPLETED"
                                                onUpdateStatus(order.orderId, next)
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                if (order.status == "PENDING") s.markPacked else s.markCompleted,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    TextButton(
                                        onClick = { onUpdateStatus(order.orderId, "CANCELLED") },
                                        modifier = Modifier.align(Alignment.End)
                                    ) {
                                        Text(s.cancelOrder, color = semantic.danger)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    viewPhotoPath?.let { path ->
        val model: Any = if (
            path.startsWith("http://") ||
            path.startsWith("https://") ||
            path.startsWith("content://") ||
            path.startsWith("file://")
        ) path else File(path)

        Dialog(onDismissRequest = { viewPhotoPath = null }) {
            Surface(shape = RoundedCornerShape(22.dp), color = Color.Black) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = model,
                        contentDescription = s.viewParchhiPhoto,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(3f / 4f)
                    )
                    IconButton(
                        onClick = { viewPhotoPath = null },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .clip(CircleShape)
                            .background(Color(0x99000000))
                    ) {
                        Icon(Icons.Default.Close, contentDescription = s.close, tint = Color.White)
                    }
                }
            }
        }
    }
}
