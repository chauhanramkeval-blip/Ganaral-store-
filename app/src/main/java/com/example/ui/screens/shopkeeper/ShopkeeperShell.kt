package com.example.ui.screens.shopkeeper

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.KiranaApp
import com.example.core.LocalStrings
import com.example.ui.components.BilingualTogglePill
import com.example.data.UserEntity
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.OrdersViewModel
import com.example.ui.viewmodel.ShopSubScreen
import com.example.ui.viewmodel.ShopkeeperTab
import com.example.ui.viewmodel.isCurrentUserOwner

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopkeeperShell(
    viewModel: MainViewModel,
    currentUser: UserEntity?,
    showModeSwitcher: Boolean = true,
    snackbarHostState: SnackbarHostState,
    onLogout: () -> Unit,
    onExitToHome: () -> Unit,
    onForceCustomerMode: () -> Unit = {}
) {
    // Route guard: redirect immediately back to Customer Mode if current Firebase user is not the owner
    LaunchedEffect(currentUser?.uid) {
        if (!isCurrentUserOwner()) {
            onForceCustomerMode()
        }
    }
    val s = LocalStrings.current
    val context = LocalContext.current
    val app = context.applicationContext as KiranaApp
    val ordersViewModel: OrdersViewModel = viewModel(factory = OrdersViewModel.Factory(app))
    val ordersState by ordersViewModel.uiState.collectAsStateWithLifecycle()
    val cloudPendingCount = ordersState.orders.count { it.status == "PENDING" }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val topSelling by viewModel.topSelling.collectAsStateWithLifecycle()
    val lowStock by viewModel.lowStockProducts.collectAsStateWithLifecycle()
    val expiringSoon by viewModel.expiringSoonProducts.collectAsStateWithLifecycle()
    val metrics by viewModel.metrics.collectAsStateWithLifecycle()
    val tab by viewModel.shopTab.collectAsStateWithLifecycle()
    val subScreen by viewModel.shopSubScreen.collectAsStateWithLifecycle()
    val cart by viewModel.posCart.collectAsStateWithLifecycle()
    val isGst by viewModel.posIsGst.collectAsStateWithLifecycle()
    val discount by viewModel.posDiscount.collectAsStateWithLifecycle()
    val paymentMode by viewModel.posPaymentMode.collectAsStateWithLifecycle()
    val selectedCustomer by viewModel.posCustomer.collectAsStateWithLifecycle()
    val customerName by viewModel.posCustomerName.collectAsStateWithLifecycle()
    val customerMobile by viewModel.posCustomerMobile.collectAsStateWithLifecycle()
    val customerAddress by viewModel.posCustomerAddress.collectAsStateWithLifecycle()
    val generatedBill by viewModel.lastGeneratedBill.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    BackHandler {
        when {
            subScreen != ShopSubScreen.NONE -> viewModel.openSubScreen(ShopSubScreen.NONE)
            tab != ShopkeeperTab.DASHBOARD -> viewModel.selectShopTab(ShopkeeperTab.DASHBOARD)
            else -> onExitToHome()
        }
    }

    val navItems = listOf(
        Triple(ShopkeeperTab.DASHBOARD, s.tabDashboard, Icons.Filled.Dashboard to Icons.Outlined.Dashboard),
        Triple(ShopkeeperTab.POS, s.tabPos, Icons.Filled.PointOfSale to Icons.Outlined.PointOfSale),
        Triple(ShopkeeperTab.STOCK, s.tabStock, Icons.Filled.Inventory2 to Icons.Outlined.Inventory2),
        Triple(ShopkeeperTab.KHATA, s.tabKhata, Icons.Filled.AccountBalanceWallet to Icons.Outlined.AccountBalanceWallet),
        Triple(ShopkeeperTab.ORDERS, s.tabOrders, Icons.Filled.ReceiptLong to Icons.Outlined.ReceiptLong)
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        val mainContent: @Composable () -> Unit = {
            when (subScreen) {
                ShopSubScreen.ANALYTICS -> AnalyticsSubScreen(
                    metrics = metrics,
                    topSelling = topSelling,
                    onBack = { viewModel.openSubScreen(ShopSubScreen.NONE) }
                )
                ShopSubScreen.EXCEL -> ExcelSubScreen(
                    isBusy = isBusy,
                    onExportXlsx = { viewModel.exportExcelReport() },
                    onExportCsvTemplate = { viewModel.exportCsvTemplate() },
                    onImportFile = { viewModel.importExcelOrCsv(it) },
                    onBack = { viewModel.openSubScreen(ShopSubScreen.NONE) }
                )
                ShopSubScreen.BACKUP_SETTINGS -> BackupAndSettingsSubScreen(
                    settings = settings,
                    currentUser = currentUser,
                    isBusy = isBusy,
                    onSaveShopInfo = { n, nh, ph, ad, g, dg ->
                        viewModel.saveShopSettings(n, nh, ph, ad, g, dg)
                    },
                    onUpdatePin = { viewModel.updateAdminPin(it) },
                    onExportBackup = { viewModel.exportJsonBackup(it) },
                    onRestoreBackup = { viewModel.restoreJsonBackup(it) },
                    onLogout = onLogout,
                    onBack = { viewModel.openSubScreen(ShopSubScreen.NONE) }
                )
                ShopSubScreen.NONE -> when (tab) {
                    ShopkeeperTab.DASHBOARD -> ShopkeeperDashboardScreen(
                        metrics = metrics,
                        lowStock = lowStock,
                        expiringSoon = expiringSoon,
                        onNavigateTab = { viewModel.selectShopTab(it) },
                        onOpenSubScreen = { viewModel.openSubScreen(it) }
                    )
                    ShopkeeperTab.POS -> PosScreen(
                        products = products,
                        customers = customers,
                        cart = cart,
                        isGstBill = isGst,
                        discount = discount,
                        paymentMode = paymentMode,
                        selectedCustomer = selectedCustomer,
                        customerName = customerName,
                        customerMobile = customerMobile,
                        customerAddress = customerAddress,
                        settings = settings,
                        generatedBill = generatedBill,
                        onAddToCart = { p, q -> viewModel.addToPosCart(p, q) },
                        onUpdateQty = { id, q -> viewModel.updatePosQty(id, q) },
                        onClearCart = { viewModel.clearPosCart() },
                        onToggleGst = { viewModel.setPosGst(it) },
                        onDiscountChange = { viewModel.setPosDiscount(it) },
                        onPaymentModeChange = { viewModel.setPosPaymentMode(it) },
                        onCustomerChange = { viewModel.setPosCustomer(it) },
                        onCustomerNameChange = { viewModel.setPosCustomerName(it) },
                        onCustomerMobileChange = { viewModel.setPosCustomerMobile(it) },
                        onCustomerAddressChange = { viewModel.setPosCustomerAddress(it) },
                        onClearCustomerDetails = { viewModel.clearPosCustomerDetails() },
                        onBarcodeLookup = { viewModel.lookupBarcodeAndAdd(it) },
                        onGenerateBill = { viewModel.generateBill() },
                        onDismissBill = { viewModel.dismissGeneratedBill() },
                        onShareBillPdf = { viewModel.shareBillPdf(it) },
                        onSavePrinter = { mac, name -> viewModel.saveSelectedPrinter(mac, name) },
                        onShowMessage = { viewModel.emitMessage(it) }
                    )
                    ShopkeeperTab.STOCK -> InventoryScreen(
                        products = products,
                        isGridView = settings.stockViewMode == "GRID",
                        onToggleViewMode = { viewModel.toggleStockViewMode() },
                        onSaveProduct = { viewModel.saveProduct(it) },
                        onDeleteProduct = { viewModel.deleteProduct(it) },
                        onImportExcel = { viewModel.importExcelOrCsv(it) }
                    )
                    ShopkeeperTab.KHATA -> KhataScreen(
                        customers = customers,
                        allTransactions = transactions,
                        settings = settings,
                        onAddCustomer = { n, m, a -> viewModel.saveCustomer(n, m, a) },
                        onRecordTransaction = { cid, t, amt, note -> viewModel.recordKhata(cid, t, amt, note) },
                        onShowMessage = { viewModel.emitMessage(it) }
                    )
                    ShopkeeperTab.ORDERS -> OrdersScreen(
                        uiState = ordersState,
                        onUpdateStatus = { orderId, status ->
                            ordersViewModel.updateOrderStatus(orderId, status) { err ->
                                viewModel.emitMessage("Update failed: $err")
                            }
                        },
                        onLoadIntoPos = { cloudOrder -> viewModel.loadOrderIntoPos(cloudOrder.toEntity()) },
                        onRetrySync = { ordersViewModel.startListening() }
                    )
                }
            }
        }

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                if (subScreen == ShopSubScreen.NONE) {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        title = {
                            Column {
                                Text(
                                    text = navItems.first { it.first == tab }.second,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = s.shopkeeperMode,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        actions = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.padding(end = 6.dp)
                            ) {
                                BilingualTogglePill(
                                    currentLang = settings.language,
                                    onToggle = { viewModel.toggleLanguage() }
                                )
                                if (showModeSwitcher) {
                                    IconButton(
                                        onClick = onExitToHome,
                                        modifier = Modifier.testTag("switch_role_button")
                                    ) {
                                        Icon(
                                            Icons.Default.SwapHoriz,
                                            contentDescription = s.switchRole,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    )
                }
            },
            bottomBar = {
                if (!useRail && subScreen == ShopSubScreen.NONE) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        navItems.forEach { (dest, label, icons) ->
                            val selected = tab == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectShopTab(dest) },
                                icon = {
                                    val iconVector = if (selected) icons.first else icons.second
                                    if (dest == ShopkeeperTab.ORDERS && cloudPendingCount > 0) {
                                        BadgedBox(badge = { Badge { Text("$cloudPendingCount") } }) {
                                            Icon(iconVector, contentDescription = label)
                                        }
                                    } else {
                                        Icon(iconVector, contentDescription = label)
                                    }
                                },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag("shop_tab_${dest.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && subScreen == ShopSubScreen.NONE) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        navItems.forEach { (dest, label, icons) ->
                            val selected = tab == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectShopTab(dest) },
                                icon = {
                                    val iconVector = if (selected) icons.first else icons.second
                                    if (dest == ShopkeeperTab.ORDERS && cloudPendingCount > 0) {
                                        BadgedBox(badge = { Badge { Text("$cloudPendingCount") } }) {
                                            Icon(iconVector, contentDescription = label)
                                        }
                                    } else {
                                        Icon(iconVector, contentDescription = label)
                                    }
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(modifier = Modifier.fillMaxWidth().widthIn(max = 860.dp)) {
                        mainContent()
                    }
                }
            }
        }
    }
}
