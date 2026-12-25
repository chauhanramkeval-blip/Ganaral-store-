package com.example.ui.screens.shopkeeper

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.core.AppLang
import com.example.core.FormatUtils
import com.example.core.LocalStrings
import com.example.core.ShopSettings
import com.example.data.CartLine
import com.example.data.CustomerEntity
import com.example.data.ProductEntity
import com.example.ui.components.BarcodeScannerDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LooseWeightDialog
import com.example.ui.components.ProductThumbnail
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.GeneratedBill
import com.example.utils.EscPosPrinterHelper
import com.example.utils.PairedPrinter
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosScreen(
    products: List<ProductEntity>,
    customers: List<CustomerEntity>,
    cart: List<CartLine>,
    isGstBill: Boolean,
    discount: Double,
    paymentMode: String,
    selectedCustomer: CustomerEntity?,
    customerName: String,
    customerMobile: String,
    customerAddress: String,
    settings: ShopSettings,
    generatedBill: GeneratedBill?,
    onAddToCart: (ProductEntity, Double) -> Unit,
    onUpdateQty: (Long, Double) -> Unit,
    onClearCart: () -> Unit,
    onToggleGst: (Boolean) -> Unit,
    onDiscountChange: (Double) -> Unit,
    onPaymentModeChange: (String) -> Unit,
    onCustomerChange: (CustomerEntity?) -> Unit,
    onCustomerNameChange: (String) -> Unit,
    onCustomerMobileChange: (String) -> Unit,
    onCustomerAddressChange: (String) -> Unit,
    onClearCustomerDetails: () -> Unit,
    onBarcodeLookup: suspend (String) -> ProductEntity?,
    onGenerateBill: () -> Unit,
    onDismissBill: () -> Unit,
    onShareBillPdf: (GeneratedBill) -> Unit,
    onSavePrinter: (String, String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val s = LocalStrings.current
    val semantic = LocalSemanticColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ALL") }
    var showScanner by remember { mutableStateOf(false) }
    var weightDialogProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var showCartSheet by remember { mutableStateOf(false) }
    var showCustomerPicker by remember { mutableStateOf(false) }
    var showPrinterPicker by remember { mutableStateOf(false) }
    var pairedPrinters by remember { mutableStateOf<List<PairedPrinter>>(emptyList()) }
    var pendingPrintBill by remember { mutableStateOf<GeneratedBill?>(null) }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms.values.all { it }
        if (granted) {
            EscPosPrinterHelper.getPairedDevices(context).onSuccess { list ->
                pairedPrinters = list
                if (list.isEmpty()) {
                    onShowMessage("No paired Bluetooth printers found.")
                } else {
                    showPrinterPicker = true
                }
            }.onFailure { onShowMessage(it.message ?: "Bluetooth error") }
        } else {
            onShowMessage("Bluetooth permission is needed to print receipts.")
        }
    }

    fun requestBluetoothPrint(bill: GeneratedBill) {
        pendingPrintBill = bill
        val hasPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else true
        if (!hasPerm) {
            btPermissionLauncher.launch(
                arrayOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN)
            )
            return
        }
        if (settings.printerAddress.isNotBlank()) {
            scope.launch {
                val res = EscPosPrinterHelper.printReceipt(
                    context, settings.printerAddress, settings, bill.invoice, bill.items
                )
                res.onSuccess { onShowMessage("Printed to ${settings.printerName}!") }
                    .onFailure {
                        onShowMessage("Printer unavailable: ${it.message}")
                        EscPosPrinterHelper.getPairedDevices(context).onSuccess { list ->
                            pairedPrinters = list
                            if (list.isNotEmpty()) showPrinterPicker = true
                        }
                    }
            }
        } else {
            EscPosPrinterHelper.getPairedDevices(context).onSuccess { list ->
                pairedPrinters = list
                if (list.isEmpty()) onShowMessage("No paired Bluetooth printer found. Pair one in Android settings.")
                else showPrinterPicker = true
            }.onFailure { onShowMessage(it.message ?: "Bluetooth error") }
        }
    }

    val filteredProducts = remember(products, searchQuery, selectedCategory) {
        products.filter { p ->
            val catOk = selectedCategory == "ALL" || p.category == selectedCategory
            val q = searchQuery.trim().lowercase()
            val qOk = q.isBlank() ||
                p.nameEn.lowercase().contains(q) ||
                p.nameHi.lowercase().contains(q) ||
                p.itemCode.lowercase().contains(q) ||
                p.barcode.contains(q)
            catOk && qOk
        }
    }

    val subtotal = cart.sumOf { it.lineSubtotal }
    val gstAmt = if (isGstBill) cart.sumOf { it.lineGst } else 0.0
    val grandTotal = (subtotal + gstAmt - discount).coerceAtLeast(0.0)

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Search + Scan Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(s.searchProductHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).testTag("pos_search_input")
                )
                Surface(
                    onClick = { showScanner = true },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(56.dp).testTag("pos_scan_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.QrCodeScanner,
                            contentDescription = s.scanBarcode,
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            // Category Filter Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedCategory == "ALL",
                        onClick = { selectedCategory = "ALL" },
                        label = { Text(s.filterAll) }
                    )
                }
                items(FormatUtils.groceryCategories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(if (s.lang == AppLang.HI) FormatUtils.categoryLabelHi(cat) else cat) }
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // Product List
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = if (cart.isNotEmpty()) 110.dp else 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredProducts, key = { it.id }) { product ->
                    val inCartQty = cart.firstOrNull { it.product.id == product.id }?.quantity ?: 0.0
                    val isLoose = product.unit.equals("Kg", ignoreCase = true)
                    val displayName = if (s.lang == AppLang.HI) product.nameHi else product.nameEn
                    val secondaryName = if (s.lang == AppLang.HI) product.nameEn else product.nameHi
                    val isLow = product.currentStock <= product.minStockLevel

                    Card(
                        onClick = {
                            if (isLoose) weightDialogProduct = product else onAddToCart(product, 1.0)
                        },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (inCartQty > 0) 3.dp else 1.dp),
                        modifier = Modifier.fillMaxWidth().testTag("pos_product_${product.id}")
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
                                size = 48.dp,
                                cornerRadius = 12.dp,
                                iconSize = 22.dp,
                                contentDescription = displayName
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    secondaryName,
                                    style = MaterialTheme.typography.bodySmall,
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
                                        "${FormatUtils.currencyShort(product.sellingPrice)}/${product.unit}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isLow) semantic.dangerContainer else MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            s.stockLeft(FormatUtils.qtyWithUnit(product.currentStock, product.unit)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isLow) semantic.danger else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                    if (isLoose) {
                                        Icon(
                                            Icons.Default.Scale,
                                            contentDescription = "Loose weight",
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.width(8.dp))

                            if (inCartQty > 0 && !isLoose) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                ) {
                                    IconButton(onClick = { onUpdateQty(product.id, inCartQty - 1.0) }) {
                                        Icon(Icons.Default.Remove, contentDescription = "Decrease", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    }
                                    Text(
                                        text = if (inCartQty % 1.0 == 0.0) inCartQty.toInt().toString() else "%.1f".format(inCartQty),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(onClick = { onAddToCart(product, 1.0) }) {
                                        Icon(Icons.Default.Add, contentDescription = "Increase", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            } else {
                                Surface(
                                    shape = CircleShape,
                                    color = if (inCartQty > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (inCartQty > 0 && isLoose) FormatUtils.qtyWithUnit(inCartQty, "Kg") else if (isLoose) "Wt+" else "+",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (inCartQty > 0) Color.White else MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sticky Floating Cart Bar
        AnimatedVisibility(
            visible = cart.isNotEmpty(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Surface(
                onClick = { showCartSheet = true },
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth().testTag("pos_view_bill_bar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.ShoppingCart, contentDescription = null, tint = Color.White)
                        }
                        Column {
                            Text(
                                s.itemsCount(cart.size),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Text(
                                FormatUtils.currencyShort(grandTotal),
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Surface(shape = CircleShape, color = Color.White) {
                        Text(
                            s.currentBill,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }

    // Barcode Scanner Dialog
    if (showScanner) {
        BarcodeScannerDialog(
            continuousMode = false,
            onDismiss = { showScanner = false },
            onBarcodeDetected = { code ->
                scope.launch {
                    val found = onBarcodeLookup(code)
                    if (found == null) {
                        onShowMessage("${s.itemNotFound}: $code")
                    }
                }
            }
        )
    }

    // Loose Item Weight Dialog
    weightDialogProduct?.let { prod ->
        LooseWeightDialog(
            product = prod,
            onDismiss = { weightDialogProduct = null },
            onConfirm = { kg ->
                onAddToCart(prod, kg)
                weightDialogProduct = null
            }
        )
    }

    // Cart Checkout Modal Sheet
    if (showCartSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCartSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            var discountInput by remember { mutableStateOf(if (discount > 0) discount.toInt().toString() else "") }
            var showCustomerDetails by remember {
                mutableStateOf(
                    paymentMode == "UDHAR" ||
                        customerName.isNotBlank() ||
                        customerMobile.isNotBlank() ||
                        customerAddress.isNotBlank()
                )
            }
            val hasCustomerInfo = customerName.isNotBlank() ||
                customerMobile.isNotBlank() ||
                customerAddress.isNotBlank() ||
                selectedCustomer != null

            // Auto-expand customer details when Udhar is selected or a Khata customer is picked
            LaunchedEffect(paymentMode, selectedCustomer?.id) {
                if (paymentMode == "UDHAR" || selectedCustomer != null) {
                    showCustomerDetails = true
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(s.currentBill, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    TextButton(
                        onClick = {
                            discountInput = ""
                            onClearCart()
                            showCartSheet = false
                        },
                        modifier = Modifier.testTag("clear_cart_button")
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(s.clearCart)
                    }
                }

                if (cart.isEmpty()) {
                    EmptyStateCard(Icons.Default.ReceiptLong, s.emptyCartTitle, s.emptyCartDesc)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        cart.forEach { line ->
                            key(line.product.id) {
                                val nm = if (s.lang == AppLang.HI) line.product.nameHi else line.product.nameEn
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(nm, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "${FormatUtils.qtyWithUnit(line.quantity, line.product.unit)} × ${FormatUtils.currencyShort(line.product.sellingPrice)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        FormatUtils.currencyShort(line.lineSubtotal),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(onClick = { onUpdateQty(line.product.id, 0.0) }) {
                                        Icon(Icons.Default.Close, contentDescription = "Remove", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                    // Customer Details (Optional) - Collapsible section right above GST / Discount row
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(
                            1.dp,
                            if (showCustomerDetails || hasCustomerInfo) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable { showCustomerDetails = !showCustomerDetails }
                                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                                    .testTag("toggle_customer_details_header"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Person,
                                    contentDescription = null,
                                    tint = if (hasCustomerInfo) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        s.customerDetailsOptional,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!showCustomerDetails && hasCustomerInfo) {
                                        val summary = listOfNotNull(
                                            customerName.takeIf { it.isNotBlank() },
                                            customerMobile.takeIf { it.isNotBlank() }?.let { "+91 $it" }
                                        ).joinToString(" • ")
                                        if (summary.isNotBlank()) {
                                            Text(
                                                summary,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                TextButton(
                                    onClick = { showCustomerPicker = true },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("pick_from_khata_button")
                                ) {
                                    Icon(
                                        Icons.Default.AccountBalanceWallet,
                                        contentDescription = s.pickFromKhata,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        if (s.lang == AppLang.HI) "खाता" else "Khata",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                IconButton(
                                    onClick = { showCustomerDetails = !showCustomerDetails }
                                ) {
                                    Icon(
                                        if (showCustomerDetails) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = s.customerDetailsOptional
                                    )
                                }
                            }

                            AnimatedVisibility(visible = showCustomerDetails) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (selectedCustomer != null || hasCustomerInfo) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            if (selectedCustomer != null) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.primaryContainer
                                                ) {
                                                    Text(
                                                        "${s.khataLinkedLabel}: ${selectedCustomer.name}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            } else {
                                                Spacer(Modifier.width(1.dp))
                                            }
                                            TextButton(
                                                onClick = onClearCustomerDetails,
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                modifier = Modifier.testTag("clear_customer_details_button")
                                            ) {
                                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(2.dp))
                                                Text(s.clearCart, style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }

                                    OutlinedTextField(
                                        value = customerName,
                                        onValueChange = onCustomerNameChange,
                                        label = { Text(s.customerName) },
                                        placeholder = { Text(s.customerNameHint) },
                                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Words,
                                            imeAction = ImeAction.Next
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("pos_customer_name_input")
                                    )

                                    val mobileError = customerMobile.isNotEmpty() && customerMobile.length < 10
                                    OutlinedTextField(
                                        value = customerMobile,
                                        onValueChange = onCustomerMobileChange,
                                        label = { Text(s.mobileNumber) },
                                        placeholder = { Text(s.mobileHint10Digit) },
                                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                        prefix = { Text("+91 ") },
                                        supportingText = if (mobileError) {
                                            { Text(s.invalidMobileWarning) }
                                        } else null,
                                        isError = mobileError,
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Phone,
                                            imeAction = ImeAction.Next
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("pos_customer_mobile_input")
                                    )

                                    OutlinedTextField(
                                        value = customerAddress,
                                        onValueChange = onCustomerAddressChange,
                                        label = { Text(s.address) },
                                        placeholder = { Text(s.addressHint) },
                                        leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                        minLines = 1,
                                        maxLines = 2,
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Sentences,
                                            imeAction = ImeAction.Done
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("pos_customer_address_input")
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // GST Toggle + Discount
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Switch(checked = isGstBill, onCheckedChange = onToggleGst)
                            Text(if (isGstBill) s.gstBillToggle else s.nonGstBill, style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedTextField(
                            value = discountInput,
                            onValueChange = {
                                discountInput = it.filter { c -> c.isDigit() || c == '.' }
                                onDiscountChange(discountInput.toDoubleOrNull() ?: 0.0)
                            },
                            label = { Text(s.discount) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.width(130.dp)
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    // Payment Mode chips
                    Text(s.paymentMode, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("CASH" to s.cash, "UPI" to s.upi, "UDHAR" to s.udhar).forEach { (key, label) ->
                            FilterChip(
                                selected = paymentMode == key,
                                onClick = {
                                    onPaymentModeChange(key)
                                    if (key == "UDHAR") {
                                        showCustomerDetails = true
                                        if (selectedCustomer == null) showCustomerPicker = true
                                    }
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("pay_mode_$key")
                            )
                        }
                    }

                    if (paymentMode == "UDHAR") {
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = { showCustomerPicker = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(selectedCustomer?.name ?: s.selectCustomer)
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            SummaryRow(s.subtotal, FormatUtils.currencyShort(subtotal))
                            if (isGstBill) SummaryRow(s.gstLabel, FormatUtils.currencyShort(gstAmt))
                            if (discount > 0) SummaryRow(s.discount, "-${FormatUtils.currencyShort(discount)}")
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(s.grandTotal, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    FormatUtils.currencyShort(grandTotal),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            if (paymentMode == "UDHAR" && selectedCustomer == null) {
                                showCustomerDetails = true
                                showCustomerPicker = true
                                onGenerateBill()
                            } else {
                                discountInput = ""
                                showCartSheet = false
                                onGenerateBill()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("generate_bill_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Default.ReceiptLong, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("${s.completeBill} • ${FormatUtils.currencyShort(grandTotal)}", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }

    // Customer Picker from Khata
    if (showCustomerPicker) {
        Dialog(onDismissRequest = { showCustomerPicker = false }) {
            Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(s.pickFromKhata, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(12.dp))
                    if (customers.isEmpty()) {
                        Text(
                            s.noKhataCustomers,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 20.dp)
                        )
                    } else {
                        LazyColumn(modifier = Modifier.height((customers.size * 72).coerceIn(100, 280).dp)) {
                            items(customers, key = { it.id }) { cust ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            onCustomerChange(cust)
                                            showCustomerPicker = false
                                        }
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(cust.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (cust.mobile.isNotBlank()) {
                                            Text(cust.mobile, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        if (cust.address.isNotBlank()) {
                                            Text(
                                                cust.address,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Text(
                                        FormatUtils.currencyShort(cust.totalBalance),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (cust.totalBalance > 0) semantic.danger else semantic.success
                                    )
                                }
                            }
                        }
                    }
                    TextButton(onClick = { showCustomerPicker = false }, modifier = Modifier.align(Alignment.End)) {
                        Text(s.close)
                    }
                }
            }
        }
    }

    // Invoice Generated Success Dialog
    generatedBill?.let { bill ->
        Dialog(onDismissRequest = onDismissBill) {
            Surface(shape = RoundedCornerShape(26.dp), color = MaterialTheme.colorScheme.surface) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(CircleShape)
                            .background(semantic.successContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = semantic.success, modifier = Modifier.size(34.dp))
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(s.billSavedTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "${bill.invoice.invoiceNumber} • ${bill.invoice.paymentMode}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val billCustLine = listOfNotNull(
                        bill.invoice.customerName.trim().takeIf { it.isNotBlank() && !it.equals("Walk-in Customer", ignoreCase = true) },
                        bill.invoice.customerMobile.filter { it.isDigit() }.takeIf { it.isNotBlank() }?.let {
                            if (it.length == 10) "+91 $it" else it
                        }
                    ).joinToString(" • ")
                    if (billCustLine.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            billCustLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        FormatUtils.currencyShort(bill.invoice.grandTotal),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(18.dp))
                    Button(
                        onClick = { onShareBillPdf(bill) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF15803D)),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("share_pdf_whatsapp_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(s.sharePdfWhatsapp)
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { requestBluetoothPrint(bill) },
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("print_thermal_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(s.printThermal)
                    }
                    Spacer(Modifier.height(10.dp))
                    TextButton(onClick = onDismissBill, modifier = Modifier.fillMaxWidth()) {
                        Text(s.done)
                    }
                }
            }
        }
    }

    // Paired Bluetooth Printer Picker
    if (showPrinterPicker) {
        Dialog(onDismissRequest = { showPrinterPicker = false }) {
            Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(s.selectPrinter, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(12.dp))
                    pairedPrinters.forEach { printer ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onSavePrinter(printer.address, printer.name)
                                    showPrinterPicker = false
                                    pendingPrintBill?.let { b ->
                                        scope.launch {
                                            EscPosPrinterHelper.printReceipt(context, printer.address, settings, b.invoice, b.items)
                                                .onSuccess { onShowMessage("Printed to ${printer.name}!") }
                                                .onFailure { onShowMessage("Print failed: ${it.message}") }
                                        }
                                    }
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Print, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(printer.name, style = MaterialTheme.typography.titleSmall)
                                Text(printer.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}
