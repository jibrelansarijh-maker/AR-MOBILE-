package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Product
import com.example.model.PromotionalOffer
import com.example.model.RepairService
import com.example.model.ShopConstants
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ProductCard
import com.example.ui.components.ProductDetailDialog
import com.example.ui.components.ShopContactFooterCard
import com.example.ui.components.ShopMediaImage
import com.example.ui.components.StatusBadge
import com.example.ui.theme.CobaltBlueMid
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.RoyalBluePrimary
import com.example.ui.theme.SkyCyanHighlight
import com.example.ui.theme.WhatsAppGreen
import com.example.util.ShopUtils

@Composable
fun HomeScreen(
    productsState: UiState<List<Product>>,
    repairsState: UiState<List<RepairService>>,
    offersState: UiState<List<PromotionalOffer>>,
    cartCount: Int,
    searchQuery: String,
    isAdmin: Boolean,
    userProfile: UserProfile?,
    onSearchChange: (String) -> Unit,
    onNavigateToAccessories: (category: String?) -> Unit,
    onNavigateToRepairs: () -> Unit,
    onNavigateToCart: () -> Unit,
    onNavigateToAdmin: () -> Unit,
    onAddToCart: (Product, Int) -> Unit,
    onSubmitEnquiry: (name: String, phone: String, type: String, subject: String, msg: String, prodId: String, prodName: String, qty: Int) -> Unit
) {
    val context = LocalContext.current
    var selectedProduct by remember { mutableStateOf<Product?>(null) }

    val products = (productsState as? UiState.Success)?.data.orEmpty()
    val repairs = (repairsState as? UiState.Success)?.data.orEmpty()
    val offers = (offersState as? UiState.Success)?.data.orEmpty().filter { it.active }

    val query = searchQuery.trim()
    val filteredProducts = remember(products, query) {
        if (query.isBlank()) products
        else products.filter {
            it.name.contains(query, ignoreCase = true) ||
                it.category.contains(query, ignoreCase = true) ||
                it.description.contains(query, ignoreCase = true)
        }
    }
    val featuredProducts = remember(filteredProducts) {
        filteredProducts.filter { it.featured }.ifEmpty { filteredProducts.take(4) }
    }
    val latestAccessories = remember(filteredProducts) {
        filteredProducts.take(6)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Branded Top Bar
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ar_mobile_icon_1796956113215),
                            contentDescription = "AR MOBILE Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = ShopConstants.APP_NAME,
                                style = MaterialTheme.typography.titleLarge,
                                color = RoyalBluePrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = ShopConstants.TAGLINE,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isAdmin) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .clickable(onClick = onNavigateToAdmin)
                                    .testTag("home_admin_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.AdminPanelSettings,
                                        contentDescription = "Admin Dashboard",
                                        tint = RoyalBluePrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        "Admin",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = RoyalBluePrimary
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                        }

                        IconButton(
                            onClick = onNavigateToCart,
                            modifier = Modifier.testTag("home_cart_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (cartCount > 0) {
                                        Badge { Text("$cartCount") }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ShoppingCart,
                                    contentDescription = "Shopping Cart",
                                    tint = RoyalBluePrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search earbuds, chargers, display repair...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = RoyalBluePrimary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("home_search_input")
            )
        }

        // Shop Hero Banner
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_shop_banner_1796956115617),
                        contentDescription = "AR MOBILE Shop Banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        RoyalBluePrimary.copy(alpha = 0.92f),
                                        CobaltBlueMid.copy(alpha = 0.68f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Surface(
                                color = SkyCyanHighlight.copy(alpha = 0.25f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "PROPRIETOR: ${ShopConstants.PROPRIETOR.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CrispWhite,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = ShopConstants.BUSINESS_NAME,
                                style = MaterialTheme.typography.titleLarge,
                                color = CrispWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = ShopConstants.ADDRESS,
                                style = MaterialTheme.typography.bodySmall,
                                color = CrispWhite.copy(alpha = 0.9f)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    ShopUtils.openWhatsApp(
                                        context,
                                        "Hello ${ShopConstants.BUSINESS_NAME}, I am reaching out from the AR MOBILE app."
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = WhatsAppGreen,
                                    contentColor = CrispWhite
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .height(44.dp)
                                    .testTag("home_whatsapp_button")
                            ) {
                                Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("WhatsApp", style = MaterialTheme.typography.labelLarge)
                            }

                            Button(
                                onClick = { ShopUtils.openDialer(context) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CrispWhite,
                                    contentColor = RoyalBluePrimary
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .height(44.dp)
                                    .testTag("home_call_button")
                            ) {
                                Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Call Now", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }

        // Special Offers Carousel
        if (offers.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Special Offers",
                    actionText = "Shop Deals",
                    onAction = { onNavigateToAccessories(null) }
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(offers, key = { it.id }) { offer ->
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .width(290.dp)
                                .clickable { onNavigateToAccessories(null) }
                        ) {
                            Box(modifier = Modifier.height(126.dp)) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_special_offer_1796956114725),
                                    contentDescription = offer.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(RoyalBluePrimary.copy(alpha = 0.72f))
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            color = SkyCyanHighlight,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = offer.badgeText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = CrispWhite,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        if (offer.code.isNotBlank()) {
                                            Surface(
                                                color = CrispWhite.copy(alpha = 0.2f),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = "CODE: ${offer.code}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = CrispWhite,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = offer.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = CrispWhite,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = offer.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CrispWhite.copy(alpha = 0.9f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Category Shortcuts
        item {
            SectionHeader(
                title = "Shop Categories",
                actionText = "All 10",
                onAction = { onNavigateToAccessories(null) }
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(ShopConstants.PRODUCT_CATEGORIES) { category ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .clickable { onNavigateToAccessories(category) }
                            .testTag("home_category_$category")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = com.example.ui.components.categoryIcon(category),
                                contentDescription = null,
                                tint = RoyalBluePrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = category,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Featured Products
        item {
            SectionHeader(
                title = if (query.isBlank()) "Featured Products" else "Matching Products",
                actionText = "Browse All",
                onAction = { onNavigateToAccessories(null) }
            )
            when (productsState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    EmptyStateCard(
                        icon = Icons.Default.LocalOffer,
                        title = "Catalog unavailable",
                        subtitle = productsState.message,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
                is UiState.Success -> {
                    if (featuredProducts.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Default.Search,
                            title = "No matching accessories",
                            subtitle = "Try another keyword or clear your search filter.",
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    } else {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(featuredProducts, key = { "feat_${it.id}" }) { product ->
                                ProductCard(
                                    product = product,
                                    onCardClick = { selectedProduct = product },
                                    onAddToCart = { onAddToCart(product, 1) },
                                    onWhatsAppEnquiry = {
                                        ShopUtils.openWhatsApp(
                                            context,
                                            ShopUtils.buildProductWhatsAppMessage(
                                                product.name,
                                                product.effectivePrice,
                                                1
                                            )
                                        )
                                    },
                                    modifier = Modifier.width(182.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Latest Accessories Grid Preview
        if (latestAccessories.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Latest Accessories",
                    actionText = "View All",
                    onAction = { onNavigateToAccessories(null) }
                )
            }
            val rows = latestAccessories.chunked(2)
            items(rows) { pair ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { product ->
                        ProductCard(
                            product = product,
                            onCardClick = { selectedProduct = product },
                            onAddToCart = { onAddToCart(product, 1) },
                            onWhatsAppEnquiry = {
                                ShopUtils.openWhatsApp(
                                    context,
                                    ShopUtils.buildProductWhatsAppMessage(
                                        product.name,
                                        product.effectivePrice,
                                        1
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Repairing Services Showcase
        item {
            SectionHeader(
                title = "Mobile Repairing Services",
                actionText = "Full Price List",
                onAction = onNavigateToRepairs
            )
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clickable(onClick = onNavigateToRepairs)
            ) {
                Column {
                    Image(
                        painter = painterResource(id = R.drawable.img_repair_service_1796956116337),
                        contentDescription = "AR MOBILE Repair Workshop",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    )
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
                                text = "Express Hardware & Software Lab",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            StatusBadge(
                                text = "Same-Day Fix",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = RoyalBluePrimary
                            )
                        }

                        val previewRepairs = repairs.filter {
                            query.isBlank() || it.serviceName.contains(query, ignoreCase = true) ||
                                it.category.contains(query, ignoreCase = true)
                        }.take(3)

                        previewRepairs.forEach { service ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    ShopMediaImage(
                                        imageUrl = service.imageUrl,
                                        category = service.category,
                                        contentDescription = service.serviceName,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            service.serviceName,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "${service.estimatedTime} • ${service.warranty}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = ShopUtils.formatInr(service.price),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = RoyalBluePrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Button(
                            onClick = onNavigateToRepairs,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("home_repairs_cta")
                        ) {
                            Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Explore Repair Charges & Book")
                        }
                    }
                }
            }
        }

        // Contact & Store Location Footer
        item {
            ShopContactFooterCard(
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }

    selectedProduct?.let { product ->
        ProductDetailDialog(
            product = product,
            defaultName = userProfile?.displayName.orEmpty(),
            defaultPhone = userProfile?.phone.orEmpty(),
            onDismiss = { selectedProduct = null },
            onAddToCart = { qty -> onAddToCart(product, qty) },
            onWhatsAppEnquiry = { qty ->
                ShopUtils.openWhatsApp(
                    context,
                    ShopUtils.buildProductWhatsAppMessage(
                        product.name,
                        product.effectivePrice,
                        qty
                    )
                )
            },
            onSubmitInAppEnquiry = { name, phone, qty, msg ->
                onSubmitEnquiry(
                    name,
                    phone,
                    "Product",
                    "Enquiry: ${product.name}",
                    msg,
                    product.id,
                    product.name,
                    qty
                )
            }
        )
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionText: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )
        TextButton(onClick = onAction) {
            Text(actionText)
            Spacer(modifier = Modifier.width(2.dp))
            Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
