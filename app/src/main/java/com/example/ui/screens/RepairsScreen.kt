package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.RepairService
import com.example.model.ShopConstants
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ShopMediaImage
import com.example.ui.components.StatusBadge
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.ErrorSoftContainer
import com.example.ui.theme.RoyalBluePrimary
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.WhatsAppGreen
import com.example.util.ShopUtils

@Composable
fun RepairsScreen(
    repairsState: UiState<List<RepairService>>,
    selectedCategory: String,
    userProfile: UserProfile?,
    onCategorySelected: (String) -> Unit,
    onSubmitEnquiry: (name: String, phone: String, type: String, subject: String, msg: String, prodId: String, prodName: String, qty: Int) -> Unit
) {
    val context = LocalContext.current
    var searchText by remember { mutableStateOf("") }
    var enquiryService by remember { mutableStateOf<RepairService?>(null) }

    val categories = remember { listOf("All") + ShopConstants.REPAIR_CATEGORIES }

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
                    text = "Mobile Repairing Center",
                    style = MaterialTheme.typography.headlineSmall,
                    color = RoyalBluePrimary,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = searchText,
                    onValueChange = { searchText = it },
                    placeholder = { Text("Search display, battery, jack, software...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search repairs") },
                    trailingIcon = {
                        if (searchText.isNotEmpty()) {
                            IconButton(onClick = { searchText = "" }) {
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
                        .testTag("repairs_search_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories) { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { onCategorySelected(category) },
                            label = { Text(category) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalBluePrimary,
                                selectedLabelColor = CrispWhite
                            ),
                            modifier = Modifier.testTag("repair_chip_$category")
                        )
                    }
                }
            }
        }

        when (repairsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                    EmptyStateCard(
                        icon = Icons.Default.Build,
                        title = "Unable to load repair rates",
                        subtitle = repairsState.message
                    )
                }
            }
            is UiState.Success -> {
                val query = searchText.trim()
                val filtered = remember(repairsState.data, selectedCategory, query) {
                    repairsState.data.filter { item ->
                        val catOk = selectedCategory == "All" || item.category == selectedCategory
                        val queryOk = query.isBlank() ||
                            item.serviceName.contains(query, ignoreCase = true) ||
                            item.category.contains(query, ignoreCase = true) ||
                            item.description.contains(query, ignoreCase = true)
                        catOk && queryOk
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(modifier = Modifier.height(124.dp)) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_repair_service_1796956116337),
                                    contentDescription = "Repair Lab Banner",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    RoyalBluePrimary.copy(alpha = 0.88f),
                                                    Color.Transparent
                                                )
                                            )
                                        )
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "Transparent Repair Price List",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = CrispWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Genuine spare parts • Quick turnaround • Technician Ahmad Raza",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CrispWhite.copy(alpha = 0.92f)
                                    )
                                }
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.Build,
                                title = "No repair services match",
                                subtitle = "Try another repair category or contact us on WhatsApp for custom quotes."
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { service ->
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("repair_card_${service.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ShopMediaImage(
                                            imageUrl = service.imageUrl,
                                            category = service.category,
                                            contentDescription = service.serviceName,
                                            modifier = Modifier
                                                .size(72.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = service.category,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = RoyalBluePrimary
                                                )
                                                StatusBadge(
                                                    text = if (service.available) "Available" else "Paused",
                                                    containerColor = if (service.available) Color(0xFFDCFCE7) else ErrorSoftContainer,
                                                    contentColor = if (service.available) SuccessEmerald else ErrorCrimson
                                                )
                                            }
                                            Text(
                                                text = service.serviceName,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Starting at ${ShopUtils.formatInr(service.price)}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = RoyalBluePrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    Text(
                                        text = service.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Default.Schedule,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                service.estimatedTime,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                        if (service.warranty.isNotBlank()) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    Icons.Default.Verified,
                                                    contentDescription = null,
                                                    tint = SuccessEmerald,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    service.warranty,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = SuccessEmerald
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                ShopUtils.openWhatsApp(
                                                    context,
                                                    ShopUtils.buildRepairWhatsAppMessage(
                                                        service.serviceName,
                                                        service.price
                                                    )
                                                )
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(46.dp)
                                                .testTag("whatsapp_repair_${service.id}")
                                        ) {
                                            Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("WhatsApp Quote")
                                        }
                                        OutlinedButton(
                                            onClick = { enquiryService = service },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(46.dp)
                                                .testTag("book_repair_${service.id}")
                                        ) {
                                            Text("Book / Enquire")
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

    enquiryService?.let { service ->
        RepairBookingDialog(
            service = service,
            defaultName = userProfile?.displayName.orEmpty(),
            defaultPhone = userProfile?.phone.orEmpty(),
            onDismiss = { enquiryService = null },
            onSubmit = { name, phone, modelAndIssue ->
                onSubmitEnquiry(
                    name,
                    phone,
                    "Repair",
                    "Repair: ${service.serviceName}",
                    modelAndIssue,
                    service.id,
                    service.serviceName,
                    1
                )
                enquiryService = null
            }
        )
    }
}

@Composable
private fun RepairBookingDialog(
    service: RepairService,
    defaultName: String,
    defaultPhone: String,
    onDismiss: () -> Unit,
    onSubmit: (name: String, phone: String, message: String) -> Unit
) {
    var name by remember(defaultName) { mutableStateOf(defaultName) }
    var phone by remember(defaultPhone) { mutableStateOf(defaultPhone) }
    var phoneModel by remember { mutableStateOf("") }
    var issueNote by remember { mutableStateOf("Need ${service.serviceName} (${ShopUtils.formatInr(service.price)}).") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Book Repair Enquiry") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "${service.serviceName} • ${ShopUtils.formatInr(service.price)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = RoyalBluePrimary
                )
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
                    label = { Text("Mobile Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phoneModel,
                    onValueChange = { phoneModel = it },
                    label = { Text("Phone Brand & Model (e.g., Redmi Note 12)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = issueNote,
                    onValueChange = { issueNote = it },
                    label = { Text("Issue Details") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val combined = if (phoneModel.isNotBlank()) "Device: $phoneModel\n$issueNote" else issueNote
                    onSubmit(name, phone, combined)
                },
                enabled = name.isNotBlank() && phone.trim().length >= 6 && issueNote.isNotBlank()
            ) {
                Text("Submit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
