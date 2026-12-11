package com.example.data

import android.content.Context
import com.example.R
import com.example.model.CartItem
import com.example.model.CustomerEnquiry
import com.example.model.OrderLineItem
import com.example.model.Product
import com.example.model.PromotionalOffer
import com.example.model.RepairService
import com.example.model.ShopConstants
import com.example.model.ShopOrder
import com.example.model.UserProfile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ShopRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        auth = FirebaseAuth.getInstance()
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")
    }

    suspend fun checkIsAdmin(user: FirebaseUser): Boolean {
        val email = user.email?.lowercase()
        if (email == ShopConstants.BOOTSTRAP_ADMIN_EMAIL.lowercase() && user.isEmailVerified) {
            return true
        }
        return try {
            val doc = db.collection("admins").document(user.uid).get().await()
            doc.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }
    }

    suspend fun ensureUserProfile(user: FirebaseUser, isAdmin: Boolean): Result<UserProfile> {
        val path = "users/${user.uid}"
        return try {
            val docRef = db.collection("users").document(user.uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (existing != null) return Result.success(existing)
            }
            val displayName = user.displayName?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore("@")
                ?: "Customer"
            val payload = mapOf(
                "userId" to user.uid,
                "displayName" to displayName.take(100),
                "email" to (user.email ?: "").take(150),
                "phone" to "",
                "address" to "",
                "role" to if (isAdmin) "admin" else "customer",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            val created = docRef.get().await().toObject(
                UserProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: UserProfile(
                id = user.uid,
                userId = user.uid,
                displayName = displayName,
                email = user.email ?: "",
                role = if (isAdmin) "admin" else "customer"
            )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        displayName: String,
        phone: String,
        address: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid"
        return try {
            val currentUid = requireUserId()
            val cleanName = displayName.trim().take(100)
            require(cleanName.isNotEmpty()) { "Name cannot be empty" }
            db.collection("users").document(currentUid).update(
                mapOf(
                    "displayName" to cleanName,
                    "phone" to phone.trim().take(20),
                    "address" to address.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        if (userId.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    handleStreamError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    fun observeProducts(): Flow<List<Product>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("products")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, "products", uid)
                    throw error
                }
        )
    }

    fun observeRepairs(): Flow<List<RepairService>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("repairs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(RepairService::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.category }
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, "repairs", uid)
                    throw error
                }
        )
    }

    fun observeOffers(): Flow<List<PromotionalOffer>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("offers")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PromotionalOffer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, "offers", uid)
                    throw error
                }
        )
    }

    fun observeCart(userId: String): Flow<List<CartItem>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/cart"
        emitAll(
            db.collection("users").document(userId).collection("cart")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CartItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.productName }
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun addToCart(product: Product, addQuantity: Int = 1): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/cart/${product.id}"
        return try {
            val currentUid = requireUserId()
            require(product.id.isNotBlank()) { "Invalid product" }
            require(product.stock > 0L) { "This product is currently out of stock" }
            val safeAdd = addQuantity.coerceIn(1, 99)
            val cartRef = db.collection("users").document(currentUid)
                .collection("cart").document(product.id)
            val existingSnap = cartRef.get().await()
            if (existingSnap.exists()) {
                val prevQty = (existingSnap.getLong("quantity") ?: 1L).toInt()
                val targetQty = (prevQty + safeAdd).coerceAtMost(product.stock.toInt()).coerceAtMost(99)
                cartRef.update(
                    mapOf(
                        "productName" to product.name.take(120),
                        "imageUrl" to product.imageUrl.take(150000),
                        "unitPrice" to product.effectivePrice,
                        "quantity" to targetQty.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val targetQty = safeAdd.coerceAtMost(product.stock.toInt()).coerceAtMost(99)
                cartRef.set(
                    mapOf(
                        "productId" to product.id,
                        "productName" to product.name.take(120),
                        "imageUrl" to product.imageUrl.take(150000),
                        "unitPrice" to product.effectivePrice,
                        "quantity" to targetQty.toLong(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCartQuantity(productId: String, newQuantity: Int): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/cart/$productId"
        return try {
            val currentUid = requireUserId()
            require(productId.isNotBlank()) { "Invalid cart item" }
            val cartRef = db.collection("users").document(currentUid)
                .collection("cart").document(productId)
            if (newQuantity <= 0) {
                cartRef.delete().await()
            } else {
                cartRef.update(
                    mapOf(
                        "quantity" to newQuantity.coerceIn(1, 99).toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeFromCart(productId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/cart/$productId"
        return try {
            val currentUid = requireUserId()
            db.collection("users").document(currentUid)
                .collection("cart").document(productId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeMyOrders(userId: String): Flow<List<ShopOrder>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("orders")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ShopOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, "orders", userId)
                    throw error
                }
        )
    }

    suspend fun placeOrder(
        customerName: String,
        customerPhone: String,
        customerAddress: String,
        notes: String,
        cartItems: List<CartItem>,
        catalogProducts: List<Product>
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val orderRef = db.collection("orders").document()
        val path = "orders/${orderRef.id}"
        return try {
            val currentUid = requireUserId()
            val cleanName = customerName.trim().take(100)
            val cleanPhone = customerPhone.trim().take(20)
            val cleanAddress = customerAddress.trim().take(300)
            require(cleanName.isNotEmpty()) { "Please enter your name" }
            require(cleanPhone.length >= 6) { "Please enter a valid phone number" }
            require(cleanAddress.length >= 3) { "Please enter your delivery address or pickup note" }
            require(cartItems.isNotEmpty()) { "Your cart is empty" }

            val productMap = catalogProducts.associateBy { it.id }
            for (item in cartItems) {
                val product = productMap[item.productId]
                    ?: throw IllegalStateException("${item.productName} is no longer available")
                if (product.stock < item.quantity) {
                    throw IllegalStateException("Only ${product.stock} left in stock for ${product.name}")
                }
            }

            val lineItems = cartItems.map { item ->
                val livePrice = productMap[item.productId]?.effectivePrice ?: item.unitPrice
                OrderLineItem(
                    productId = item.productId,
                    productName = item.productName.take(120),
                    quantity = item.quantity,
                    unitPrice = livePrice
                )
            }
            val totalAmount = lineItems.sumOf { it.unitPrice * it.quantity }

            val orderPayload = mapOf(
                "userId" to currentUid,
                "customerName" to cleanName,
                "customerPhone" to cleanPhone,
                "customerAddress" to cleanAddress,
                "notes" to notes.trim().take(300),
                "items" to lineItems.map {
                    mapOf(
                        "productId" to it.productId,
                        "productName" to it.productName,
                        "quantity" to it.quantity,
                        "unitPrice" to it.unitPrice
                    )
                },
                "totalAmount" to totalAmount,
                "status" to "Pending",
                "stockDeducted" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(orderRef, orderPayload)
            for (item in cartItems) {
                val cartDoc = db.collection("users").document(currentUid)
                    .collection("cart").document(item.productId)
                batch.delete(cartDoc)
            }
            batch.commit().await()
            Result.success(orderRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelMyPendingOrder(orderId: String): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Invalid order ID" }
            db.collection("orders").document(orderId).update(
                mapOf(
                    "status" to "Cancelled",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeMyEnquiries(userId: String): Flow<List<CustomerEnquiry>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("enquiries")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CustomerEnquiry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, "enquiries", userId)
                    throw error
                }
        )
    }

    suspend fun submitEnquiry(
        customerName: String,
        customerPhone: String,
        enquiryType: String,
        subject: String,
        message: String,
        productId: String = "",
        productName: String = "",
        quantity: Int = 1
    ): Result<Unit> {
        val docRef = db.collection("enquiries").document()
        val path = "enquiries/${docRef.id}"
        return try {
            val uid = requireUserId()
            val cleanName = customerName.trim().take(100)
            val cleanPhone = customerPhone.trim().take(20)
            val cleanSubject = subject.trim().take(120)
            val cleanMessage = message.trim().take(500)
            require(cleanName.isNotEmpty()) { "Name is required" }
            require(cleanPhone.length >= 6) { "Phone number is required" }
            require(cleanSubject.isNotEmpty()) { "Subject is required" }
            require(cleanMessage.isNotEmpty()) { "Message is required" }

            docRef.set(
                mapOf(
                    "userId" to uid,
                    "customerName" to cleanName,
                    "customerPhone" to cleanPhone,
                    "enquiryType" to enquiryType,
                    "subject" to cleanSubject,
                    "message" to cleanMessage,
                    "productId" to productId.take(128),
                    "productName" to productName.take(120),
                    "quantity" to quantity.coerceIn(0, 1000).toLong(),
                    "status" to "New",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private fun handleStreamError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}
