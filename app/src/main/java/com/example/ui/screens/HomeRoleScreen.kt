package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AppLang
import com.example.core.FormatUtils
import com.example.core.LocalStrings
import com.example.core.ShopSettings
import com.example.ui.components.BilingualTogglePill
import com.example.ui.components.PinGateDialog
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.DashboardMetrics

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeRoleScreen(
    settings: ShopSettings,
    metrics: DashboardMetrics,
    onToggleLanguage: () -> Unit,
    onVerifyPin: (String) -> Boolean,
    onEnterShopkeeper: () -> Unit,
    onEnterCustomer: () -> Unit
) {
    val s = LocalStrings.current
    val semantic = LocalSemanticColors.current
    var showPinDialog by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { visible = true }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_store_hero_1798173064828)
    } else null

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 620.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                // Top Brand Header + Bilingual Switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Storefront,
                                contentDescription = s.appName,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column {
                            Text(
                                text = s.appName,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (s.lang == AppLang.HI) settings.shopNameHi else settings.shopName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    BilingualTogglePill(
                        currentLang = settings.language,
                        onToggle = onToggleLanguage
                    )
                }

                Spacer(Modifier.height(18.dp))

                // Editorial Hero Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    AsyncImage(
                        model = R.drawable.img_store_hero_1798173064828,
                        contentDescription = "General store shelves with spices and lentils",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xE6053824),
                                        Color(0xA60E7C52),
                                        Color(0x22000000)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFD97706)
                        ) {
                            Text(
                                text = if (s.lang == AppLang.HI) "ऑफलाइन • तेज़ • सुरक्षित" else "OFFLINE • FAST • GST READY",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Column {
                            Text(
                                text = s.tagline,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${s.todaySales}: ${FormatUtils.currencyShort(metrics.todaySales)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFFFEF3C7)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Live Store Pulse Chips
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (metrics.pendingOrdersCount > 0) {
                        PulseChip(
                            icon = Icons.Default.ReceiptLong,
                            label = "${metrics.pendingOrdersCount} ${s.pendingOrders}",
                            container = MaterialTheme.colorScheme.primaryContainer,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (metrics.lowStockCount > 0) {
                        PulseChip(
                            icon = Icons.Default.WarningAmber,
                            label = "${metrics.lowStockCount} ${s.filterLowStock}",
                            container = semantic.dangerContainer,
                            tint = semantic.danger
                        )
                    }
                    if (metrics.expiringSoonCount > 0) {
                        PulseChip(
                            icon = Icons.Default.Timer,
                            label = "${metrics.expiringSoonCount} ${s.filterExpiring}",
                            container = semantic.warningContainer,
                            tint = semantic.warning
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))

                // Role Cards
                AnimatedVisibility(
                    visible = visible,
                    enter = fadeIn() + slideInVertically { it / 4 }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        RoleSelectionCard(
                            title = s.shopkeeperMode,
                            subtitle = s.shopkeeperSub,
                            badge = s.pinProtected,
                            icon = Icons.Default.PointOfSale,
                            badgeIcon = Icons.Default.Lock,
                            accentBg = MaterialTheme.colorScheme.primary,
                            cardContainer = MaterialTheme.colorScheme.surface,
                            tag = "shopkeeper_mode_card",
                            onClick = { showPinDialog = true }
                        )

                        RoleSelectionCard(
                            title = s.customerMode,
                            subtitle = s.customerSub,
                            badge = if (s.lang == AppLang.HI) "पर्ची फोटो + कार्ट" else "Storefront & Parchhi",
                            icon = Icons.Default.ShoppingBag,
                            badgeIcon = null,
                            accentBg = MaterialTheme.colorScheme.secondary,
                            cardContainer = MaterialTheme.colorScheme.surface,
                            tag = "customer_mode_card",
                            onClick = onEnterCustomer
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))
                Text(
                    text = if (s.lang == AppLang.HI)
                        "सारा डेटा आपके फोन में ऑफलाइन सुरक्षित रहता है (Room Database)"
                    else
                        "All bills, stock & Khata stay offline safely on your device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (showPinDialog) {
        PinGateDialog(
            onDismiss = { showPinDialog = false },
            onVerify = onVerifyPin,
            onSuccess = {
                showPinDialog = false
                onEnterShopkeeper()
            }
        )
    }
}

@Composable
private fun PulseChip(
    icon: ImageVector,
    label: String,
    container: Color,
    tint: Color
) {
    Surface(shape = CircleShape, color = container) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = tint,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun RoleSelectionCard(
    title: String,
    subtitle: String,
    badge: String,
    icon: ImageVector,
    badgeIcon: ImageVector?,
    accentBg: Color,
    cardContainer: Color,
    tag: String,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = cardContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(accentBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Surface(
                    shape = CircleShape,
                    color = accentBg.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (badgeIcon != null) {
                            Icon(badgeIcon, contentDescription = null, tint = accentBg, modifier = Modifier.size(12.dp))
                        }
                        Text(
                            badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = accentBg,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
