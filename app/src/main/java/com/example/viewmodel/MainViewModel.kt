package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminRepository
import com.example.data.ShopRepository
import com.example.model.CartItem
import com.example.model.CustomerEnquiry
import com.example.model.Product
import com.example.model.PromotionalOffer
import com.example.model.RepairService
import com.example.model.SalesPeriod
import com.example.model.ShopExpense
import com.example.model.ShopOrder
import com.example.model.UiState
import com.example.model.UserProfile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class SalesAnalyticsSummary(
    val period: SalesPeriod,
    val confirmedOrderCount: Int,
    val pendingOrderCount: Int,
    val totalRevenue: Double,
    val totalCogs: Double,
    val grossProfit: Double,
    val totalExpenses: Double,
    val netProfit: Double
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val shopRepository: ShopRepository,
    private val adminRepository: AdminRepository,
    private val currentUserId: String,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _adminChecked = MutableStateFlow(false)
    val adminChecked: StateFlow<Boolean> = _adminChecked.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessage = _toastMessage.asSharedFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedProductCategory = MutableStateFlow("All")
    val selectedProductCategory: StateFlow<String> = _selectedProductCategory.asStateFlow()

    private val _selectedRepairCategory = MutableStateFlow("All")
    val selectedRepairCategory: StateFlow<String> = _selectedRepairCategory.asStateFlow()

    private val _selectedSalesPeriod = MutableStateFlow(SalesPeriod.MONTHLY)
    val selectedSalesPeriod: StateFlow<SalesPeriod> = _selectedSalesPeriod.asStateFlow()

    init {
        initializeUserSession()
    }

    private fun initializeUserSession() {
        viewModelScope.launch {
            val user = auth.currentUser ?: return@launch
            val admin = shopRepository.checkIsAdmin(user)
            _isAdmin.value = admin
            _adminChecked.value = true
            shopRepository.ensureUserProfile(user, admin)
            if (admin) {
                adminRepository.seedSampleCatalogIfNeeded(force = false)
            }
        }
    }

    val userProfile: StateFlow<UserProfile?> = shopRepository.observeUserProfile(currentUserId)
        .catch { error ->
            unwrapFirestoreError(error, "userProfile")
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val productsState: StateFlow<UiState<List<Product>>> = shopRepository.observeProducts()
        .toUiState("Failed to load products")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val repairsState: StateFlow<UiState<List<RepairService>>> = shopRepository.observeRepairs()
        .toUiState("Failed to load repair services")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val offersState: StateFlow<UiState<List<PromotionalOffer>>> = shopRepository.observeOffers()
        .toUiState("Failed to load offers")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val cartState: StateFlow<UiState<List<CartItem>>> = shopRepository.observeCart(currentUserId)
        .toUiState("Failed to load cart")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val myOrdersState: StateFlow<UiState<List<ShopOrder>>> = shopRepository.observeMyOrders(currentUserId)
        .toUiState("Failed to load your orders")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val myEnquiriesState: StateFlow<UiState<List<CustomerEnquiry>>> = shopRepository.observeMyEnquiries(currentUserId)
        .toUiState("Failed to load your enquiries")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    // Admin-only streams: only attached after verified isAdmin == true
    val productCostsMap: StateFlow<Map<String, Double>> = isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(emptyMap())
            else adminRepository.observeProductCosts()
                .map { list -> list.associate { it.productId to it.purchasePrice } }
                .catch { error ->
                    unwrapFirestoreError(error, "productCosts")
                    emit(emptyMap())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyMap())

    val allOrdersState: StateFlow<UiState<List<ShopOrder>>> = isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else adminRepository.observeAllOrders().toUiState("Failed to load store orders")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val allEnquiriesState: StateFlow<UiState<List<CustomerEnquiry>>> = isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else adminRepository.observeAllEnquiries().toUiState("Failed to load customer enquiries")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val expensesState: StateFlow<UiState<List<ShopExpense>>> = isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else adminRepository.observeExpenses().toUiState("Failed to load expenses")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val salesAnalytics: StateFlow<SalesAnalyticsSummary> = combine(
        allOrdersState,
        productCostsMap,
        expensesState,
        selectedSalesPeriod
    ) { ordersUi, costs, expensesUi, period ->
        val orders = (ordersUi as? UiState.Success)?.data ?: emptyList()
        val expenses = (expensesUi as? UiState.Success)?.data ?: emptyList()
        val cutoffMillis = getPeriodCutoffMillis(period)

        val periodOrders = orders.filter { order ->
            val createdMs = order.createdAt?.toDate()?.time ?: System.currentTimeMillis()
            createdMs >= cutoffMillis
        }
        val confirmedOrders = periodOrders.filter { it.status in setOf("Confirmed", "Packed", "Delivered") }
        val pendingOrders = periodOrders.filter { it.status == "Pending" }

        val revenue = confirmedOrders.sumOf { it.totalAmount }
        val cogs = confirmedOrders.sumOf { order ->
            order.items.sumOf { item ->
                val unitCost = costs[item.productId] ?: 0.0
                unitCost * item.quantity
            }
        }
        val grossProfit = revenue - cogs

        val periodExpenses = expenses.filter { it.expenseDateMillis >= cutoffMillis }.sumOf { it.amount }
        val netProfit = grossProfit - periodExpenses

        SalesAnalyticsSummary(
            period = period,
            confirmedOrderCount = confirmedOrders.size,
            pendingOrderCount = pendingOrders.size,
            totalRevenue = revenue,
            totalCogs = cogs,
            grossProfit = grossProfit,
            totalExpenses = periodExpenses,
            netProfit = netProfit
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        SalesAnalyticsSummary(SalesPeriod.MONTHLY, 0, 0, 0.0, 0.0, 0.0, 0.0, 0.0)
    )

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setProductCategory(category: String) {
        _selectedProductCategory.value = category
    }

    fun setRepairCategory(category: String) {
        _selectedRepairCategory.value = category
    }

    fun setSalesPeriod(period: SalesPeriod) {
        _selectedSalesPeriod.value = period
    }

    fun notify(message: String) {
        _toastMessage.tryEmit(message)
    }

    fun addToCart(product: Product, quantity: Int = 1) {
        viewModelScope.launch {
            val res = shopRepository.addToCart(product, quantity)
            res.onSuccess { _toastMessage.tryEmit("Added ${product.name} to cart") }
                .onFailure { _toastMessage.tryEmit(it.message ?: "Could not add to cart") }
        }
    }

    fun updateCartQuantity(productId: String, quantity: Int) {
        viewModelScope.launch {
            shopRepository.updateCartQuantity(productId, quantity)
                .onFailure { _toastMessage.tryEmit(it.message ?: "Failed to update cart") }
        }
    }

    fun removeFromCart(productId: String) {
        viewModelScope.launch {
            shopRepository.removeFromCart(productId)
                .onFailure { _toastMessage.tryEmit(it.message ?: "Failed to remove item") }
        }
    }

    fun placeOrder(
        customerName: String,
        customerPhone: String,
        customerAddress: String,
        notes: String,
        onSuccess: (String) -> Unit
    ) {
        val cartItems = (cartState.value as? UiState.Success)?.data.orEmpty()
        val products = (productsState.value as? UiState.Success)?.data.orEmpty()
        viewModelScope.launch {
            _isBusy.value = true
            val res = shopRepository.placeOrder(
                customerName = customerName,
                customerPhone = customerPhone,
                customerAddress = customerAddress,
                notes = notes,
                cartItems = cartItems,
                catalogProducts = products
            )
            _isBusy.value = false
            res.onSuccess { orderId ->
                _toastMessage.tryEmit("Order submitted successfully!")
                onSuccess(orderId)
            }.onFailure {
                _toastMessage.tryEmit(it.message ?: "Order submission failed")
            }
        }
    }

    fun cancelMyPendingOrder(orderId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            shopRepository.cancelMyPendingOrder(orderId)
                .onSuccess { _toastMessage.tryEmit("Order cancelled") }
                .onFailure { _toastMessage.tryEmit(it.message ?: "Unable to cancel order") }
            _isBusy.value = false
        }
    }

    fun submitEnquiry(
        customerName: String,
        customerPhone: String,
        enquiryType: String,
        subject: String,
        message: String,
        productId: String = "",
        productName: String = "",
        quantity: Int = 1,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            shopRepository.submitEnquiry(
                customerName = customerName,
                customerPhone = customerPhone,
                enquiryType = enquiryType,
                subject = subject,
                message = message,
                productId = productId,
                productName = productName,
                quantity = quantity
            ).onSuccess {
                _toastMessage.tryEmit("Enquiry sent to AR MOBILE")
                onDone()
            }.onFailure {
                _toastMessage.tryEmit(it.message ?: "Could not send enquiry")
            }
            _isBusy.value = false
        }
    }

    fun updateProfile(name: String, phone: String, address: String) {
        viewModelScope.launch {
            _isBusy.value = true
            shopRepository.updateUserProfile(name, phone, address)
                .onSuccess { _toastMessage.tryEmit("Profile saved") }
                .onFailure { _toastMessage.tryEmit(it.message ?: "Failed to save profile") }
            _isBusy.value = false
        }
    }

    // --- Admin Actions ---
    fun saveProductWithCost(
        existingId: String?,
        name: String,
        description: String,
        category: String,
        purchasePrice: Double,
        sellingPrice: Double,
        discountPrice: Double,
        stock: Long,
        imageUrl: String,
        featured: Boolean,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            adminRepository.saveProductWithCost(
                existingProductId = existingId,
                name = name,
                description = description,
                category = category,
                purchasePrice = purchasePrice,
                sellingPrice = sellingPrice,
                discountPrice = discountPrice,
                stock = stock,
                imageUrl = imageUrl,
                featured = featured
            ).onSuccess {
                _toastMessage.tryEmit(if (existingId == null) "Product added" else "Product updated")
                onDone()
            }.onFailure {
                _toastMessage.tryEmit(it.message ?: "Failed to save product")
            }
            _isBusy.value = false
        }
    }

    fun updateStock(productId: String, newStock: Long) {
        viewModelScope.launch {
            adminRepository.updateStock(productId, newStock)
                .onSuccess { _toastMessage.tryEmit("Stock updated") }
                .onFailure { _toastMessage.tryEmit(it.message ?: "Failed to update stock") }
        }
    }

    fun deleteProduct(productId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            adminRepository.deleteProduct(productId)
                .onSuccess { _toastMessage.tryEmit("Product deleted") }
                .onFailure { _toastMessage.tryEmit(it.message ?: "Failed to delete product") }
            _isBusy.value = false
        }
    }

    fun saveRepairService(
        existingId: String?,
        serviceName: String,
        category: String,
        description: String,
        price: Double,
        estimatedTime: String,
        warranty: String,
        imageUrl: String,
        available: Boolean,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            adminRepository.saveRepairService(
                existingRepairId = existingId,
                serviceName = serviceName,
                category = category,
                description = description,
                price = price,
                estimatedTime = estimatedTime,
                warranty = warranty,
                imageUrl = imageUrl,
                available = available
            ).onSuccess {
                _toastMessage.tryEmit(if (existingId == null) "Repair service added" else "Repair service updated")
                onDone()
            }.onFailure {
                _toastMessage.tryEmit(it.message ?: "Failed to save repair service")
            }
            _isBusy.value = false
        }
    }

    fun deleteRepairService(repairId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            adminRepository.deleteRepairService(repairId)
                .onSuccess { _toastMessage.tryEmit("Repair service deleted") }
                .onFailure { _toastMessage.tryEmit(it.message ?: "Failed to delete repair") }
            _isBusy.value = false
        }
    }

    fun saveOffer(
        existingId: String?,
        title: String,
        subtitle: String,
        badgeText: String,
        discountPercent: Long,
        code: String,
        active: Boolean,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            adminRepository.saveOffer(
                existingOfferId = existingId,
                title = title,
                subtitle = subtitle,
                badgeText = badgeText,
                discountPercent = discountPercent,
                code = code,
                active = active
            ).onSuccess {
                _toastMessage.tryEmit(if (existingId == null) "Offer published" else "Offer updated")
                onDone()
            }.onFailure {
                _toastMessage.tryEmit(it.message ?: "Failed to save offer")
            }
            _isBusy.value = false
        }
    }

    fun deleteOffer(offerId: String) {
        viewModelScope.launch {
            adminRepository.deleteOffer(offerId)
                .onSuccess { _toastMessage.tryEmit("Offer removed") }
                .onFailure { _toastMessage.tryEmit(it.message ?: "Failed to delete offer") }
        }
    }

    fun updateOrderStatus(orderId: String, newStatus: String) {
        viewModelScope.launch {
            _isBusy.value = true
            adminRepository.updateOrderStatusWithStockSync(orderId, newStatus)
                .onSuccess { _toastMessage.tryEmit("Order marked $newStatus") }
                .onFailure { _toastMessage.tryEmit(it.message ?: "Failed to update order") }
            _isBusy.value = false
        }
    }

    fun updateEnquiryStatus(enquiryId: String, status: String) {
        viewModelScope.launch {
            adminRepository.updateEnquiryStatus(enquiryId, status)
                .onSuccess { _toastMessage.tryEmit("Enquiry marked $status") }
                .onFailure { _toastMessage.tryEmit(it.message ?: "Failed to update enquiry") }
        }
    }

    fun saveExpense(
        existingId: String?,
        title: String,
        category: String,
        amount: Double,
        note: String,
        expenseDateMillis: Long,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            adminRepository.saveExpense(
                existingExpenseId = existingId,
                title = title,
                category = category,
                amount = amount,
                note = note,
                expenseDateMillis = expenseDateMillis
            ).onSuccess {
                _toastMessage.tryEmit("Expense recorded")
                onDone()
            }.onFailure {
                _toastMessage.tryEmit(it.message ?: "Failed to save expense")
            }
            _isBusy.value = false
        }
    }

    fun deleteExpense(expenseId: String) {
        viewModelScope.launch {
            adminRepository.deleteExpense(expenseId)
                .onSuccess { _toastMessage.tryEmit("Expense deleted") }
                .onFailure { _toastMessage.tryEmit(it.message ?: "Failed to delete expense") }
        }
    }

    fun seedSampleCatalog() {
        viewModelScope.launch {
            _isBusy.value = true
            adminRepository.seedSampleCatalogIfNeeded(force = true)
                .onSuccess { _toastMessage.tryEmit("Sample catalog & repair rates loaded") }
                .onFailure { _toastMessage.tryEmit(it.message ?: "Failed to seed catalog") }
            _isBusy.value = false
        }
    }

    private fun <T> Flow<T>.toUiState(fallbackError: String): Flow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error, fallbackError)
                emit(UiState.Error(root.message ?: fallbackError))
            }

    private fun unwrapFirestoreError(error: Throwable, context: String): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(TAG, "Stream error ($context)", root)
        return root
    }

    private fun getPeriodCutoffMillis(period: SalesPeriod): Long {
        val cal = Calendar.getInstance()
        return when (period) {
            SalesPeriod.DAILY -> {
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                cal.timeInMillis
            }
            SalesPeriod.WEEKLY -> {
                cal.add(Calendar.DAY_OF_YEAR, -7)
                cal.timeInMillis
            }
            SalesPeriod.MONTHLY -> {
                cal.add(Calendar.DAY_OF_YEAR, -30)
                cal.timeInMillis
            }
            SalesPeriod.ALL_TIME -> 0L
        }
    }

    private companion object {
        const val TAG = "MainViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
