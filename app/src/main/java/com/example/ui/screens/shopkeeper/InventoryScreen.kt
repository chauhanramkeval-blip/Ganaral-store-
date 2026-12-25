package com.example.ui.screens.shopkeeper

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.AppLang
import com.example.core.FormatUtils
import com.example.core.LocalStrings
import com.example.data.ProductEntity
import com.example.ui.components.BarcodeScannerDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ProductThumbnail
import com.example.ui.theme.LocalSemanticColors
import com.example.utils.ProductImageHelper
import kotlinx.coroutines.launch
import java.io.File

private enum class StockFilter { ALL, LOW_STOCK, EXPIRING }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryScreen(
    products: List<ProductEntity>,
    isGridView: Boolean,
    onToggleViewMode: () -> Unit,
    onSaveProduct: (ProductEntity) -> Unit,
    onDeleteProduct: (ProductEntity) -> Unit,
    onImportExcel: (Uri) -> Unit
) {
    val s = LocalStrings.current
    val semantic = LocalSemanticColors.current

    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(StockFilter.ALL) }
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf<ProductEntity?>(null) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportExcel(uri)
    }

    val filtered = remember(products, query, filter) {
        products.filter { p ->
            val q = query.trim().lowercase()
            val matchQ = q.isBlank() ||
                p.nameEn.lowercase().contains(q) ||
                p.nameHi.lowercase().contains(q) ||
                p.itemCode.lowercase().contains(q) ||
                p.barcode.contains(q)
            val days = FormatUtils.daysUntil(p.expiryDateMillis)
            val matchF = when (filter) {
                StockFilter.ALL -> true
                StockFilter.LOW_STOCK -> p.currentStock <= p.minStockLevel
                StockFilter.EXPIRING -> days != null && days <= 15
            }
            matchQ && matchF
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Search + List/Grid Toggle + Import row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(s.searchProductHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("stock_search_input")
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    IconButton(
                        onClick = onToggleViewMode,
                        modifier = Modifier.testTag("stock_view_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isGridView) Icons.Default.ViewList else Icons.Default.GridView,
                            contentDescription = if (isGridView) s.switchToList else s.switchToGrid,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        importLauncher.launch(
                            arrayOf(
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                "text/csv",
                                "text/comma-separated-values",
                                "*/*"
                            )
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                    modifier = Modifier.testTag("stock_import_button")
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = s.importExcelCsv, modifier = Modifier.size(20.dp))
                }
            }

            // Filter Chips
            val lowCount = products.count { it.currentStock <= it.minStockLevel }
            val expCount = products.count {
                val d = FormatUtils.daysUntil(it.expiryDateMillis); d != null && d <= 15
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = filter == StockFilter.ALL,
                        onClick = { filter = StockFilter.ALL },
                        label = { Text("${s.filterAll} (${products.size})") }
                    )
                }
                item {
                    FilterChip(
                        selected = filter == StockFilter.LOW_STOCK,
                        onClick = { filter = StockFilter.LOW_STOCK },
                        leadingIcon = { Icon(Icons.Default.WarningAmber, contentDescription = null, tint = semantic.danger, modifier = Modifier.size(16.dp)) },
                        label = { Text("${s.filterLowStock} ($lowCount)") }
                    )
                }
                item {
                    FilterChip(
                        selected = filter == StockFilter.EXPIRING,
                        onClick = { filter = StockFilter.EXPIRING },
                        leadingIcon = { Icon(Icons.Default.Timer, contentDescription = null, tint = semantic.warning, modifier = Modifier.size(16.dp)) },
                        label = { Text("${s.filterExpiring} ($expCount)") }
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            if (filtered.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.Inventory2,
                    title = if (s.lang == AppLang.HI) "कोई सामान नहीं मिला" else "No matching items",
                    subtitle = if (s.lang == AppLang.HI) "+ बटन दबाकर नया सामान जोड़ें" else "Tap + to add a product or import Excel."
                )
            } else if (isGridView) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("stock_grid_view"),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    gridItems(filtered, key = { it.id }) { p ->
                        StockGridCard(
                            product = p,
                            onEdit = { editingProduct = p; showAddSheet = true },
                            onDelete = { confirmDelete = p }
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("stock_list_view"),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { p ->
                        StockListCard(
                            product = p,
                            onEdit = { editingProduct = p; showAddSheet = true },
                            onDelete = { confirmDelete = p }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { editingProduct = null; showAddSheet = true },
            containerColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag("add_product_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = s.addProduct)
        }
    }

    if (showAddSheet) {
        ProductEditorSheet(
            initial = editingProduct,
            onDismiss = { showAddSheet = false },
            onSave = {
                onSaveProduct(it)
                showAddSheet = false
            }
        )
    }

    confirmDelete?.let { prod ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text(s.deleteProduct) },
            text = { Text("${prod.nameEn}\n${s.deleteConfirm}") },
            confirmButton = {
                Button(onClick = {
                    onDeleteProduct(prod)
                    confirmDelete = null
                }) { Text(s.delete) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = null }) { Text(s.cancel) }
            }
        )
    }
}

@Composable
private fun StockListCard(
    product: ProductEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val s = LocalStrings.current
    val semantic = LocalSemanticColors.current
    val isLow = product.currentStock <= product.minStockLevel
    val daysLeft = FormatUtils.daysUntil(product.expiryDateMillis)
    val isExpSoon = daysLeft != null && daysLeft <= 15
    val name = if (s.lang == AppLang.HI) product.nameHi else product.nameEn

    Card(
        onClick = onEdit,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("stock_item_${product.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProductThumbnail(
                imageUri = product.imageUri,
                category = product.category,
                size = 52.dp,
                cornerRadius = 14.dp,
                iconSize = 24.dp,
                contentDescription = name
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${product.itemCode} • ${product.barcode.ifBlank { "No barcode" }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "MRP ${FormatUtils.currencyShort(product.sellingPrice)}/${product.unit}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "CP ${FormatUtils.currencyShort(product.purchasePrice)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(5.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StockBadge(
                        text = "${FormatUtils.qtyWithUnit(product.currentStock, product.unit)}${if (isLow) " !" else ""}",
                        containerColor = if (isLow) semantic.dangerContainer else semantic.successContainer,
                        contentColor = if (isLow) semantic.danger else semantic.success,
                        bold = true
                    )
                    if (daysLeft != null) {
                        StockBadge(
                            text = when {
                                daysLeft < 0 -> s.expired
                                isExpSoon -> s.daysLeft(daysLeft)
                                else -> FormatUtils.formatDate(product.expiryDateMillis)
                            },
                            containerColor = if (isExpSoon) semantic.warningContainer else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (isExpSoon) semantic.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                            bold = isExpSoon
                        )
                    }
                }
            }
            Column {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = s.editProduct, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = s.deleteProduct, tint = semantic.danger, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun StockGridCard(
    product: ProductEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val s = LocalStrings.current
    val semantic = LocalSemanticColors.current
    val isLow = product.currentStock <= product.minStockLevel
    val daysLeft = FormatUtils.daysUntil(product.expiryDateMillis)
    val isExpSoon = daysLeft != null && daysLeft <= 15
    val name = if (s.lang == AppLang.HI) product.nameHi else product.nameEn

    Card(
        onClick = onEdit,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("stock_grid_item_${product.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
            ProductThumbnail(
                imageUri = product.imageUri,
                category = product.category,
                size = null,
                cornerRadius = 14.dp,
                iconSize = 38.dp,
                contentDescription = name,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.1f)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "MRP ${FormatUtils.currencyShort(product.sellingPrice)}/${product.unit}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StockBadge(
                    text = "${FormatUtils.qtyWithUnit(product.currentStock, product.unit)}${if (isLow) " !" else ""}",
                    containerColor = if (isLow) semantic.dangerContainer else semantic.successContainer,
                    contentColor = if (isLow) semantic.danger else semantic.success,
                    bold = true
                )
            }
            if (daysLeft != null) {
                Spacer(Modifier.height(4.dp))
                StockBadge(
                    text = when {
                        daysLeft < 0 -> s.expired
                        isExpSoon -> s.daysLeft(daysLeft)
                        else -> FormatUtils.formatDate(product.expiryDateMillis)
                    },
                    containerColor = if (isExpSoon) semantic.warningContainer else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (isExpSoon) semantic.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                    bold = isExpSoon
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("stock_grid_edit_${product.id}")
                ) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = s.editProduct,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("stock_grid_delete_${product.id}")
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = s.deleteProduct,
                        tint = semantic.danger,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StockBadge(
    text: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    bold: Boolean
) {
    Surface(
        shape = CircleShape,
        color = containerColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductEditorSheet(
    initial: ProductEntity?,
    onDismiss: () -> Unit,
    onSave: (ProductEntity) -> Unit
) {
    val s = LocalStrings.current
    val semantic = LocalSemanticColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var itemCode by remember { mutableStateOf(initial?.itemCode ?: "KP${(100..999).random()}") }
    var barcode by remember { mutableStateOf(initial?.barcode ?: "") }
    var nameEn by remember { mutableStateOf(initial?.nameEn ?: "") }
    var nameHi by remember { mutableStateOf(initial?.nameHi ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: FormatUtils.groceryCategories.first()) }
    var unit by remember { mutableStateOf(initial?.unit ?: "Pcs") }
    var purchasePrice by remember { mutableStateOf(initial?.purchasePrice?.toString() ?: "") }
    var sellingPrice by remember { mutableStateOf(initial?.sellingPrice?.toString() ?: "") }
    var gstPercent by remember { mutableStateOf(initial?.gstPercent?.toString() ?: "5") }
    var stock by remember { mutableStateOf(initial?.currentStock?.toString() ?: "") }
    var minStock by remember { mutableStateOf(initial?.minStockLevel?.toString() ?: "5") }
    var expiryMillis by remember { mutableStateOf(initial?.expiryDateMillis) }
    var imageUri by rememberSaveable { mutableStateOf(initial?.imageUri) }
    var imageError by remember { mutableStateOf<String?>(null) }
    var isSavingImage by remember { mutableStateOf(false) }
    var showImageSourceDialog by remember { mutableStateOf(false) }
    var pendingCameraFilePath by rememberSaveable { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showBarcodeScanner by remember { mutableStateOf(false) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            imageError = null
            isSavingImage = true
            scope.launch {
                val savedPath = ProductImageHelper.saveFromUri(context, uri)
                if (savedPath != null) {
                    imageUri = savedPath
                } else {
                    imageError = s.imageSaveFailed
                }
                isSavingImage = false
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val filePath = pendingCameraFilePath
        pendingCameraFilePath = null
        if (success && !filePath.isNullOrBlank()) {
            imageError = null
            isSavingImage = true
            scope.launch {
                val savedPath = ProductImageHelper.saveFromCameraFile(context, File(filePath))
                if (savedPath != null) {
                    imageUri = savedPath
                } else {
                    imageError = s.imageSaveFailed
                }
                isSavingImage = false
            }
        } else if (!filePath.isNullOrBlank()) {
            runCatching { File(filePath).delete() }
        }
    }

    fun launchCameraCapture() {
        try {
            val (file, uri) = ProductImageHelper.createTempCameraUri(context)
            pendingCameraFilePath = file.absolutePath
            cameraLauncher.launch(uri)
        } catch (_: Exception) {
            imageError = s.imageSaveFailed
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            imageError = s.cameraPermissionNeeded
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                if (initial == null) s.addProduct else s.editProduct,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            // Product Image Picker Box
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(enabled = !isSavingImage) { showImageSourceDialog = true }
                    .testTag("product_image_picker")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        ProductThumbnail(
                            imageUri = imageUri,
                            category = category,
                            size = 84.dp,
                            cornerRadius = 16.dp,
                            iconSize = 36.dp,
                            contentDescription = s.productImage,
                            modifier = Modifier.border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(16.dp)
                            )
                        )
                        if (isSavingImage) {
                            Box(
                                modifier = Modifier
                                    .size(84.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                shadowElevation = 2.dp,
                                modifier = Modifier.padding(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddAPhoto,
                                    contentDescription = s.addProductPhoto,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier
                                        .padding(6.dp)
                                        .size(16.dp)
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (imageUri.isNullOrBlank()) s.addProductPhoto else s.changePhoto,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${s.pickFromGallery} / ${s.takePhoto}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!imageUri.isNullOrBlank()) {
                            TextButton(
                                onClick = {
                                    imageUri = null
                                    imageError = null
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("remove_product_image_button")
                            ) {
                                Icon(
                                    Icons.Default.DeleteOutline,
                                    contentDescription = null,
                                    tint = semantic.danger,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = s.removeImage,
                                    color = semantic.danger,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }

            imageError?.let { msg ->
                Text(
                    text = msg,
                    color = semantic.danger,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = itemCode,
                    onValueChange = { itemCode = it },
                    label = { Text(s.itemCode) },
                    singleLine = true,
                    modifier = Modifier.weight(0.45f)
                )
                OutlinedTextField(
                    value = barcode,
                    onValueChange = { barcode = it },
                    label = { Text(s.barcode) },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = { showBarcodeScanner = true }) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = s.scanBarcode)
                        }
                    },
                    modifier = Modifier.weight(0.55f)
                )
            }

            OutlinedTextField(
                value = nameEn,
                onValueChange = { nameEn = it },
                label = { Text(s.nameEn) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_name_en_input")
            )
            OutlinedTextField(
                value = nameHi,
                onValueChange = { nameHi = it },
                label = { Text(s.nameHi) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text(s.category, style = MaterialTheme.typography.labelMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(FormatUtils.groceryCategories) { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(if (s.lang == AppLang.HI) FormatUtils.categoryLabelHi(cat) else cat) }
                    )
                }
            }

            Text(s.unit, style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FormatUtils.units.forEach { u ->
                    FilterChip(selected = unit == u, onClick = { unit = u }, label = { Text(u) })
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = purchasePrice,
                    onValueChange = { purchasePrice = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text(s.purchasePrice) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = sellingPrice,
                    onValueChange = { sellingPrice = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text(s.sellingPrice) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = stock,
                    onValueChange = { stock = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text(s.currentStock) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = minStock,
                    onValueChange = { minStock = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text(s.minStockLevel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = gstPercent,
                    onValueChange = { gstPercent = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text(s.gstPercent) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(0.75f)
                )
            }

            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("${s.expiryDate}: ${FormatUtils.formatDate(expiryMillis)}")
            }

            Spacer(Modifier.height(6.dp))
            Button(
                onClick = {
                    val saved = ProductEntity(
                        id = initial?.id ?: 0L,
                        itemCode = itemCode.trim().ifBlank { "KP00" },
                        barcode = barcode.trim(),
                        nameEn = nameEn.trim(),
                        nameHi = nameHi.trim().ifBlank { nameEn.trim() },
                        category = category,
                        unit = unit,
                        purchasePrice = purchasePrice.toDoubleOrNull() ?: 0.0,
                        sellingPrice = sellingPrice.toDoubleOrNull() ?: 0.0,
                        gstPercent = gstPercent.toDoubleOrNull() ?: 0.0,
                        currentStock = stock.toDoubleOrNull() ?: 0.0,
                        minStockLevel = minStock.toDoubleOrNull() ?: 5.0,
                        expiryDateMillis = expiryMillis,
                        updatedAt = System.currentTimeMillis(),
                        imageUri = imageUri?.takeIf { it.isNotBlank() }
                    )
                    onSave(saved)
                },
                enabled = !isSavingImage && nameEn.isNotBlank() && (sellingPrice.toDoubleOrNull() ?: 0.0) > 0.0,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_product_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(s.save)
            }
        }
    }

    if (showImageSourceDialog) {
        AlertDialog(
            onDismissRequest = { showImageSourceDialog = false },
            title = { Text(s.chooseImageSource) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            showImageSourceDialog = false
                            galleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("pick_image_gallery_button")
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                        Spacer(Modifier.width(10.dp))
                        Text(s.pickFromGallery)
                    }
                    Button(
                        onClick = {
                            showImageSourceDialog = false
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) {
                                launchCameraCapture()
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("pick_image_camera_button")
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null)
                        Spacer(Modifier.width(10.dp))
                        Text(s.takePhoto)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showImageSourceDialog = false }) { Text(s.cancel) }
            }
        )
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = expiryMillis ?: System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    expiryMillis = state.selectedDateMillis
                    showDatePicker = false
                }) { Text(s.save) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(s.cancel) }
            }
        ) {
            DatePicker(state = state)
        }
    }

    if (showBarcodeScanner) {
        BarcodeScannerDialog(
            continuousMode = false,
            onDismiss = { showBarcodeScanner = false },
            onBarcodeDetected = { barcode = it }
        )
    }
}
