package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.KiranaApp
import com.example.core.AppLang
import com.example.core.FormatUtils
import com.example.core.PreferencesManager
import com.example.core.ShopSettings
import com.example.data.CartLine
import com.example.data.CustomerEntity
import com.example.data.CustomerOrderEntity
import com.example.data.KhataTransactionEntity
import com.example.data.KiranaRepository
import com.example.data.ProductEntity
import com.example.data.SaleInvoiceEntity
import com.example.data.SaleLineItemEntity
import com.example.data.TopSellingSummary
import com.example.utils.BackupHelper
import com.example.utils.ExcelHelper
import com.example.utils.PdfInvoiceHelper
import com.example.utils.ProductImageHelper
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.io.File
import java.util.Calendar

enum class AppMode { ROLE_HOME, SHOPKEEPER, CUSTOMER }
enum class ShopkeeperTab { DASHBOARD, POS, STOCK, KHATA, ORDERS }
enum class ShopSubScreen { NONE, ANALYTICS, EXCEL, BACKUP_SETTINGS }

data class DashboardMetrics(
    val todaySales: Double = 0.0,
    val todayProfit: Double = 0.0,
    val monthlySales: Double = 0.0,
    val monthlyProfit: Double = 0.0,
    val totalUdhar: Double = 0.0,
    val lowStockCount: Int = 0,
    val expiringSoonCount: Int = 0,
    val pendingOrdersCount: Int = 0
)

data class GeneratedBill(
    val invoice: SaleInvoiceEntity,
    val items: List<SaleLineItemEntity>
)

class MainViewModel(
    application: Application,
    val repository: KiranaRepository,
    val preferences: PreferencesManager
) : AndroidViewModel(application) {

    val settings: StateFlow<ShopSettings> = preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ShopSettings())

    val products: StateFlow<List<ProductEntity>> = repository.products
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customers: StateFlow<List<CustomerEntity>> = repository.customers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<KhataTransactionEntity>> = repository.allTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val invoices: StateFlow<List<SaleInvoiceEntity>> = repository.invoices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val topSelling: StateFlow<List<TopSellingSummary>> = repository.topSelling
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val orders: StateFlow<List<CustomerOrderEntity>> = repository.orders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lowStockProducts: StateFlow<List<ProductEntity>> = products.combine(settings) { list, _ ->
        list.filter { it.currentStock <= it.minStockLevel }
            .sortedBy { it.currentStock - it.minStockLevel }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val expiringSoonProducts: StateFlow<List<ProductEntity>> = products.combine(settings) { list, _ ->
        list.filter { p ->
            val days = FormatUtils.daysUntil(p.expiryDateMillis)
            days != null && days <= 15
        }.sortedBy { it.expiryDateMillis ?: Long.MAX_VALUE }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val metrics: StateFlow<DashboardMetrics> = combine(
        invoices,
        customers,
        lowStockProducts,
        expiringSoonProducts,
        orders
    ) { invList, custList, lowList, expList, ordList ->
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance()
        val curMonth = cal.get(Calendar.MONTH)
        val curYear = cal.get(Calendar.YEAR)

        var todaySales = 0.0
        var todayProfit = 0.0
        var monthSales = 0.0
        var monthProfit = 0.0

        for (inv in invList) {
            val profit = inv.grandTotal - inv.gstAmount - inv.totalCost
            if (FormatUtils.isSameDay(inv.timestamp, now)) {
                todaySales += inv.grandTotal
                todayProfit += profit
            }
            cal.timeInMillis = inv.timestamp
            if (cal.get(Calendar.MONTH) == curMonth && cal.get(Calendar.YEAR) == curYear) {
                monthSales += inv.grandTotal
                monthProfit += profit
            }
        }
        DashboardMetrics(
            todaySales = todaySales,
            todayProfit = todayProfit,
            monthlySales = monthSales,
            monthlyProfit = monthProfit,
            totalUdhar = custList.sumOf { it.totalBalance.coerceAtLeast(0.0) },
            lowStockCount = lowList.size,
            expiringSoonCount = expList.size,
            pendingOrdersCount = ordList.count { it.status == "PENDING" }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardMetrics())

    // Navigation State
    private val _appMode = MutableStateFlow(AppMode.ROLE_HOME)
    val appMode: StateFlow<AppMode> = _appMode.asStateFlow()

    private val _shopTab = MutableStateFlow(ShopkeeperTab.DASHBOARD)
    val shopTab: StateFlow<ShopkeeperTab> = _shopTab.asStateFlow()

    private val _shopSubScreen = MutableStateFlow(ShopSubScreen.NONE)
    val shopSubScreen: StateFlow<ShopSubScreen> = _shopSubScreen.asStateFlow()

    // POS Cart State
    private val _posCart = MutableStateFlow<List<CartLine>>(emptyList())
    val posCart: StateFlow<List<CartLine>> = _posCart.asStateFlow()

    private val _posIsGst = MutableStateFlow(true)
    val posIsGst: StateFlow<Boolean> = _posIsGst.asStateFlow()

    private val _posDiscount = MutableStateFlow(0.0)
    val posDiscount: StateFlow<Double> = _posDiscount.asStateFlow()

    private val _posPaymentMode = MutableStateFlow("CASH")
    val posPaymentMode: StateFlow<String> = _posPaymentMode.asStateFlow()

    private val _posCustomer = MutableStateFlow<CustomerEntity?>(null)
    val posCustomer: StateFlow<CustomerEntity?> = _posCustomer.asStateFlow()

    private val _posCustomerName = MutableStateFlow("")
    val posCustomerName: StateFlow<String> = _posCustomerName.asStateFlow()

    private val _posCustomerMobile = MutableStateFlow("")
    val posCustomerMobile: StateFlow<String> = _posCustomerMobile.asStateFlow()

    private val _posCustomerAddress = MutableStateFlow("")
    val posCustomerAddress: StateFlow<String> = _posCustomerAddress.asStateFlow()

    private val _lastGeneratedBill = MutableStateFlow<GeneratedBill?>(null)
    val lastGeneratedBill: StateFlow<GeneratedBill?> = _lastGeneratedBill.asStateFlow()

    // Customer Storefront Cart
    private val _customerCart = MutableStateFlow<List<CartLine>>(emptyList())
    val customerCart: StateFlow<List<CartLine>> = _customerCart.asStateFlow()

    // Loading / Feedback events
    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    // Navigation helpers
    fun setMode(mode: AppMode, allowOwnerModes: Boolean = isCurrentUserOwner()) {
        val safeMode = if (!allowOwnerModes && mode != AppMode.CUSTOMER) AppMode.CUSTOMER else mode
        _appMode.value = safeMode
        if (safeMode == AppMode.SHOPKEEPER) {
            _posIsGst.value = settings.value.defaultGstEnabled
            _shopSubScreen.value = ShopSubScreen.NONE
        }
    }

    fun selectShopTab(tab: ShopkeeperTab) {
        _shopTab.value = tab
        _shopSubScreen.value = ShopSubScreen.NONE
    }

    fun openSubScreen(sub: ShopSubScreen) {
        _shopSubScreen.value = sub
    }

    fun toggleLanguage() {
        val next = if (settings.value.language == AppLang.EN) AppLang.HI else AppLang.EN
        viewModelScope.launch { preferences.setLanguage(next) }
    }

    fun toggleStockViewMode() {
        val next = if (settings.value.stockViewMode == "GRID") "LIST" else "GRID"
        viewModelScope.launch { preferences.setStockViewMode(next) }
    }

    fun verifyAdminPin(entered: String): Boolean =
        preferences.verifyPin(entered, settings.value.adminPinHash)

    fun updateAdminPin(newPin: String) {
        if (newPin.length == 4 && newPin.all { it.isDigit() }) {
            viewModelScope.launch {
                preferences.updatePin(newPin)
                emitMessage(if (isHindi()) "एडमिन पिन अपडेट हो गया" else "Admin PIN updated successfully")
            }
        }
    }

    fun saveShopSettings(
        name: String,
        nameHi: String,
        phone: String,
        address: String,
        gstin: String,
        defaultGst: Boolean
    ) {
        viewModelScope.launch {
            preferences.updateShopInfo(name, nameHi, phone, address, gstin, defaultGst)
            _posIsGst.value = defaultGst
            emitMessage(if (isHindi()) "दुकान की जानकारी सेव हो गई" else "Shop details saved")
        }
    }

    fun saveSelectedPrinter(mac: String, name: String) {
        viewModelScope.launch {
            preferences.savePrinter(mac, name)
            emitMessage(if (isHindi()) "प्रिंटर चुना गया: $name" else "Printer selected: $name")
        }
    }

    // POS Cart operations
    fun addToPosCart(product: ProductEntity, qty: Double = 1.0) {
        val list = _posCart.value.toMutableList()
        val idx = list.indexOfFirst { it.product.id == product.id }
        if (idx >= 0) {
            val existing = list[idx]
            list[idx] = existing.copy(quantity = existing.quantity + qty)
        } else {
            list.add(CartLine(product, qty))
        }
        _posCart.value = list
    }

    fun updatePosQty(productId: Long, newQty: Double) {
        if (newQty <= 0.0) {
            _posCart.value = _posCart.value.filterNot { it.product.id == productId }
        } else {
            _posCart.value = _posCart.value.map {
                if (it.product.id == productId) it.copy(quantity = newQty) else it
            }
        }
    }

    fun clearPosCart() {
        _posCart.value = emptyList()
        _posDiscount.value = 0.0
        clearPosCustomerDetails()
    }

    fun clearPosCustomerDetails() {
        _posCustomer.value = null
        _posCustomerName.value = ""
        _posCustomerMobile.value = ""
        _posCustomerAddress.value = ""
    }

    fun setPosGst(enabled: Boolean) { _posIsGst.value = enabled }
    fun setPosDiscount(amount: Double) { _posDiscount.value = amount.coerceAtLeast(0.0) }
    fun setPosPaymentMode(mode: String) { _posPaymentMode.value = mode }
    fun setPosCustomer(customer: CustomerEntity?) {
        _posCustomer.value = customer
        if (customer != null) {
            _posCustomerName.value = customer.name.trim()
            _posCustomerMobile.value = customer.mobile.filter { it.isDigit() }.take(10)
            _posCustomerAddress.value = customer.address.trim()
        }
    }
    fun setPosCustomerName(name: String) { _posCustomerName.value = name }
    fun setPosCustomerMobile(mobile: String) {
        _posCustomerMobile.value = mobile.filter { it.isDigit() }.take(10)
    }
    fun setPosCustomerAddress(address: String) { _posCustomerAddress.value = address }

    suspend fun lookupBarcodeAndAdd(barcode: String): ProductEntity? {
        val found = repository.findByBarcode(barcode)
        if (found != null) {
            addToPosCart(found, 1.0)
            emitMessage(
                if (isHindi()) "जोड़ा गया: ${found.nameHi}" else "Added: ${found.nameEn}"
            )
        }
        return found
    }

    fun generateBill() {
        val cart = _posCart.value
        if (cart.isEmpty()) return
        val mode = _posPaymentMode.value
        val customer = _posCustomer.value
        if (mode == "UDHAR" && customer == null) {
            emitMessage(if (isHindi()) "उधार बिल के लिए ग्राहक चुनें" else "Please select a Khata customer for Udhar bill")
            return
        }
        val custName = _posCustomerName.value.trim()
        val custMobile = _posCustomerMobile.value.filter { it.isDigit() }
        val custAddress = _posCustomerAddress.value.trim()
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val (inv, lines) = repository.completePosSale(
                    cart = cart,
                    isGstBill = _posIsGst.value,
                    discount = _posDiscount.value,
                    paymentMode = mode,
                    customer = customer,
                    customerName = custName,
                    customerMobile = custMobile,
                    customerAddress = custAddress
                )
                _lastGeneratedBill.value = GeneratedBill(inv, lines)
                clearPosCart()
            } catch (e: Exception) {
                emitMessage(e.message ?: "Failed to generate bill")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun dismissGeneratedBill() {
        _lastGeneratedBill.value = null
    }

    fun shareBillPdf(bill: GeneratedBill) {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val result = runCatching {
                val pdf = PdfInvoiceHelper.generateInvoicePdf(
                    context = ctx,
                    settings = settings.value,
                    invoice = bill.invoice,
                    items = bill.items,
                    isHindi = isHindi()
                )
                PdfInvoiceHelper.sharePdfToWhatsApp(
                    context = ctx,
                    pdfFile = pdf,
                    invoice = bill.invoice,
                    shopName = if (isHindi()) settings.value.shopNameHi else settings.value.shopName,
                    isHindi = isHindi()
                ).getOrThrow()
            }
            result.onFailure {
                emitMessage("Share failed: ${it.message}")
            }
        }
    }

    // Inventory CRUD
    fun saveProduct(product: ProductEntity) {
        viewModelScope.launch {
            if (product.id == 0L) {
                repository.saveProduct(product)
            } else {
                val previous = products.value.firstOrNull { it.id == product.id }
                repository.updateProduct(product)
                if (previous?.imageUri != null && previous.imageUri != product.imageUri) {
                    ProductImageHelper.deleteManagedImage(getApplication(), previous.imageUri)
                }
            }
            emitMessage(if (isHindi()) "सामान सेव हो गया" else "Product saved")
        }
    }

    fun deleteProduct(product: ProductEntity) {
        viewModelScope.launch {
            repository.deleteProduct(product)
            ProductImageHelper.deleteManagedImage(getApplication(), product.imageUri)
            emitMessage(if (isHindi()) "सामान हटा दिया गया" else "Product deleted")
        }
    }

    // Khata CRUD
    fun saveCustomer(name: String, mobile: String, address: String) {
        viewModelScope.launch {
            repository.saveCustomer(
                CustomerEntity(name = name.trim(), mobile = mobile.trim(), address = address.trim())
            )
            emitMessage(if (isHindi()) "ग्राहक जोड़ा गया" else "Customer added")
        }
    }

    fun recordKhata(customerId: Long, type: String, amount: Double, note: String) {
        viewModelScope.launch {
            repository.recordKhataTransaction(customerId, type, amount, note)
            val label = if (type == "CREDIT") {
                if (isHindi()) "उधार दर्ज हुआ" else "Udhar recorded"
            } else {
                if (isHindi()) "जमा दर्ज हुआ" else "Payment recorded"
            }
            emitMessage(label)
        }
    }

    // Customer Storefront Cart & Order
    fun addToCustomerCart(product: ProductEntity, qty: Double = 1.0) {
        val list = _customerCart.value.toMutableList()
        val idx = list.indexOfFirst { it.product.id == product.id }
        if (idx >= 0) {
            list[idx] = list[idx].copy(quantity = list[idx].quantity + qty)
        } else {
            list.add(CartLine(product, qty))
        }
        _customerCart.value = list
    }

    fun updateCustomerCartQty(productId: Long, newQty: Double) {
        if (newQty <= 0.0) {
            _customerCart.value = _customerCart.value.filterNot { it.product.id == productId }
        } else {
            _customerCart.value = _customerCart.value.map {
                if (it.product.id == productId) it.copy(quantity = newQty) else it
            }
        }
    }

    fun clearCustomerCart() {
        _customerCart.value = emptyList()
    }

    fun submitCustomerOrder(
        customerName: String,
        mobile: String,
        address: String,
        deliveryType: String,
        paymentMethod: String,
        parchhiPath: String?,
        notes: String,
        onSuccess: () -> Unit
    ) {
        val cart = _customerCart.value
        if (cart.isEmpty() && parchhiPath == null && notes.isBlank()) return
        viewModelScope.launch {
            repository.placeCustomerOrder(
                customerName = customerName,
                mobile = mobile,
                address = address,
                deliveryType = deliveryType,
                paymentMethod = paymentMethod,
                cart = cart,
                parchhiPath = parchhiPath,
                notes = notes
            )
            _customerCart.value = emptyList()
            onSuccess()
        }
    }

    fun updateOrderStatus(orderId: Long, status: String) {
        viewModelScope.launch {
            repository.updateOrderStatus(orderId, status)
        }
    }

    fun loadOrderIntoPos(order: CustomerOrderEntity) {
        val currentProducts = products.value.associateBy { it.id }
        val loaded = mutableListOf<CartLine>()
        try {
            val arr = JSONArray(order.itemsJson)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val pid = obj.optLong("productId")
                val qty = obj.optDouble("qty", 1.0)
                val product = currentProducts[pid]
                if (product != null) loaded.add(CartLine(product, qty))
            }
        } catch (_: Exception) {
        }
        _posCustomer.value = null
        _posCustomerName.value = order.customerName.trim()
        _posCustomerMobile.value = order.mobile.filter { it.isDigit() }.take(10)
        _posCustomerAddress.value = order.address.trim()
        if (loaded.isNotEmpty()) {
            _posCart.value = loaded
            _posPaymentMode.value = if (order.paymentMethod == "UPI") "UPI" else "CASH"
            _shopTab.value = ShopkeeperTab.POS
            emitMessage(if (isHindi()) "ऑर्डर बिलिंग में लोड हो गया" else "Order loaded into POS bill")
        } else {
            emitMessage(if (isHindi()) "पर्ची देखकर सामान बिलिंग में जोड़ें" else "Add items from Parchhi photo into POS")
            _shopTab.value = ShopkeeperTab.POS
        }
    }

    // Excel Import / Export
    fun importExcelOrCsv(uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = ExcelHelper.importProducts(getApplication(), uri)
            res.onSuccess { list ->
                val count = repository.importProductsUpsert(list)
                emitMessage(
                    if (isHindi()) "$count सामान सफलतापूर्वक इम्पोर्ट हुए" else "Imported $count products into stock!"
                )
            }.onFailure { err ->
                emitMessage("Import failed: ${err.message}")
            }
            _isBusy.value = false
        }
    }

    fun exportExcelReport() {
        viewModelScope.launch {
            _isBusy.value = true
            val res = ExcelHelper.exportFullReportToDownloads(
                context = getApplication(),
                products = repository.getAllProductsOnce(),
                invoices = repository.getAllInvoicesOnce(),
                customers = repository.getAllCustomersOnce(),
                transactions = repository.getAllTransactionsOnce()
            )
            res.onSuccess { path ->
                emitMessage(if (isHindi()) "रिपोर्ट सेव हुई: $path" else "Saved to $path")
            }.onFailure { err ->
                emitMessage("Export failed: ${err.message}")
            }
            _isBusy.value = false
        }
    }

    fun exportCsvTemplate() {
        viewModelScope.launch {
            _isBusy.value = true
            val res = ExcelHelper.exportCsvTemplateToDownloads(
                context = getApplication(),
                products = repository.getAllProductsOnce()
            )
            res.onSuccess { path ->
                emitMessage(if (isHindi()) "टेम्पलेट सेव हुआ: $path" else "Template saved to $path")
            }.onFailure { err ->
                emitMessage("Export failed: ${err.message}")
            }
            _isBusy.value = false
        }
    }

    // JSON Backup & Restore
    fun exportJsonBackup(uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = BackupHelper.exportBackupJson(getApplication(), uri, repository)
            res.onSuccess { total ->
                emitMessage(if (isHindi()) "बैकअप सेव हो गया ($total रिकॉर्ड)" else "Backup saved ($total records)")
            }.onFailure { err ->
                emitMessage("Backup failed: ${err.message}")
            }
            _isBusy.value = false
        }
    }

    fun restoreJsonBackup(uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = BackupHelper.restoreBackupJson(getApplication(), uri, repository)
            res.onSuccess { total ->
                emitMessage(if (isHindi()) "बैकअप रीस्टोर हुआ ($total रिकॉर्ड)" else "Restored $total records!")
            }.onFailure { err ->
                emitMessage("Restore failed: ${err.message}")
            }
            _isBusy.value = false
        }
    }

    fun copyParchhiToAppStorage(sourceUri: Uri): String? {
        return try {
            val ctx = getApplication<Application>()
            val dir = File(ctx.filesDir, "parchhi").apply { mkdirs() }
            val dest = File(dir, "parchhi_${System.currentTimeMillis()}.jpg")
            ctx.contentResolver.openInputStream(sourceUri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            }
            dest.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun emitMessage(msg: String) {
        _toastEvents.tryEmit(msg)
    }

    private fun isHindi(): Boolean = settings.value.language == AppLang.HI

    class Factory(private val app: KiranaApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(
                app,
                app.container.repository,
                app.container.preferencesManager
            ) as T
        }
    }
}
