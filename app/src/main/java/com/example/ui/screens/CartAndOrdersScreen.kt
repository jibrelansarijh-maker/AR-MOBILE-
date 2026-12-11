package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CartItem
import com.example.model.CustomerEnquiry
import com.example.model.Product
import com.example.model.ShopOrder
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ShopMediaImage
import com.example.ui.components.StatusBadge
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.ErrorSoftContainer
import com.example.ui.theme.RoyalBluePrimary
import com.example.ui.theme.SoftBlueTint
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WhatsAppGreen
import com.example.util.ShopUtils

@Composable
fun CartAndOrdersScreen(
    cartState: UiState<List<CartItem>>,
    ordersState: UiState<List<ShopOrder>>,
    enquiriesState: UiState<List<CustomerEnquiry>>,
    productsState: UiState<List<Product>>,
    userProfile: UserProfile?,
    isBusy: Boolean,
    onUpdateCartQty: (String, Int) -> Unit,
    onRemoveFromCart: (String) -> Unit,
    onPlaceOrder: (name: String, phone: String, address: String, notes: String, onSuccess: (String) -> Unit) -> Unit,
    onCancelPendingOrder: (String) -> Unit,
    onSubmitGeneralEnquiry: (name: String, phone: String, subject: String, msg: String) -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showCheckoutDialog by remember { mutableStateOf(false) }
    var showNewEnquiryDialog by remember { mutableStateOf(false) }

    val catalogMap = remember(productsState) {
        (productsState as? UiState.Success)?.data?.associateBy { it.id }.orEmpty()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Cart & Orders",
                    style = MaterialTheme.typography.headlineSmall,
                    color = RoyalBluePrimary,
                    fontWeight = FontWeight.Bold
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf("Cart", "My Orders", "Enquiries").forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3),
                            modifier = Modifier.testTag("cart_tab_$label")
                        ) {
                            Text(label)
                        }
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> CartTabContent(
                cartState = cartState,
                catalogMap = catalogMap,
                isBusy = isBusy,
                onUpdateCartQty = onUpdateCartQty,
                onRemoveFromCart = onRemoveFromCart,
                onCheckoutClick = { showCheckoutDialog = true }
            )
            1 -> OrdersTabContent(
                ordersState = ordersState,
                onCancelPendingOrder = onCancelPendingOrder,
                onWhatsAppOrderHelp = { order ->
                    ShopUtils.openWhatsApp(
                        context,
                        "Hello AR MOBILE, regarding Order #${order.id.takeLast(6).uppercase()} (${ShopUtils.formatInr(order.totalAmount)})."
                    )
                }
            )
            2 -> EnquiriesTabContent(
                enquiriesState = enquiriesState,
                onNewEnquiryClick = { showNewEnquiryDialog = true }
            )
        }
    }

    if (showCheckoutDialog) {
        CheckoutDialog(
            defaultName = userProfile?.displayName.orEmpty(),
            defaultPhone = userProfile?.phone.orEmpty(),
            defaultAddress = userProfile?.address.orEmpty(),
            isBusy = isBusy,
            onDismiss = { showCheckoutDialog = false },
            onSubmit = { name, phone, address, notes ->
                onPlaceOrder(name, phone, address, notes) {
                    showCheckoutDialog = false
                    selectedTab = 1
                }
            }
        )
    }

    if (showNewEnquiryDialog) {
        GeneralEnquiryDialog(
            defaultName = userProfile?.displayName.orEmpty(),
            defaultPhone = userProfile?.phone.orEmpty(),
            onDismiss = { showNewEnquiryDialog = false },
            onSubmit = { name, phone, subject, msg ->
                onSubmitGeneralEnquiry(name, phone, subject, msg)
                showNewEnquiryDialog = false
            }
        )
    }
}

@Composable
private fun CartTabContent(
    cartState: UiState<List<CartItem>>,
    catalogMap: Map<String, Product>,
    isBusy: Boolean,
    onUpdateCartQty: (String, Int) -> Unit,
    onRemoveFromCart: (String) -> Unit,
    onCheckoutClick: () -> Unit
) {
    when (cartState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                EmptyStateCard(
                    icon = Icons.Default.ShoppingCart,
                    title = "Could not load cart",
                    subtitle = cartState.message
                )
            }
        }
        is UiState.Success -> {
            val items = cartState.data
            if (items.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                    EmptyStateCard(
                        icon = Icons.Default.ShoppingCart,
                        title = "Your cart is empty",
                        subtitle = "Browse mobile accessories and tap Add to build your order."
                    )
                }
            } else {
                val totalAmount = items.sumOf { item ->
                    val livePrice = catalogMap[item.productId]?.effectivePrice ?: item.unitPrice
                    livePrice * item.quantity
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(items, key = { it.productId }) { item ->
                            val liveProduct = catalogMap[item.productId]
                            val unitPrice = liveProduct?.effectivePrice ?: item.unitPrice
                            val maxStock = (liveProduct?.stock ?: 99L).toInt().coerceAtLeast(1)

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
                                        imageUrl = item.imageUrl,
                                        category = liveProduct?.category ?: "Other Accessories",
                                        contentDescription = item.productName,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.productName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${ShopUtils.formatInr(unitPrice)} each",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = RoyalBluePrimary
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = { onUpdateCartQty(item.productId, (item.quantity - 1).toInt()) }
                                            ) {
                                                Icon(Icons.Default.Remove, contentDescription = "Decrease quantity")
                                            }
                                            Text(
                                                text = "${item.quantity}",
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            IconButton(
                                                onClick = { onUpdateCartQty(item.productId, (item.quantity + 1).toInt()) },
                                                enabled = item.quantity < maxStock
                                            ) {
                                                Icon(Icons.Default.Add, contentDescription = "Increase quantity")
                                            }
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = ShopUtils.formatInr(unitPrice * item.quantity),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = RoyalBluePrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        IconButton(onClick = { onRemoveFromCart(item.productId) }) {
                                            Icon(
                                                Icons.Default.DeleteOutline,
                                                contentDescription = "Remove item",
                                                tint = ErrorCrimson
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 8.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Order Total", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = ShopUtils.formatInr(totalAmount),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = RoyalBluePrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Button(
                                onClick = onCheckoutClick,
                                enabled = !isBusy,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("checkout_button")
                            ) {
                                Text("Proceed to Submit Order")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrdersTabContent(
    ordersState: UiState<List<ShopOrder>>,
    onCancelPendingOrder: (String) -> Unit,
    onWhatsAppOrderHelp: (ShopOrder) -> Unit
) {
    when (ordersState) {
        is UiState.Loading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        is UiState.Error -> Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            EmptyStateCard(Icons.Default.ReceiptLong, "Unable to load orders", ordersState.message)
        }
        is UiState.Success -> {
            if (ordersState.data.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                    EmptyStateCard(
                        icon = Icons.Default.ReceiptLong,
                        title = "No orders placed yet",
                        subtitle = "Submitted orders appear here with live confirmation status."
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(ordersState.data, key = { it.id }) { order ->
                        val (bg, fg) = when (order.status) {
                            "Confirmed", "Packed" -> SoftBlueTint to RoyalBluePrimary
                            "Delivered" -> Color(0xFFDCFCE7) to SuccessEmerald
                            "Cancelled" -> ErrorSoftContainer to ErrorCrimson
                            else -> Color(0xFFFEF3C7) to WarningAmber
                        }
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Order #${order.id.takeLast(6).uppercase()}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    StatusBadge(order.status, bg, fg)
                                }
                                Text(
                                    text = ShopUtils.formatDateTime(order.createdAt),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                HorizontalDivider()
                                order.items.forEach { item ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("${item.quantity}x ${item.productName}", style = MaterialTheme.typography.bodyMedium)
                                        Text(
                                            ShopUtils.formatInr(item.unitPrice * item.quantity),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                HorizontalDivider()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Total", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        ShopUtils.formatInr(order.totalAmount),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = RoyalBluePrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { onWhatsAppOrderHelp(order) },
                                        colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f).height(44.dp)
                                    ) {
                                        Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("WhatsApp Shop")
                                    }
                                    if (order.status == "Pending") {
                                        OutlinedButton(
                                            onClick = { onCancelPendingOrder(order.id) },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f).height(44.dp)
                                        ) {
                                            Text("Cancel Order", color = ErrorCrimson)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EnquiriesTabContent(
    enquiriesState: UiState<List<CustomerEnquiry>>,
    onNewEnquiryClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Button(
                onClick = onNewEnquiryClick,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("new_enquiry_button")
            ) {
                Icon(Icons.Default.MailOutline, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Send New Shop Enquiry")
            }
        }

        when (enquiriesState) {
            is UiState.Loading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            is UiState.Error -> Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                EmptyStateCard(Icons.Default.MailOutline, "Unable to load enquiries", enquiriesState.message)
            }
            is UiState.Success -> {
                if (enquiriesState.data.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                        EmptyStateCard(
                            icon = Icons.Default.MailOutline,
                            title = "No enquiries yet",
                            subtitle = "Tap above to message AR MOBILE AND ONLINE CENTER directly."
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(enquiriesState.data, key = { it.id }) { enq ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            enq.subject,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        StatusBadge(
                                            text = enq.status,
                                            containerColor = SoftBlueTint,
                                            contentColor = RoyalBluePrimary
                                        )
                                    }
                                    Text(enq.message, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        "${enq.enquiryType} • ${ShopUtils.formatDateTime(enq.createdAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CheckoutDialog(
    defaultName: String,
    defaultPhone: String,
    defaultAddress: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (name: String, phone: String, address: String, notes: String) -> Unit
) {
    var name by remember(defaultName) { mutableStateOf(defaultName) }
    var phone by remember(defaultPhone) { mutableStateOf(defaultPhone) }
    var address by remember(defaultAddress) { mutableStateOf(defaultAddress) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Submit Order to AR MOBILE") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("checkout_name")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone / WhatsApp Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("checkout_phone")
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Address or 'Store Pickup'") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("checkout_address")
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Order Notes (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(name, phone, address, notes) },
                enabled = !isBusy && name.isNotBlank() && phone.trim().length >= 6 && address.trim().length >= 3,
                modifier = Modifier.testTag("confirm_submit_order")
            ) {
                Text("Place Order")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun GeneralEnquiryDialog(
    defaultName: String,
    defaultPhone: String,
    onDismiss: () -> Unit,
    onSubmit: (name: String, phone: String, subject: String, msg: String) -> Unit
) {
    var name by remember(defaultName) { mutableStateOf(defaultName) }
    var phone by remember(defaultPhone) { mutableStateOf(defaultPhone) }
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Shop Enquiry") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Your Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Your Question or Request") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(name, phone, subject, message) },
                enabled = name.isNotBlank() && phone.trim().length >= 6 && subject.isNotBlank() && message.isNotBlank()
            ) {
                Text("Send")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
