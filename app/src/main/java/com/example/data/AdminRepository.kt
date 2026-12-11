package com.example.data

import android.content.Context
import com.example.R
import com.example.model.CustomerEnquiry
import com.example.model.ProductCost
import com.example.model.ShopConstants
import com.example.model.ShopExpense
import com.example.model.ShopOrder
import com.google.firebase.auth.FirebaseAuth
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

class AdminRepository(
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
            ?: throw IllegalStateException("Admin session required.")
    }

    fun observeProductCosts(): Flow<List<ProductCost>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("product_costs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ProductCost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, "product_costs", uid)
                    throw error
                }
        )
    }

    fun observeAllOrders(): Flow<List<ShopOrder>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("orders")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ShopOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, "orders", uid)
                    throw error
                }
        )
    }

    fun observeAllEnquiries(): Flow<List<CustomerEnquiry>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("enquiries")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CustomerEnquiry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, "enquiries", uid)
                    throw error
                }
        )
    }

    fun observeExpenses(): Flow<List<ShopExpense>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("expenses")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ShopExpense::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.expenseDateMillis }
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, "expenses", uid)
                    throw error
                }
        )
    }

    suspend fun saveProductWithCost(
        existingProductId: String?,
        name: String,
        description: String,
        category: String,
        purchasePrice: Double,
        sellingPrice: Double,
        discountPrice: Double,
        stock: Long,
        imageUrl: String,
        featured: Boolean
    ): Result<Unit> {
        val productRef = if (existingProductId.isNullOrBlank()) {
            db.collection("products").document()
        } else {
            db.collection("products").document(existingProductId)
        }
        val costRef = db.collection("product_costs").document(productRef.id)
        val path = "products/${productRef.id}"
        return try {
            requireUserId()
            val cleanName = name.trim().take(120)
            require(cleanName.isNotEmpty()) { "Product name is required" }
            require(category in ShopConstants.PRODUCT_CATEGORIES) { "Invalid category" }
            require(sellingPrice >= 0.0) { "Selling price must be 0 or higher" }
            val safeDiscount = if (discountPrice in 0.0..sellingPrice) discountPrice else sellingPrice
            require(purchasePrice >= 0.0) { "Purchase price must be 0 or higher" }
            require(stock >= 0L) { "Stock cannot be negative" }

            val batch = db.batch()
            if (existingProductId.isNullOrBlank()) {
                batch.set(
                    productRef,
                    mapOf(
                        "name" to cleanName,
                        "description" to description.trim().take(1000),
                        "category" to category,
                        "sellingPrice" to sellingPrice,
                        "discountPrice" to safeDiscount,
                        "stock" to stock,
                        "imageUrl" to imageUrl.ifBlank { "cat:$category" }.take(150000),
                        "featured" to featured,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    costRef,
                    mapOf(
                        "productId" to productRef.id,
                        "purchasePrice" to purchasePrice,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    productRef,
                    mapOf(
                        "name" to cleanName,
                        "description" to description.trim().take(1000),
                        "category" to category,
                        "sellingPrice" to sellingPrice,
                        "discountPrice" to safeDiscount,
                        "stock" to stock,
                        "imageUrl" to imageUrl.ifBlank { "cat:$category" }.take(150000),
                        "featured" to featured,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val existingCost = costRef.get().await()
                if (existingCost.exists()) {
                    batch.update(
                        costRef,
                        mapOf(
                            "purchasePrice" to purchasePrice,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    batch.set(
                        costRef,
                        mapOf(
                            "productId" to productRef.id,
                            "purchasePrice" to purchasePrice,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStock(productId: String, newStock: Long): Result<Unit> {
        val path = "products/$productId"
        return try {
            requireUserId()
            require(productId.isNotBlank()) { "Invalid product ID" }
            require(newStock >= 0L) { "Stock cannot be negative" }
            db.collection("products").document(productId).update(
                mapOf(
                    "stock" to newStock,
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

    suspend fun deleteProduct(productId: String): Result<Unit> {
        val path = "products/$productId"
        return try {
            requireUserId()
            require(productId.isNotBlank()) { "Invalid product ID" }
            val batch = db.batch()
            batch.delete(db.collection("products").document(productId))
            batch.delete(db.collection("product_costs").document(productId))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveRepairService(
        existingRepairId: String?,
        serviceName: String,
        category: String,
        description: String,
        price: Double,
        estimatedTime: String,
        warranty: String,
        imageUrl: String,
        available: Boolean
    ): Result<Unit> {
        val ref = if (existingRepairId.isNullOrBlank()) {
            db.collection("repairs").document()
        } else {
            db.collection("repairs").document(existingRepairId)
        }
        val path = "repairs/${ref.id}"
        return try {
            requireUserId()
            val cleanName = serviceName.trim().take(120)
            val cleanTime = estimatedTime.trim().take(80)
            require(cleanName.isNotEmpty()) { "Service name is required" }
            require(category in ShopConstants.REPAIR_CATEGORIES) { "Invalid repair category" }
            require(cleanTime.isNotEmpty()) { "Estimated time is required" }
            require(price >= 0.0) { "Price must be 0 or higher" }

            if (existingRepairId.isNullOrBlank()) {
                ref.set(
                    mapOf(
                        "serviceName" to cleanName,
                        "category" to category,
                        "description" to description.trim().take(1000),
                        "price" to price,
                        "estimatedTime" to cleanTime,
                        "warranty" to warranty.trim().take(80),
                        "imageUrl" to imageUrl.ifBlank { "cat:$category" }.take(150000),
                        "available" to available,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "serviceName" to cleanName,
                        "category" to category,
                        "description" to description.trim().take(1000),
                        "price" to price,
                        "estimatedTime" to cleanTime,
                        "warranty" to warranty.trim().take(80),
                        "imageUrl" to imageUrl.ifBlank { "cat:$category" }.take(150000),
                        "available" to available,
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

    suspend fun deleteRepairService(repairId: String): Result<Unit> {
        val path = "repairs/$repairId"
        return try {
            requireUserId()
            db.collection("repairs").document(repairId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveOffer(
        existingOfferId: String?,
        title: String,
        subtitle: String,
        badgeText: String,
        discountPercent: Long,
        code: String,
        active: Boolean
    ): Result<Unit> {
        val ref = if (existingOfferId.isNullOrBlank()) {
            db.collection("offers").document()
        } else {
            db.collection("offers").document(existingOfferId)
        }
        val path = "offers/${ref.id}"
        return try {
            requireUserId()
            val cleanTitle = title.trim().take(120)
            val cleanBadge = badgeText.trim().take(40)
            require(cleanTitle.isNotEmpty()) { "Offer title is required" }
            require(cleanBadge.isNotEmpty()) { "Badge text is required" }

            if (existingOfferId.isNullOrBlank()) {
                ref.set(
                    mapOf(
                        "title" to cleanTitle,
                        "subtitle" to subtitle.trim().take(240),
                        "badgeText" to cleanBadge,
                        "discountPercent" to discountPercent.coerceIn(0L, 100L),
                        "code" to code.trim().uppercase().take(30),
                        "active" to active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "title" to cleanTitle,
                        "subtitle" to subtitle.trim().take(240),
                        "badgeText" to cleanBadge,
                        "discountPercent" to discountPercent.coerceIn(0L, 100L),
                        "code" to code.trim().uppercase().take(30),
                        "active" to active,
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

    suspend fun deleteOffer(offerId: String): Result<Unit> {
        val path = "offers/$offerId"
        return try {
            requireUserId()
            db.collection("offers").document(offerId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatusWithStockSync(orderId: String, newStatus: String): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            require(newStatus in ShopConstants.ORDER_STATUSES) { "Invalid order status" }
            val orderRef = db.collection("orders").document(orderId)

            db.runTransaction { txn ->
                val orderSnap = txn.get(orderRef)
                val order = orderSnap.toObject(ShopOrder::class.java)
                    ?: throw IllegalStateException("Order not found")

                val shouldDeduct = !order.stockDeducted && newStatus in listOf("Confirmed", "Packed", "Delivered")
                val shouldRestore = order.stockDeducted && newStatus == "Cancelled"

                // Read all product docs first before writing in transaction
                val productSnaps = if (shouldDeduct || shouldRestore) {
                    order.items.associate { item ->
                        val pRef = db.collection("products").document(item.productId)
                        item.productId to (pRef to txn.get(pRef))
                    }
                } else {
                    emptyMap()
                }

                if (shouldDeduct) {
                    for (item in order.items) {
                        val pair = productSnaps[item.productId] ?: continue
                        val pSnap = pair.second
                        if (pSnap.exists()) {
                            val currentStock = pSnap.getLong("stock") ?: 0L
                            if (currentStock < item.quantity) {
                                throw IllegalStateException(
                                    "Insufficient stock for ${item.productName}: $currentStock left"
                                )
                            }
                        }
                    }
                    for (item in order.items) {
                        val pair = productSnaps[item.productId] ?: continue
                        if (pair.second.exists()) {
                            val currentStock = pair.second.getLong("stock") ?: 0L
                            txn.update(
                                pair.first,
                                mapOf(
                                    "stock" to (currentStock - item.quantity).coerceAtLeast(0L),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    }
                } else if (shouldRestore) {
                    for (item in order.items) {
                        val pair = productSnaps[item.productId] ?: continue
                        if (pair.second.exists()) {
                            val currentStock = pair.second.getLong("stock") ?: 0L
                            txn.update(
                                pair.first,
                                mapOf(
                                    "stock" to (currentStock + item.quantity).coerceAtMost(100000L),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    }
                }

                val nextStockDeducted = when {
                    shouldDeduct -> true
                    shouldRestore -> false
                    else -> order.stockDeducted
                }

                txn.update(
                    orderRef,
                    mapOf(
                        "status" to newStatus,
                        "stockDeducted" to nextStockDeducted,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateEnquiryStatus(enquiryId: String, status: String): Result<Unit> {
        val path = "enquiries/$enquiryId"
        return try {
            requireUserId()
            require(status in ShopConstants.ENQUIRY_STATUSES) { "Invalid status" }
            db.collection("enquiries").document(enquiryId).update(
                mapOf(
                    "status" to status,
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

    suspend fun saveExpense(
        existingExpenseId: String?,
        title: String,
        category: String,
        amount: Double,
        note: String,
        expenseDateMillis: Long
    ): Result<Unit> {
        val ref = if (existingExpenseId.isNullOrBlank()) {
            db.collection("expenses").document()
        } else {
            db.collection("expenses").document(existingExpenseId)
        }
        val path = "expenses/${ref.id}"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            val cleanCat = category.trim().take(60)
            require(cleanTitle.isNotEmpty()) { "Expense title is required" }
            require(cleanCat.isNotEmpty()) { "Expense category is required" }
            require(amount >= 0.0) { "Amount cannot be negative" }

            if (existingExpenseId.isNullOrBlank()) {
                ref.set(
                    mapOf(
                        "title" to cleanTitle,
                        "category" to cleanCat,
                        "amount" to amount,
                        "note" to note.trim().take(300),
                        "expenseDateMillis" to expenseDateMillis.coerceAtLeast(0L),
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "title" to cleanTitle,
                        "category" to cleanCat,
                        "amount" to amount,
                        "note" to note.trim().take(300),
                        "expenseDateMillis" to expenseDateMillis.coerceAtLeast(0L),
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

    suspend fun deleteExpense(expenseId: String): Result<Unit> {
        val path = "expenses/$expenseId"
        return try {
            requireUserId()
            db.collection("expenses").document(expenseId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun seedSampleCatalogIfNeeded(force: Boolean = false): Result<Boolean> {
        return try {
            requireUserId()
            if (!force) {
                val existingProducts = db.collection("products").limit(1).get().await()
                val existingRepairs = db.collection("repairs").limit(1).get().await()
                if (!existingProducts.isEmpty && !existingRepairs.isEmpty) {
                    return Result.success(false)
                }
            }
            val batch = db.batch()
            for (p in SeedCatalog.sampleProducts) {
                val pRef = db.collection("products").document(p.docId)
                val cRef = db.collection("product_costs").document(p.docId)
                batch.set(
                    pRef,
                    mapOf(
                        "name" to p.name,
                        "description" to p.description,
                        "category" to p.category,
                        "sellingPrice" to p.sellingPrice,
                        "discountPrice" to p.discountPrice,
                        "stock" to p.stock,
                        "imageUrl" to p.imageUrl,
                        "featured" to p.featured,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    cRef,
                    mapOf(
                        "productId" to p.docId,
                        "purchasePrice" to p.purchasePrice,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            for (r in SeedCatalog.sampleRepairs) {
                val rRef = db.collection("repairs").document(r.docId)
                batch.set(
                    rRef,
                    mapOf(
                        "serviceName" to r.serviceName,
                        "category" to r.category,
                        "description" to r.description,
                        "price" to r.price,
                        "estimatedTime" to r.estimatedTime,
                        "warranty" to r.warranty,
                        "imageUrl" to r.imageUrl,
                        "available" to r.available,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            for (o in SeedCatalog.sampleOffers) {
                val oRef = db.collection("offers").document(o.docId)
                batch.set(
                    oRef,
                    mapOf(
                        "title" to o.title,
                        "subtitle" to o.subtitle,
                        "badgeText" to o.badgeText,
                        "discountPercent" to o.discountPercent,
                        "code" to o.code,
                        "active" to o.active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "seed_catalog")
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
