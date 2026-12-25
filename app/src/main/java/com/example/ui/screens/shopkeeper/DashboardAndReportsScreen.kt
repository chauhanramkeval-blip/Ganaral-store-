package com.example.ui.screens.shopkeeper

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AppLang
import com.example.core.FormatUtils
import com.example.core.LocalStrings
import com.example.core.ShopSettings
import com.example.core.authStringsFor
import com.example.data.ProductEntity
import com.example.data.TopSellingSummary
import com.example.data.UserEntity
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.DashboardMetrics
import com.example.ui.viewmodel.ShopSubScreen
import com.example.ui.viewmodel.ShopkeeperTab

@Composable
fun ShopkeeperDashboardScreen(
    metrics: DashboardMetrics,
    lowStock: List<ProductEntity>,
    expiringSoon: List<ProductEntity>,
    onNavigateTab: (ShopkeeperTab) -> Unit,
    onOpenSubScreen: (ShopSubScreen) -> Unit
) {
    val s = LocalStrings.current
    val semantic = LocalSemanticColors.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Metrics Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary,
                                Color(0xFF09593B)
                            )
                        )
                    )
                    .padding(20.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                s.todaySales,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Text(
                                FormatUtils.currencyShort(metrics.todaySales),
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            onClick = { onNavigateTab(ShopkeeperTab.POS) },
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFD97706)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.PointOfSale, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Text(s.tabPos, color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MiniGlassStat(
                            label = s.netProfit,
                            value = FormatUtils.currencyShort(metrics.todayProfit),
                            modifier = Modifier.weight(1f)
                        )
                        MiniGlassStat(
                            label = s.monthlySales,
                            value = FormatUtils.currencyShort(metrics.monthlySales),
                            modifier = Modifier.weight(1f)
                        )
                        MiniGlassStat(
                            label = s.totalUdhar,
                            value = FormatUtils.currencyShort(metrics.totalUdhar),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Incoming Orders Callout
        if (metrics.pendingOrdersCount > 0) {
            item {
                Card(
                    onClick = { onNavigateTab(ShopkeeperTab.ORDERS) },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.secondary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = Color.White)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${metrics.pendingOrdersCount} ${s.pendingOrders}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                if (s.lang == AppLang.HI) "ग्राहक मोड से नए ऑर्डर आए हैं" else "Tap to review & pack customer orders",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                            )
                        }
                        Text(
                            s.viewAll,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Low Stock Alert Section (RED)
        item {
            SectionAlertCard(
                title = "${s.lowStockAlerts} (${lowStock.size})",
                icon = Icons.Default.WarningAmber,
                accentColor = semantic.danger,
                containerColor = semantic.dangerContainer,
                items = lowStock.take(4).map {
                    val nm = if (s.lang == AppLang.HI) it.nameHi else it.nameEn
                    nm to s.stockLeft(FormatUtils.qtyWithUnit(it.currentStock, it.unit))
                },
                emptyText = s.allGood,
                actionLabel = s.viewAll,
                onAction = { onNavigateTab(ShopkeeperTab.STOCK) }
            )
        }

        // Expiring Soon Alert Section (ORANGE)
        item {
            SectionAlertCard(
                title = "${s.expiringSoon} (${expiringSoon.size})",
                icon = Icons.Default.Timer,
                accentColor = semantic.warning,
                containerColor = semantic.warningContainer,
                items = expiringSoon.take(4).map {
                    val nm = if (s.lang == AppLang.HI) it.nameHi else it.nameEn
                    val d = FormatUtils.daysUntil(it.expiryDateMillis) ?: 0
                    nm to if (d < 0) s.expired else s.daysLeft(d)
                },
                emptyText = s.allGood,
                actionLabel = s.viewAll,
                onAction = { onNavigateTab(ShopkeeperTab.STOCK) }
            )
        }

        // Quick Tools Grid
        item {
            Text(s.quickTools, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickToolCard(
                    title = s.analytics,
                    icon = Icons.Default.Analytics,
                    tint = MaterialTheme.colorScheme.primary,
                    tag = "tool_analytics",
                    onClick = { onOpenSubScreen(ShopSubScreen.ANALYTICS) },
                    modifier = Modifier.weight(1f)
                )
                QuickToolCard(
                    title = s.excelReports,
                    icon = Icons.Default.TableChart,
                    tint = Color(0xFF15803D),
                    tag = "tool_excel",
                    onClick = { onOpenSubScreen(ShopSubScreen.EXCEL) },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickToolCard(
                    title = s.backupRestore,
                    icon = Icons.Default.Backup,
                    tint = semantic.info,
                    tag = "tool_backup",
                    onClick = { onOpenSubScreen(ShopSubScreen.BACKUP_SETTINGS) },
                    modifier = Modifier.weight(1f)
                )
                QuickToolCard(
                    title = s.storeSettings,
                    icon = Icons.Default.Settings,
                    tint = MaterialTheme.colorScheme.secondary,
                    tag = "tool_settings",
                    onClick = { onOpenSubScreen(ShopSubScreen.BACKUP_SETTINGS) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MiniGlassStat(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.14f),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private fun SectionAlertCard(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    containerColor: Color,
    items: List<Pair<String, String>>,
    emptyText: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
                    Text(title, style = MaterialTheme.typography.titleSmall, color = accentColor, fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = onAction) {
                    Text(actionLabel, color = accentColor, fontWeight = FontWeight.Bold)
                }
            }
            if (items.isEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                    Text(emptyText, style = MaterialTheme.typography.bodySmall, color = accentColor)
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items.forEach { (name, badge) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.78f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                name,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                badge,
                                style = MaterialTheme.typography.labelMedium,
                                color = accentColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickToolCard(
    title: String,
    icon: ImageVector,
    tint: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            }
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 2)
        }
    }
}

@Composable
fun AnalyticsSubScreen(
    metrics: DashboardMetrics,
    topSelling: List<TopSellingSummary>,
    onBack: () -> Unit
) {
    val s = LocalStrings.current
    val semantic = LocalSemanticColors.current
    BackHandler { onBack() }

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenTopBar(s.analytics, onBack)
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(s.todaySales, FormatUtils.currencyShort(metrics.todaySales), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    StatTile(s.netProfit, FormatUtils.currencyShort(metrics.todayProfit), semantic.success, Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(s.monthlySales, FormatUtils.currencyShort(metrics.monthlySales), semantic.info, Modifier.weight(1f))
                    StatTile(
                        "${s.monthlySales} ${s.netProfit}",
                        FormatUtils.currencyShort(metrics.monthlyProfit),
                        MaterialTheme.colorScheme.secondary,
                        Modifier.weight(1f)
                    )
                }
            }

            item {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.TrendingUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(s.topSellingItems, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
            }

            val maxRev = topSelling.maxOfOrNull { it.totalRevenue }?.coerceAtLeast(1.0) ?: 1.0
            items(topSelling, key = { it.productId }) { item ->
                val nm = if (s.lang == AppLang.HI) item.productNameHi else item.productNameEn
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(nm, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Spacer(Modifier.width(8.dp))
                            Text(FormatUtils.currencyShort(item.totalRevenue), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                s.soldQty(FormatUtils.qtyWithUnit(item.totalQty, item.unit)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "${s.profitMargin}: ${FormatUtils.currencyShort(item.totalProfit)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = semantic.success
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { (item.totalRevenue / maxRev).toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ExcelSubScreen(
    isBusy: Boolean,
    onExportXlsx: () -> Unit,
    onExportCsvTemplate: () -> Unit,
    onImportFile: (Uri) -> Unit,
    onBack: () -> Unit
) {
    val s = LocalStrings.current
    BackHandler { onBack() }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onImportFile(uri) }

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenTopBar(s.excelImportExport, onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (isBusy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Default.FileDownload, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(s.excelReports, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        if (s.lang == AppLang.HI)
                            "रोज़ की बिक्री, शुद्ध मुनाफा, मौजूदा स्टॉक और उधार खाता को 4 फॉर्मेटेड शीट्स (.xlsx) में Downloads फोल्डर में सेव करें।"
                        else
                            "Exports 4 formatted Excel sheets (Daily Sales, Net Profit, Current Stock, Khata Ledger) directly to your Downloads folder.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onExportXlsx,
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("export_xlsx_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.TableChart, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(s.exportXlsxBtn)
                    }
                    OutlinedButton(
                        onClick = onExportCsvTemplate,
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(s.exportCsvTemplate)
                    }
                }
            }

            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Default.FileUpload, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Text(s.importExcelCsv, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        if (s.lang == AppLang.HI)
                            "कॉलम क्रम: Code, Barcode, Name(EN), Name(HI), Category, Unit, PurchasePrice, SellingPrice, GST%, Stock, MinStock, Expiry(yyyy-MM-dd)"
                        else
                            "Column order: Code, Barcode, Name(EN), Name(HI), Category, Unit, PurchasePrice, SellingPrice, GST%, Stock, MinStock, Expiry(yyyy-MM-dd)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            importLauncher.launch(
                                arrayOf(
                                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                    "text/csv",
                                    "*/*"
                                )
                            )
                        },
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("import_excel_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.FileUpload, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(s.importFileBtn)
                    }
                }
            }
        }
    }
}

@Composable
fun BackupAndSettingsSubScreen(
    settings: ShopSettings,
    currentUser: UserEntity?,
    isBusy: Boolean,
    onSaveShopInfo: (String, String, String, String, String, Boolean) -> Unit,
    onUpdatePin: (String) -> Unit,
    onExportBackup: (Uri) -> Unit,
    onRestoreBackup: (Uri) -> Unit,
    onLogout: () -> Unit,
    onBack: () -> Unit
) {
    val s = LocalStrings.current
    val authS = authStringsFor(s.lang)
    val semantic = LocalSemanticColors.current
    BackHandler { onBack() }

    val saveBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) onExportBackup(uri) }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onRestoreBackup(uri) }

    var shopName by remember(settings.shopName) { mutableStateOf(settings.shopName) }
    var shopNameHi by remember(settings.shopNameHi) { mutableStateOf(settings.shopNameHi) }
    var shopPhone by remember(settings.shopPhone) { mutableStateOf(settings.shopPhone) }
    var shopAddress by remember(settings.shopAddress) { mutableStateOf(settings.shopAddress) }
    var gstin by remember(settings.gstin) { mutableStateOf(settings.gstin) }
    var defaultGst by remember(settings.defaultGstEnabled) { mutableStateOf(settings.defaultGstEnabled) }
    var pinInput by remember { mutableStateOf("") }
    var showLogoutConfirm by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        SubScreenTopBar(s.storeSettings, onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (isBusy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

            // Account Profile & Logout Card
            currentUser?.let { user ->
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(authS.accountProfile, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(user.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                val contactLine = user.email.ifBlank {
                                    if (user.mobile.isNotBlank()) "${user.countryCode} ${user.mobile}" else ""
                                }
                                val roleLabel = if (user.role == "SHOPKEEPER") authS.roleShopkeeper else authS.roleCustomer
                                Text(
                                    listOfNotNull(contactLine.takeIf { it.isNotBlank() }, roleLabel).joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (user.email.isNotBlank()) {
                                    Text(
                                        if (user.isEmailVerified) authS.emailVerifiedBadge else authS.emailNotVerifiedBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (user.isEmailVerified) semantic.success else semantic.warning
                                    )
                                }
                            }
                        }
                        Button(
                            onClick = { showLogoutConfirm = true },
                            colors = ButtonDefaults.buttonColors(containerColor = semantic.danger),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("shopkeeper_logout_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(authS.logout)
                        }
                    }
                }
            }

            if (showLogoutConfirm) {
                AlertDialog(
                    onDismissRequest = { showLogoutConfirm = false },
                    title = { Text(authS.logoutConfirmTitle) },
                    text = { Text(authS.logoutConfirmMsg) },
                    confirmButton = {
                        Button(
                            onClick = { showLogoutConfirm = false; onLogout() },
                            colors = ButtonDefaults.buttonColors(containerColor = semantic.danger)
                        ) { Text(authS.logout) }
                    },
                    dismissButton = {
                        TextButton(onClick = { showLogoutConfirm = false }) { Text(s.cancel) }
                    }
                )
            }

            // Backup & Restore Card
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(s.backupRestore, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Button(
                        onClick = { saveBackupLauncher.launch("KiranaPro_Backup_${FormatUtils.fileTimestamp()}.json") },
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(Icons.Default.CloudDownload, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(s.exportBackupJson)
                    }
                    OutlinedButton(
                        onClick = { restoreBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(s.restoreBackupJson)
                    }
                }
            }

            // Shop Details Card
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(s.shopDetails, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = shopName, onValueChange = { shopName = it }, label = { Text("${s.shopNameLabel} (EN)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = shopNameHi, onValueChange = { shopNameHi = it }, label = { Text("${s.shopNameLabel} (HI)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = shopPhone, onValueChange = { shopPhone = it }, label = { Text(s.mobileNumber) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = shopAddress, onValueChange = { shopAddress = it }, label = { Text(s.address) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = gstin, onValueChange = { gstin = it }, label = { Text(s.gstinLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(s.gstBillToggle, style = MaterialTheme.typography.bodyLarge)
                        Switch(checked = defaultGst, onCheckedChange = { defaultGst = it })
                    }
                    Button(
                        onClick = { onSaveShopInfo(shopName, shopNameHi, shopPhone, shopAddress, gstin, defaultGst) },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text(s.save) }
                }
            }

            // Change Admin PIN
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(s.changeAdminPin, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text(s.newPin) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onUpdatePin(pinInput); pinInput = "" },
                        enabled = pinInput.length == 4,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(s.updatePin) }
                    HorizontalDivider()
                    Text(
                        "${s.bluetoothPrinter}: ${settings.printerName.ifBlank { "Not paired yet (select when printing)" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall, color = color, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SubScreenTopBar(title: String, onBack: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}
