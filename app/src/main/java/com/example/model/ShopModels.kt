package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

object ShopConstants {
    const val APP_NAME = "AR MOBILE"
    const val BUSINESS_NAME = "AR MOBILE AND ONLINE CENTER"
    const val TAGLINE = "Your Trusted Mobile Shop & Online Center."
    const val PROPRIETOR = "Ahmad Raza"
    const val ADDRESS = "Abdullah Chowk, Khanapur, Adilabad, Telangana, India"
    const val PHONE_DISPLAY = "98666 75320"
    const val PHONE_RAW = "9866675320"
    const val WHATSAPP_NUMBER = "919866675320"
    const val BOOTSTRAP_ADMIN_EMAIL = "ar3095643@gmail.com"

    val PRODUCT_CATEGORIES = listOf(
        "Earbuds",
        "Bluetooth Speakers",
        "Chargers",
        "Data Cables",
        "Power Banks",
        "Mobile Covers",
        "Tempered Glass",
        "Neckbands",
        "Smart Watches",
        "Other Accessories"
    )

    val REPAIR_CATEGORIES = listOf(
        "Display Repair",
        "Battery Replacement",
        "Charging Jack Repair",
        "Speaker Repair",
        "Microphone Repair",
        "Software Services",
        "Other Mobile Repairs"
    )

    val ORDER_STATUSES = listOf(
        "Pending",
        "Confirmed",
        "Packed",
        "Delivered",
        "Cancelled"
    )

    val ENQUIRY_STATUSES = listOf(
        "New",
        "Replied",
        "Closed"
    )

    val EXPENSE_CATEGORIES = listOf(
        "Rent",
        "Utilities",
        "Stock Purchase",
        "Staff & Wages",
        "Tools & Parts",
        "Marketing",
        "Other"
    )
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val address: String = "",
    val role: String = "customer",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminMember(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val addedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = ShopConstants.PRODUCT_CATEGORIES.first(),
    val sellingPrice: Double = 0.0,
    val discountPrice: Double = 0.0,
    val stock: Long = 0L,
    val imageUrl: String = "",
    val featured: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val effectivePrice: Double
        get() = if (discountPrice > 0.0 && discountPrice <= sellingPrice) discountPrice else sellingPrice

    val hasDiscount: Boolean
        get() = sellingPrice > 0.0 && discountPrice > 0.0 && discountPrice < sellingPrice

    val discountPercent: Int
        get() = if (hasDiscount) (((sellingPrice - discountPrice) / sellingPrice) * 100.0).toInt() else 0

    val inStock: Boolean
        get() = stock > 0L
}

@Keep
@IgnoreExtraProperties
data class ProductCost(
    @DocumentId val id: String = "",
    val productId: String = "",
    val purchasePrice: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RepairService(
    @DocumentId val id: String = "",
    val serviceName: String = "",
    val category: String = ShopConstants.REPAIR_CATEGORIES.first(),
    val description: String = "",
    val price: Double = 0.0,
    val estimatedTime: String = "",
    val warranty: String = "",
    val imageUrl: String = "",
    val available: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PromotionalOffer(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val badgeText: String = "",
    val discountPercent: Long = 0L,
    val code: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CartItem(
    @DocumentId val id: String = "",
    val productId: String = "",
    val productName: String = "",
    val imageUrl: String = "",
    val unitPrice: Double = 0.0,
    val quantity: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrderLineItem(
    val productId: String = "",
    val productName: String = "",
    val quantity: Long = 1L,
    val unitPrice: Double = 0.0
)

@Keep
@IgnoreExtraProperties
data class ShopOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val customerAddress: String = "",
    val notes: String = "",
    val items: List<OrderLineItem> = emptyList(),
    val totalAmount: Double = 0.0,
    val status: String = "Pending",
    val stockDeducted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomerEnquiry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val enquiryType: String = "Product",
    val subject: String = "",
    val message: String = "",
    val productId: String = "",
    val productName: String = "",
    val quantity: Long = 1L,
    val status: String = "New",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShopExpense(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = "Other",
    val amount: Double = 0.0,
    val note: String = "",
    val expenseDateMillis: Long = 0L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class SalesPeriod(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    ALL_TIME("All Time")
}
