package com.example.ui.screens.customer

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.KiranaApp
import com.example.R
import com.example.core.AppLang
import com.example.core.FormatUtils
import com.example.core.LocalStrings
import com.example.core.authStringsFor
import com.example.data.UserEntity
import com.example.ui.components.BilingualTogglePill
import com.example.ui.components.ProductThumbnail
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.CustomerViewModel
import com.example.ui.viewmodel.MainViewModel
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerStoreScreen(
    viewModel: MainViewModel,
    currentUser: UserEntity?,
    showModeSwitcher: Boolean = false,
    snackbarHostState: SnackbarHostState,
    onLogout: () -> Unit,
    onExitToHome: () -> Unit
) {
    val s = LocalStrings.current
    val authS = authStringsFor(s.lang)
    val semantic = LocalSemanticColors.current
    val context = LocalContext.current
    val app = context.applicationContext as KiranaApp
    val customerViewModel: CustomerViewModel = viewModel(factory = CustomerViewModel.Factory(app))
    val orderState by customerViewModel.orderState.collectAsStateWithLifecycle()

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val cart by viewModel.customerCart.collectAsStateWithLifecycle()

    var selectedCategory by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }
    var showCheckoutSheet by remember { mutableStateOf(false) }
    var showParchhiSheet by remember { mutableStateOf(false) }
    var parchhiLocalPath by remember { mutableStateOf<String?>(null) }
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }
    var tempCameraFile by remember { mutableStateOf<File?>(null) }
    var showOrderSuccess by remember { mutableStateOf(false) }
    var lastOrderBanner by remember { mutableStateOf<String?>(null) }
    var showProfileDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = showModeSwitcher) { onExitToHome() }

    // Zero-permission Android Photo Picker for Parchhi image
    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            parchhiLocalPath = viewModel.copyParchhiToAppStorage(uri)
            showParchhiSheet = true
        }
    }

    // Camera capture launcher for Parchhi photo
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempCameraFile != null) {
            parchhiLocalPath = tempCameraFile!!.absolutePath
            showParchhiSheet = true
        }
    }

    fun launchCameraForParchhi() {
        val dir = File(context.filesDir, "parchhi").apply { mkdirs() }
        val file = File(dir, "parchhi_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        tempCameraFile = file
        tempCameraUri = uri
        cameraLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraForParchhi()
        } else {
            viewModel.emitMessage(s.cameraPermissionNeeded)
        }
    }

    val filteredProducts = remember(products, selectedCategory, searchQuery) {
        products.filter { p ->
            val catOk = selectedCategory == "ALL" || p.category == selectedCategory
            val q = searchQuery.trim().lowercase()
            val qOk = q.isBlank() || p.nameEn.lowercase().contains(q) || p.nameHi.lowercase().contains(q)
            catOk && qOk
        }
    }

    val bannerPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_customer_banner_1798173065336) else null
    val parchhiPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_parchhi_hint_1798173065835) else null
    val emptyCartPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_empty_cart_1798173065326) else null

    val cartTotal = cart.sumOf { it.lineSubtotal }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                title = {
                    Column {
                        Text(
                            if (s.lang == AppLang.HI) settings.shopNameHi else settings.shopName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(s.customerMode, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                },
                actions = {
                    BilingualTogglePill(
                        currentLang = settings.language,
                        onToggle = { viewModel.toggleLanguage() }
                    )
                    IconButton(onClick = { showProfileDialog = true }, modifier = Modifier.testTag("customer_profile_button")) {
                        Icon(Icons.Default.Person, contentDescription = authS.accountProfile, tint = MaterialTheme.colorScheme.primary)
                    }
                    if (showModeSwitcher) {
                        IconButton(onClick = onExitToHome, modifier = Modifier.testTag("customer_switch_role")) {
                            Icon(Icons.Default.SwapHoriz, contentDescription = s.switchRole, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(modifier = Modifier.fillMaxSize().widthIn(max = 720.dp)) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = if (cart.isNotEmpty()) 110.dp else 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Storefront Hero Banner
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 8f)
                                .clip(RoundedCornerShape(22.dp))
                        ) {
                            AsyncImage(
                                model = R.drawable.img_customer_banner_1798173065336,
                                contentDescription = "Fresh Indian groceries",
                                placeholder = bannerPreview,
                                error = bannerPreview,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color(0xD9053824), Color(0x880E7C52), Color(0x11000000))
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier.fillMaxSize().padding(18.dp),
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Text(s.storeBannerTitle, style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
                                Text(s.storeBannerSub, style = MaterialTheme.typography.bodySmall, color = Color(0xFFFEF3C7))
                            }
                        }
                    }

                    // Upload Parchhi (Handwritten List) Callout Card
                    item {
                        Card(
                            onClick = { showParchhiSheet = true },
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                            modifier = Modifier.fillMaxWidth().testTag("open_parchhi_card")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = R.drawable.img_parchhi_hint_1798173065835,
                                    contentDescription = "Handwritten grocery list",
                                    placeholder = parchhiPreview,
                                    error = parchhiPreview,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(66.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        s.uploadParchhi,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        s.uploadParchhiSub,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondary) {
                                    Icon(
                                        Icons.Default.UploadFile,
                                        contentDescription = s.uploadParchhi,
                                        tint = Color.White,
                                        modifier = Modifier.padding(10.dp).size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Search Bar
                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text(s.searchProductHint) },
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
                            modifier = Modifier.fillMaxWidth().testTag("customer_search_input")
                        )
                    }

                    // Category Filter Row
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    }

                    // Product Cards
                    items(filteredProducts, key = { it.id }) { p ->
                        val qty = cart.firstOrNull { it.product.id == p.id }?.quantity ?: 0.0
                        val name = if (s.lang == AppLang.HI) p.nameHi else p.nameEn
                        val step = if (p.unit.equals("Kg", true)) 0.5 else 1.0
                        val outOfStock = p.currentStock <= 0.0

                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ProductThumbnail(
                                    imageUri = p.imageUri,
                                    category = p.category,
                                    size = 48.dp,
                                    cornerRadius = 12.dp,
                                    iconSize = 22.dp,
                                    contentDescription = name
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${FormatUtils.currencyShort(p.sellingPrice)} / ${p.unit}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (outOfStock) {
                                    Text(s.outOfStock, style = MaterialTheme.typography.labelSmall, color = semantic.danger)
                                } else if (qty > 0) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer)
                                    ) {
                                        IconButton(onClick = { viewModel.updateCustomerCartQty(p.id, qty - step) }) {
                                            Icon(Icons.Default.Remove, contentDescription = "Less", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                        }
                                        Text(
                                            if (qty % 1.0 == 0.0) qty.toInt().toString() else "%.1f".format(qty),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        IconButton(onClick = { viewModel.addToCustomerCart(p, step) }) {
                                            Icon(Icons.Default.Add, contentDescription = "More", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                } else {
                                    Button(
                                        onClick = { viewModel.addToCustomerCart(p, step) },
                                        shape = CircleShape,
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                        modifier = Modifier.testTag("customer_add_${p.id}")
                                    ) {
                                        Text(s.add)
                                    }
                                }
                            }
                        }
                    }
                }

                // Floating Cart Bar
                AnimatedVisibility(
                    visible = cart.isNotEmpty(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(16.dp)
                ) {
                    Surface(
                        onClick = { showCheckoutSheet = true },
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primary,
                        shadowElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth().testTag("customer_cart_bar")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Default.ShoppingBag, contentDescription = null, tint = Color.White)
                                Column {
                                    Text(s.itemsCount(cart.size), style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f))
                                    Text(FormatUtils.currencyShort(cartTotal), style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                            Surface(shape = CircleShape, color = Color.White) {
                                Text(
                                    s.placeOrder,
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
        }
    }

    // Parchhi Photo Upload & Checkout Sheet
    if (showParchhiSheet || showCheckoutSheet) {
        val isParchhiMode = showParchhiSheet
        var custName by remember { mutableStateOf("") }
        var custMobile by remember { mutableStateOf("") }
        var custAddress by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        var deliveryType by remember { mutableStateOf("DELIVERY") }
        var paymentMethod by remember { mutableStateOf("COD") }

        ModalBottomSheet(
            onDismissRequest = {
                if (!orderState.isPlacingOrder) {
                    customerViewModel.clearFeedback()
                    showParchhiSheet = false
                    showCheckoutSheet = false
                }
            },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 30.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    if (isParchhiMode) s.uploadParchhi else s.yourCart,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                // Parchhi Photo Section
                if (isParchhiMode || parchhiLocalPath != null) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                                if (granted) launchCameraForParchhi()
                                else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            },
                            modifier = Modifier.weight(1f).testTag("parchhi_camera_button")
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.capturePhoto, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.weight(1f).testTag("parchhi_gallery_button")
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.chooseFromGallery, maxLines = 1)
                        }
                    }

                    parchhiLocalPath?.let { path ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 3f)
                                .clip(RoundedCornerShape(16.dp))
                        ) {
                            AsyncImage(
                                model = File(path),
                                contentDescription = "Selected Parchhi Photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            IconButton(
                                onClick = { parchhiLocalPath = null },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .clip(CircleShape)
                                    .background(Color(0x99000000))
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Remove", tint = Color.White)
                            }
                        }
                    }
                }

                // Cart Summary
                if (cart.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            cart.forEach { line ->
                                val nm = if (s.lang == AppLang.HI) line.product.nameHi else line.product.nameEn
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${FormatUtils.qtyWithUnit(line.quantity, line.product.unit)} × $nm", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    Text(FormatUtils.currencyShort(line.lineSubtotal), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(s.grandTotal, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(FormatUtils.currencyShort(cartTotal), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else if (!isParchhiMode) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        AsyncImage(
                            model = R.drawable.img_empty_cart_1798173065326,
                            contentDescription = "Empty cart",
                            placeholder = emptyCartPreview,
                            error = emptyCartPreview,
                            modifier = Modifier.size(120.dp)
                        )
                    }
                }

                OutlinedTextField(value = custName, onValueChange = { custName = it }, label = { Text(s.customerName) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("order_name_input"))
                OutlinedTextField(value = custMobile, onValueChange = { custMobile = it.filter { c -> c.isDigit() }.take(12) }, label = { Text(s.mobileNumber) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth().testTag("order_mobile_input"))

                // Delivery vs Self Pickup
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = deliveryType == "DELIVERY",
                        onClick = { deliveryType = "DELIVERY" },
                        leadingIcon = { Icon(Icons.Default.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(s.delivery) }
                    )
                    FilterChip(
                        selected = deliveryType == "PICKUP",
                        onClick = { deliveryType = "PICKUP" },
                        leadingIcon = { Icon(Icons.Default.Store, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(s.selfPickup) }
                    )
                }

                if (deliveryType == "DELIVERY") {
                    OutlinedTextField(value = custAddress, onValueChange = { custAddress = it }, label = { Text(s.address) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }

                // Payment Method
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = paymentMethod == "COD", onClick = { paymentMethod = "COD" }, label = { Text(s.cod) })
                    FilterChip(selected = paymentMethod == "UPI", onClick = { paymentMethod = "UPI" }, label = { Text(s.upi) })
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(s.orderNotes) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                orderState.errorMessage?.let { err ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = semantic.dangerContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("order_error_banner")
                    ) {
                        Text(
                            text = "Firebase Error: $err",
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.danger,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        customerViewModel.placeOrder(
                            customerUid = currentUser?.uid.orEmpty(),
                            customerEmail = currentUser?.email.orEmpty(),
                            customerName = custName,
                            mobile = custMobile,
                            address = custAddress,
                            deliveryType = deliveryType,
                            paymentMethod = paymentMethod,
                            cart = cart,
                            parchhiPath = parchhiLocalPath,
                            notes = notes,
                            onSuccess = { _, statusMsg ->
                                viewModel.clearCustomerCart()
                                viewModel.emitMessage(statusMsg)
                                lastOrderBanner = statusMsg
                                parchhiLocalPath = null
                                showParchhiSheet = false
                                showCheckoutSheet = false
                                showOrderSuccess = true
                            },
                            onError = { errMsg ->
                                viewModel.emitMessage("Order failed: $errMsg")
                            }
                        )
                    },
                    enabled = !orderState.isPlacingOrder &&
                        custName.isNotBlank() &&
                        (cart.isNotEmpty() || parchhiLocalPath != null || notes.isNotBlank()),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("submit_customer_order_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    if (orderState.isPlacingOrder) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            if (s.lang == AppLang.HI) "भेजा जा रहा है..." else "Sending to Firebase...",
                            style = MaterialTheme.typography.titleMedium
                        )
                    } else {
                        Text(s.placeOrder, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }

    if (showOrderSuccess) {
        Dialog(onDismissRequest = { showOrderSuccess = false }) {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
                Column(
                    modifier = Modifier.padding(24.dp),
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
                    Text(s.orderPlacedTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    lastOrderBanner?.let { statusMsg ->
                        Text(
                            text = statusMsg,
                            style = MaterialTheme.typography.labelLarge,
                            color = semantic.success,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("order_success_firebase_text")
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    Text(s.orderPlacedMsg, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            customerViewModel.clearFeedback()
                            showOrderSuccess = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(s.done)
                    }
                }
            }
        }
    }

    if (showProfileDialog) {
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            icon = {
                Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            },
            title = { Text(authS.accountProfile) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        currentUser?.fullName ?: "Customer",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    val contact = currentUser?.email?.takeIf { it.isNotBlank() }
                        ?: currentUser?.mobile?.takeIf { it.isNotBlank() }?.let { "${currentUser.countryCode} $it" }
                        .orEmpty()
                    if (contact.isNotBlank()) {
                        Text(
                            contact,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        if (showModeSwitcher) authS.roleShopkeeper else authS.roleCustomer,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (!currentUser?.email.isNullOrBlank()) {
                        Text(
                            if (currentUser.isEmailVerified) authS.emailVerifiedBadge else authS.emailNotVerifiedBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (currentUser.isEmailVerified) semantic.success else semantic.warning
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showProfileDialog = false
                        onLogout()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = semantic.danger),
                    modifier = Modifier.testTag("customer_logout_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(authS.logout)
                }
            },
            dismissButton = {
                TextButton(onClick = { showProfileDialog = false }) { Text(s.close) }
            }
        )
    }
}
