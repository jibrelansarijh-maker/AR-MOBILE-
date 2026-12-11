package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.Product
import com.example.model.ShopConstants
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ProductCard
import com.example.ui.components.ProductDetailDialog
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.RoyalBluePrimary
import com.example.util.ShopUtils

@Composable
fun AccessoriesScreen(
    productsState: UiState<List<Product>>,
    selectedCategory: String,
    searchQuery: String,
    userProfile: UserProfile?,
    onCategorySelected: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onAddToCart: (Product, Int) -> Unit,
    onSubmitEnquiry: (name: String, phone: String, type: String, subject: String, msg: String, prodId: String, prodName: String, qty: Int) -> Unit
) {
    val context = LocalContext.current
    var selectedProduct by remember { mutableStateOf<Product?>(null) }

    val categories = remember { listOf("All") + ShopConstants.PRODUCT_CATEGORIES }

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
                    text = "Mobile Accessories",
                    style = MaterialTheme.typography.headlineSmall,
                    color = RoyalBluePrimary,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search accessories by name or feature...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RoyalBluePrimary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("accessories_search_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories) { category ->
                        val selected = selectedCategory == category
                        FilterChip(
                            selected = selected,
                            onClick = { onCategorySelected(category) },
                            label = { Text(category) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalBluePrimary,
                                selectedLabelColor = CrispWhite
                            ),
                            modifier = Modifier.testTag("category_chip_$category")
                        )
                    }
                }
            }
        }

        when (productsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                    EmptyStateCard(
                        icon = Icons.Default.ShoppingBag,
                        title = "Unable to load accessories",
                        subtitle = productsState.message
                    )
                }
            }
            is UiState.Success -> {
                val query = searchQuery.trim()
                val filtered = remember(productsState.data, selectedCategory, query) {
                    productsState.data.filter { product ->
                        val matchesCat = selectedCategory == "All" || product.category == selectedCategory
                        val matchesQuery = query.isBlank() ||
                            product.name.contains(query, ignoreCase = true) ||
                            product.category.contains(query, ignoreCase = true) ||
                            product.description.contains(query, ignoreCase = true)
                        matchesCat && matchesQuery
                    }
                }

                if (filtered.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                        EmptyStateCard(
                            icon = Icons.Default.Search,
                            title = "No products in $selectedCategory",
                            subtitle = "Try selecting 'All' or clearing your search query."
                        )
                    }
                } else {
                    val rows = filtered.chunked(2)
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(rows) { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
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
                }
            }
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
