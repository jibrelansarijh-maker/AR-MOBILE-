package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CustomerEnquiry
import com.example.model.Product
import com.example.model.PromotionalOffer
import com.example.model.RepairService
import com.example.model.SalesPeriod
import com.example.model.ShopConstants
import com.example.model.ShopExpense
import com.example.model.ShopOrder
import com.example.model.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ShopMediaImage
import com.example.ui.components.StatusBadge
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.ErrorSoftContainer
import com.example.ui.theme.RoyalBluePrimary
import com.example.ui.theme.SkyCyanHighlight
import com.example.ui.theme.SoftBlueTint
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WhatsAppGreen
import com.example.util.ShopUtils
import com.example.viewmodel.SalesAnalyticsSummary
import kotlin.math.max

private enum class AdminSection(val label: String) {
    ANALYTICS("Sales & Profit"),
    PRODUCTS("Products & Stock"),
    REPAIRS("Repairs"),
    ORDERS("Orders"),
    OFFERS("Offers"),
    ENQUIRIES("Enquiries")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    productsState: UiState<List<Product>>,
    productCosts: Map<String, Double>,
    repairsState: UiState<List<RepairService>>,
    offersState: UiState<List<PromotionalOffer>>,
    allOrdersState: UiState<List<ShopOrder>>,
    allEnquiriesState: UiState<List<CustomerEnquiry>>,
    expensesState: UiState<List<ShopExpense>>,
    analytics: SalesAnalyticsSummary,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSelectSalesPeriod: (SalesPeriod) -> Unit,
    onSaveProduct: (String?, String, String, String, Double, Double, Double, Long, String, Boolean, () -> Unit) -> Unit,
    onUpdateStock: (String, Long) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onSaveRepair: (String?, String, String, String, Double, String, String, String, Boolean, () -> Unit) -> Unit,
    onDeleteRepair: (String) -> Unit,
    onSaveOffer: (String?, String, String, String, Long, String, Boolean, () -> Unit) -> Unit,
    onDeleteOffer: (String) -> Unit,
    onUpdateOrderStatus: (String, String) -> Unit,
    onUpdateEnquiryStatus: (String, String) -> Unit,
    onSaveExpense: (String?, String, String, Double, String, Long, () -> Unit) -> Unit,
    onDeleteExpense: (String) -> Unit,
    onSeedSampleCatalog: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedSection by remember { mutableStateOf(AdminSection.ANALYTICS) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var showProductDialog by remember { mutableStateOf(false) }
    var editingRepair by remember { mutableStateOf<RepairService?>(null) }
    var showRepairDialog by remember { mutableStateOf(false) }
    var editingOffer by remember { mutableStateOf<PromotionalOffer?>(null) }
    var showOfferDialog by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<ShopExpense?>(null) }
    var showExpenseDialog by remember { mutableStateOf(false) }

    val products = (productsState as? UiState.Success)?.data.orEmpty()
    val repairs = (repairsState as? UiState.Success)?.data.orEmpty()
    val offers = (offersState as? UiState.Success)?.data.orEmpty()
    val orders = (allOrdersState as? UiState.Success)?.data.orEmpty()
    val enquiries = (allEnquiriesState as? UiState.Success)?.data.orEmpty()
    val expenses = (expensesState as? UiState.Success)?.data.orEmpty()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("AR MOBILE Admin", fontWeight = FontWeight.Bold)
                        Text("Store, Inventory & Accounts", style = MaterialTheme.typography.labelSmall)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Shop")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = RoyalBluePrimary,
                    titleContentColor = CrispWhite,
                    navigationIconContentColor = CrispWhite
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(AdminSection.entries) { section ->
                        FilterChip(
                            selected = selectedSection == section,
                            onClick = { selectedSection = section },
                            label = { Text(section.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalBluePrimary,
                                selectedLabelColor = CrispWhite
                            ),
                            modifier = Modifier.testTag("admin_section_${section.name}")
                        )
                    }
                }
            }

            when (selectedSection) {
                AdminSection.ANALYTICS -> AnalyticsSection(
                    analytics = analytics,
                    expenses = expenses,
                    onSelectPeriod = onSelectSalesPeriod,
                    onAddExpense = {
                        editingExpense = null
                        showExpenseDialog = true
                    },
                    onEditExpense = {
                        editingExpense = it
                        showExpenseDialog = true
                    },
                    onDeleteExpense = onDeleteExpense
                )
                AdminSection.PRODUCTS -> AdminProductsSection(
                    products = products,
                    productCosts = productCosts,
                    onAddProduct = {
                        editingProduct = null
                        showProductDialog = true
                    },
                    onEditProduct = {
                        editingProduct = it
                        showProductDialog = true
                    },
                    onUpdateStock = onUpdateStock,
                    onDeleteProduct = onDeleteProduct,
                    onSeedCatalog = onSeedSampleCatalog
                )
                AdminSection.REPAIRS -> AdminRepairsSection(
                    repairs = repairs,
                    onAddRepair = {
                        editingRepair = null
                        showRepairDialog = true
                    },
                    onEditRepair = {
                        editingRepair = it
                        showRepairDialog = true
                    },
                    onDeleteRepair = onDeleteRepair
                )
                AdminSection.ORDERS -> AdminOrdersSection(
                    orders = orders,
                    onUpdateOrderStatus = onUpdateOrderStatus
                )
                AdminSection.OFFERS -> AdminOffersSection(
                    offers = offers,
                    onAddOffer = {
                        editingOffer = null
                        showOfferDialog = true
                    },
                    onEditOffer = {
                        editingOffer = it
                        showOfferDialog = true
                    },
                    onDeleteOffer = onDeleteOffer
                )
                AdminSection.ENQUIRIES -> AdminEnquiriesSection(
                    enquiries = enquiries,
                    onUpdateStatus = onUpdateEnquiryStatus
                )
            }
        }
    }

    if (showProductDialog) {
        AdminProductDialog(
            product = editingProduct,
            existingPurchasePrice = editingProduct?.let { productCosts[it.id] } ?: 0.0,
            isBusy = isBusy,
            onDismiss = { showProductDialog = false },
            onSave = { id, name, desc, cat, purchase, selling, discount, stock, img, featured ->
                onSaveProduct(id, name, desc, cat, purchase, selling, discount, stock, img, featured) {
                    showProductDialog = false
                }
            }
        )
    }

    if (showRepairDialog) {
        AdminRepairDialog(
            repair = editingRepair,
            isBusy = isBusy,
            onDismiss = { showRepairDialog = false },
            onSave = { id, name, cat, desc, price, time, warranty, img, avail ->
                onSaveRepair(id, name, cat, desc, price, time, warranty, img, avail) {
                    showRepairDialog = false
                }
            }
        )
    }

    if (showOfferDialog) {
        AdminOfferDialog(
            offer = editingOffer,
            isBusy = isBusy,
            onDismiss = { showOfferDialog = false },
            onSave = { id, title, subtitle, badge, pct, code, active ->
                onSaveOffer(id, title, subtitle, badge, pct, code, active) {
                    showOfferDialog = false
                }
            }
        )
    }

    if (showExpenseDialog) {
        AdminExpenseDialog(
            expense = editingExpense,
            isBusy = isBusy,
            onDismiss = { showExpenseDialog = false },
            onSave = { id, title, cat, amount, note, dateMs ->
                onSaveExpense(id, title, cat, amount, note, dateMs) {
                    showExpenseDialog = false
                }
            }
        )
    }
}

@Composable
private fun AnalyticsSection(
    analytics: SalesAnalyticsSummary,
    expenses: List<ShopExpense>,
    onSelectPeriod: (SalesPeriod) -> Unit,
    onAddExpense: () -> Unit,
    onEditExpense: (ShopExpense) -> Unit,
    onDeleteExpense: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(SalesPeriod.entries) { period ->
                    FilterChip(
                        selected = analytics.period == period,
                        onClick = { onSelectPeriod(period) },
                        label = { Text(period.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RoyalBluePrimary,
                            selectedLabelColor = CrispWhite
                        )
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    label = "Confirmed Sales",
                    value = ShopUtils.formatInr(analytics.totalRevenue),
                    sub = "${analytics.confirmedOrderCount} orders",
                    accent = RoyalBluePrimary,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Net Profit",
                    value = ShopUtils.formatInr(analytics.netProfit),
                    sub = "Pending: ${analytics.pendingOrderCount} orders",
                    accent = if (analytics.netProfit >= 0) SuccessEmerald else ErrorCrimson,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    label = "Purchase Cost (COGS)",
                    value = ShopUtils.formatInr(analytics.totalCogs),
                    sub = "Gross: ${ShopUtils.formatInr(analytics.grossProfit)}",
                    accent = WarningAmber,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Expenses",
                    value = ShopUtils.formatInr(analytics.totalExpenses),
                    sub = "${expenses.size} total entries",
                    accent = ErrorCrimson,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Visual Financial Bar Chart
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "${analytics.period.label} Financial Breakdown",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    val bars = listOf(
                        Triple("Revenue", analytics.totalRevenue.coerceAtLeast(0.0), RoyalBluePrimary),
                        Triple("COGS", analytics.totalCogs.coerceAtLeast(0.0), WarningAmber),
                        Triple("Expenses", analytics.totalExpenses.coerceAtLeast(0.0), ErrorCrimson),
                        Triple("Net Profit", analytics.netProfit.coerceAtLeast(0.0), SuccessEmerald)
                    )
                    val maxVal = max(1.0, bars.maxOf { it.second })

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                    ) {
                        val barWidth = size.width / (bars.size * 2f)
                        bars.forEachIndexed { idx, (_, value, color) ->
                            val ratio = (value / maxVal).toFloat().coerceIn(0.04f, 1f)
                            val barHeight = size.height * ratio
                            val x = (idx * 2 + 0.5f) * barWidth
                            drawRoundRect(
                                color = color,
                                topLeft = Offset(x, size.height - barHeight),
                                size = Size(barWidth, barHeight),
                                cornerRadius = CornerRadius(14f, 14f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        bars.forEach { (label, value, color) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(label, style = MaterialTheme.typography.labelSmall, color = color)
                                Text(
                                    ShopUtils.formatInr(value),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Shop Expenses", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Button(onClick = onAddExpense, shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Expense")
                }
            }
        }

        if (expenses.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.Add,
                    title = "No expenses logged",
                    subtitle = "Record rent, electricity, or parts expenses to calculate net shop profit."
                )
            }
        } else {
            items(expenses, key = { it.id }) { exp ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(exp.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "${exp.category} • ${ShopUtils.formatShortDate(exp.expenseDateMillis)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (exp.note.isNotBlank()) {
                                Text(exp.note, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                ShopUtils.formatInr(exp.amount),
                                style = MaterialTheme.typography.titleSmall,
                                color = ErrorCrimson,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { onEditExpense(exp) }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit expense")
                            }
                            IconButton(onClick = { onDeleteExpense(exp.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete expense", tint = ErrorCrimson)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge, color = accent, fontWeight = FontWeight.Bold)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AdminProductsSection(
    products: List<Product>,
    productCosts: Map<String, Double>,
    onAddProduct: () -> Unit,
    onEditProduct: (Product) -> Unit,
    onUpdateStock: (String, Long) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onSeedCatalog: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onAddProduct,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("admin_add_product_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Product")
                }
                OutlinedButton(
                    onClick = onSeedCatalog,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Seed Sample")
                }
            }
        }

        items(products, key = { it.id }) { product ->
            val purchase = productCosts[product.id] ?: 0.0
            val margin = product.effectivePrice - purchase
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ShopMediaImage(
                            imageUrl = product.imageUrl,
                            category = product.category,
                            contentDescription = product.name,
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(product.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(product.category, style = MaterialTheme.typography.labelSmall, color = RoyalBluePrimary)
                            Text(
                                "Buy: ${ShopUtils.formatInr(purchase)} • Sell: ${ShopUtils.formatInr(product.effectivePrice)} • Margin: ${ShopUtils.formatInr(margin)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (margin >= 0) SuccessEmerald else ErrorCrimson
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Stock: ", style = MaterialTheme.typography.labelMedium)
                            IconButton(
                                onClick = { if (product.stock > 0) onUpdateStock(product.id, product.stock - 1) },
                                enabled = product.stock > 0
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Decrease stock")
                            }
                            StatusBadge(
                                text = if (product.stock == 0L) "Out of Stock" else "${product.stock}",
                                containerColor = if (product.stock == 0L) ErrorSoftContainer else SoftBlueTint,
                                contentColor = if (product.stock == 0L) ErrorCrimson else RoyalBluePrimary
                            )
                            IconButton(onClick = { onUpdateStock(product.id, product.stock + 1) }) {
                                Icon(Icons.Default.Add, contentDescription = "Increase stock")
                            }
                        }

                        Row {
                            IconButton(onClick = { onEditProduct(product) }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit product")
                            }
                            IconButton(onClick = { onDeleteProduct(product.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete product", tint = ErrorCrimson)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminRepairsSection(
    repairs: List<RepairService>,
    onAddRepair: () -> Unit,
    onEditRepair: (RepairService) -> Unit,
    onDeleteRepair: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Button(
                onClick = onAddRepair,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_add_repair_btn")
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add Repair Service")
            }
        }
        items(repairs, key = { it.id }) { service ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ShopMediaImage(
                        imageUrl = service.imageUrl,
                        category = service.category,
                        contentDescription = service.serviceName,
                        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(service.serviceName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${service.category} • ${ShopUtils.formatInr(service.price)}", style = MaterialTheme.typography.bodySmall, color = RoyalBluePrimary)
                        Text("${service.estimatedTime} • ${service.warranty}", style = MaterialTheme.typography.labelSmall)
                    }
                    IconButton(onClick = { onEditRepair(service) }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit repair")
                    }
                    IconButton(onClick = { onDeleteRepair(service.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete repair", tint = ErrorCrimson)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminOrdersSection(
    orders: List<ShopOrder>,
    onUpdateOrderStatus: (String, String) -> Unit
) {
    if (orders.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            EmptyStateCard(
                icon = Icons.Default.Add,
                title = "No customer orders yet",
                subtitle = "Orders submitted by customers appear here. Confirming an order automatically reduces product stock."
            )
        }
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(orders, key = { it.id }) { order ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(order.customerName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${order.customerPhone} • ${order.customerAddress}", style = MaterialTheme.typography.bodySmall)
                        }
                        StatusBadge(
                            text = order.status,
                            containerColor = SoftBlueTint,
                            contentColor = RoyalBluePrimary
                        )
                    }
                    HorizontalDivider()
                    order.items.forEach { item ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${item.quantity}x ${item.productName}", style = MaterialTheme.typography.bodySmall)
                            Text(ShopUtils.formatInr(item.unitPrice * item.quantity), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            if (order.stockDeducted) "Stock deducted" else "Awaiting confirmation",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (order.stockDeducted) SuccessEmerald else WarningAmber
                        )
                        Text(
                            "Total: ${ShopUtils.formatInr(order.totalAmount)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = RoyalBluePrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ShopConstants.ORDER_STATUSES) { status ->
                            FilterChip(
                                selected = order.status == status,
                                onClick = { if (order.status != status) onUpdateOrderStatus(order.id, status) },
                                label = { Text(status) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminOffersSection(
    offers: List<PromotionalOffer>,
    onAddOffer: () -> Unit,
    onEditOffer: (PromotionalOffer) -> Unit,
    onDeleteOffer: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Button(
                onClick = onAddOffer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Create Promotional Offer")
            }
        }
        items(offers, key = { it.id }) { offer ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            StatusBadge(offer.badgeText, SoftBlueTint, RoyalBluePrimary)
                            StatusBadge(
                                if (offer.active) "Active" else "Paused",
                                if (offer.active) Color(0xFFDCFCE7) else ErrorSoftContainer,
                                if (offer.active) SuccessEmerald else ErrorCrimson
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(offer.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(offer.subtitle, style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { onEditOffer(offer) }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit offer")
                    }
                    IconButton(onClick = { onDeleteOffer(offer.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete offer", tint = ErrorCrimson)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminEnquiriesSection(
    enquiries: List<CustomerEnquiry>,
    onUpdateStatus: (String, String) -> Unit
) {
    val context = LocalContext.current
    if (enquiries.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            EmptyStateCard(
                icon = Icons.Default.Chat,
                title = "No customer enquiries yet",
                subtitle = "Customer product and repair enquiries appear here."
            )
        }
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(enquiries, key = { it.id }) { enq ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(enq.subject, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${enq.customerName} • ${enq.customerPhone}", style = MaterialTheme.typography.bodySmall)
                        }
                        StatusBadge(enq.status, SoftBlueTint, RoyalBluePrimary)
                    }
                    Text(enq.message, style = MaterialTheme.typography.bodySmall)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                            items(ShopConstants.ENQUIRY_STATUSES) { status ->
                                FilterChip(
                                    selected = enq.status == status,
                                    onClick = { if (enq.status != status) onUpdateStatus(enq.id, status) },
                                    label = { Text(status) }
                                )
                            }
                        }
                        Button(
                            onClick = {
                                ShopUtils.openWhatsApp(
                                    context,
                                    "Hello ${enq.customerName}, regarding your enquiry (${enq.subject}) at AR MOBILE:"
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reply")
                        }
                    }
                }
            }
        }
    }
}
