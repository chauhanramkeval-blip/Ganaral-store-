package com.example.ui.screens.shopkeeper

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AppLang
import com.example.core.FormatUtils
import com.example.core.LocalStrings
import com.example.data.ProductEntity
import com.example.ui.components.BarcodeScannerDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ProductCategoryIcon
import com.example.ui.theme.LocalSemanticColors

private enum class StockFilter { ALL, LOW_STOCK, EXPIRING }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryScreen(
    products: List<ProductEntity>,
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
            // Search + Import row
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
                    modifier = Modifier.weight(1f).testTag("stock_search_input")
                )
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
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { p ->
                        val isLow = p.currentStock <= p.minStockLevel
                        val daysLeft = FormatUtils.daysUntil(p.expiryDateMillis)
                        val isExpSoon = daysLeft != null && daysLeft <= 15
                        val name = if (s.lang == AppLang.HI) p.nameHi else p.nameEn

                        Card(
                            onClick = { editingProduct = p; showAddSheet = true },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.fillMaxWidth().testTag("stock_item_${p.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ProductCategoryIcon(p.category)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${p.itemCode} • ${p.barcode.ifBlank { "No barcode" }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            "MRP ${FormatUtils.currencyShort(p.sellingPrice)}/${p.unit}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            "CP ${FormatUtils.currencyShort(p.purchasePrice)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.height(5.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (isLow) semantic.dangerContainer else semantic.successContainer
                                        ) {
                                            Text(
                                                "${FormatUtils.qtyWithUnit(p.currentStock, p.unit)}${if (isLow) " !" else ""}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isLow) semantic.danger else semantic.success,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                        if (daysLeft != null) {
                                            Surface(
                                                shape = CircleShape,
                                                color = if (isExpSoon) semantic.warningContainer else MaterialTheme.colorScheme.surfaceVariant
                                            ) {
                                                Text(
                                                    when {
                                                        daysLeft < 0 -> s.expired
                                                        isExpSoon -> s.daysLeft(daysLeft)
                                                        else -> FormatUtils.formatDate(p.expiryDateMillis)
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isExpSoon) semantic.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    fontWeight = if (isExpSoon) FontWeight.Bold else FontWeight.Normal,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                Column {
                                    IconButton(onClick = { editingProduct = p; showAddSheet = true }) {
                                        Icon(Icons.Default.Edit, contentDescription = s.editProduct, modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(onClick = { confirmDelete = p }) {
                                        Icon(Icons.Default.Delete, contentDescription = s.deleteProduct, tint = semantic.danger, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductEditorSheet(
    initial: ProductEntity?,
    onDismiss: () -> Unit,
    onSave: (ProductEntity) -> Unit
) {
    val s = LocalStrings.current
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
    var showDatePicker by remember { mutableStateOf(false) }
    var showBarcodeScanner by remember { mutableStateOf(false) }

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
                modifier = Modifier.fillMaxWidth().testTag("product_name_en_input")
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
                        expiryDateMillis = expiryMillis
                    )
                    onSave(saved)
                },
                enabled = nameEn.isNotBlank() && (sellingPrice.toDoubleOrNull() ?: 0.0) > 0.0,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_product_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(s.save)
            }
        }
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
