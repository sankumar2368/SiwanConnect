package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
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
import java.util.Date

class SiwanRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun isBootstrapSuperAdminEmail(email: String?): Boolean {
        return email?.trim()?.equals("sandeepk.desk@gmail.com", ignoreCase = true) == true
    }

    // 1. User Profile Operations
    fun observeCurrentUserProfile(uid: String): Flow<UserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfileInitialized(): Result<UserProfile> {
        var docPath = "users/unauthenticated"
        return try {
            val user = auth.currentUser ?: error("Not signed in")
            val uid = user.uid
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfile(id = uid, userId = uid)
                Result.success(existing)
            } else {
                val initialRole = if (isBootstrapSuperAdminEmail(user.email)) "super_admin" else "customer"
                val fullName = user.displayName?.takeIf { it.isNotBlank() }?.take(100) ?: "Siwan Resident"
                val email = (user.email ?: "").take(150)
                val payload = mapOf(
                    "userId" to uid,
                    "fullName" to fullName,
                    "email" to email,
                    "phone" to "",
                    "village" to "Dhobwaliya",
                    "about" to "Resident of Dhobwaliya, Siwan",
                    "role" to initialRole,
                    "accountStatus" to "active",
                    "publicProfile" to true,
                    "defaultAddressText" to "Main Tola, Dhobwaliya, Siwan (841226)",
                    "defaultAddressLat" to 26.2245,
                    "defaultAddressLng" to 84.3612,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                Result.success(
                    UserProfile(
                        id = uid,
                        userId = uid,
                        fullName = fullName,
                        email = email,
                        village = "Dhobwaliya",
                        role = initialRole,
                        defaultAddressText = "Main Tola, Dhobwaliya, Siwan (841226)"
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        fullName: String,
        phone: String,
        village: String,
        about: String,
        publicProfile: Boolean,
        defaultAddressText: String,
        defaultAddressLat: Double,
        defaultAddressLng: Double,
        accountStatus: String = "active"
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "fullName" to fullName.trim().take(100).ifEmpty { "Resident" },
                    "phone" to phone.trim().take(25),
                    "village" to village.trim().take(80).ifEmpty { "Dhobwaliya" },
                    "about" to about.trim().take(500),
                    "accountStatus" to accountStatus,
                    "publicProfile" to publicProfile,
                    "defaultAddressText" to defaultAddressText.trim().take(400),
                    "defaultAddressLat" to defaultAddressLat,
                    "defaultAddressLng" to defaultAddressLng,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // 2. Shops & Products
    fun observeApprovedShops(): Flow<List<Shop>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("shops")
                .whereEqualTo("approvalStatus", "approved")
                .snapshots()
                .map { snap -> snap.toObjects(Shop::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, "shops")
                    }
                    throw error
                }
        )
    }

    fun observeMyShops(ownerId: String): Flow<List<Shop>> = flow {
        emitAll(
            db.collection("shops")
                .whereEqualTo("ownerId", ownerId)
                .snapshots()
                .map { snap -> snap.toObjects(Shop::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == ownerId) {
                        handleFirestoreError(ex, OperationType.LIST, "shops")
                    }
                    throw error
                }
        )
    }

    fun observeAllShopsForAdmin(): Flow<List<Shop>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("shops")
                .snapshots()
                .map { snap -> snap.toObjects(Shop::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, "shops")
                    }
                    throw error
                }
        )
    }

    suspend fun registerShop(
        ownerName: String,
        name: String,
        category: String,
        description: String,
        address: String,
        village: String,
        phone: String,
        openingHours: String,
        deliveryAvailable: Boolean,
        pickupAvailable: Boolean,
        deliveryRadiusKm: Double,
        deliveryCharge: Double,
        minOrderAmount: Double,
        upiId: String,
        upiPayeeName: String,
        isSuperAdmin: Boolean
    ): Result<Unit> {
        var docPath = "shops"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("shops").document()
            docPath = docRef.path
            val payload = mapOf(
                "ownerId" to uid,
                "ownerName" to ownerName.trim().take(100).ifEmpty { "Shopkeeper" },
                "name" to name.trim().take(120),
                "category" to category.trim().take(60),
                "description" to description.trim().take(600),
                "address" to address.trim().take(300),
                "village" to village.trim().take(80),
                "phone" to phone.trim().take(25),
                "openingHours" to openingHours.trim().take(100),
                "deliveryAvailable" to deliveryAvailable,
                "pickupAvailable" to pickupAvailable,
                "deliveryRadiusKm" to deliveryRadiusKm.coerceIn(0.0, 100.0),
                "deliveryCharge" to deliveryCharge.coerceIn(0.0, 5000.0),
                "minOrderAmount" to minOrderAmount.coerceIn(0.0, 50000.0),
                "upiId" to upiId.trim().take(120),
                "upiPayeeName" to upiPayeeName.trim().take(120),
                "operatingStatus" to "open",
                "approvalStatus" to if (isSuperAdmin) "approved" else "pending",
                "rating" to 4.7,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateShopApprovalStatus(shopId: String, approvalStatus: String, operatingStatus: String = "open"): Result<Unit> {
        var docPath = "shops/$shopId"
        return try {
            requireUserId()
            val docRef = db.collection("shops").document(shopId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "approvalStatus" to approvalStatus,
                    "operatingStatus" to operatingStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeAvailableProducts(): Flow<List<Product>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("products")
                .whereEqualTo("available", true)
                .snapshots()
                .map { snap -> snap.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, "products")
                    }
                    throw error
                }
        )
    }

    fun observeMyShopProducts(ownerId: String): Flow<List<Product>> = flow {
        emitAll(
            db.collection("products")
                .whereEqualTo("ownerId", ownerId)
                .snapshots()
                .map { snap -> snap.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == ownerId) {
                        handleFirestoreError(ex, OperationType.LIST, "products")
                    }
                    throw error
                }
        )
    }

    suspend fun addProduct(
        shopId: String,
        shopName: String,
        village: String,
        name: String,
        category: String,
        description: String,
        priceInr: Double,
        unit: String,
        stockCount: Long
    ): Result<Unit> {
        var docPath = "products"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("products").document()
            docPath = docRef.path
            val payload = mapOf(
                "shopId" to shopId,
                "shopName" to shopName.trim().take(120),
                "ownerId" to uid,
                "village" to village.trim().take(80),
                "name" to name.trim().take(120),
                "category" to category.trim().take(60),
                "description" to description.trim().take(500),
                "priceInr" to priceInr.coerceIn(1.0, 500000.0),
                "unit" to unit.trim().take(30),
                "stockCount" to stockCount.coerceIn(0L, 100000L),
                "available" to (stockCount > 0),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleProductAvailability(productId: String, available: Boolean, stockCount: Long): Result<Unit> {
        var docPath = "products/$productId"
        return try {
            requireUserId()
            val docRef = db.collection("products").document(productId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "available" to available,
                    "stockCount" to stockCount.coerceIn(0L, 100000L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // 3. Orders & UPI/COD Verification
    fun observeCustomerOrders(customerId: String): Flow<List<Order>> = flow {
        emitAll(
            db.collection("orders")
                .whereEqualTo("customerId", customerId)
                .snapshots()
                .map { snap -> snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == customerId) {
                        handleFirestoreError(ex, OperationType.LIST, "orders")
                    }
                    throw error
                }
        )
    }

    fun observeShopOwnerOrders(shopOwnerId: String): Flow<List<Order>> = flow {
        emitAll(
            db.collection("orders")
                .whereEqualTo("shopOwnerId", shopOwnerId)
                .snapshots()
                .map { snap -> snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == shopOwnerId) {
                        handleFirestoreError(ex, OperationType.LIST, "orders")
                    }
                    throw error
                }
        )
    }

    suspend fun placeOrder(
        customerName: String,
        customerPhone: String,
        shop: Shop,
        cartItems: List<CartItem>,
        fulfillmentType: String,
        deliveryAddress: String,
        deliveryInstructions: String,
        paymentMethod: String,
        upiTransactionRef: String
    ): Result<String> {
        var docPath = "orders"
        return try {
            val uid = requireUserId()
            require(cartItems.isNotEmpty()) { "Cart cannot be empty" }
            val docRef = db.collection("orders").document()
            docPath = docRef.path
            val subtotal = cartItems.sumOf { it.lineTotalInr }
            val deliveryCharge = if (fulfillmentType == "home_delivery") shop.deliveryCharge else 0.0
            val finalAmount = (subtotal + deliveryCharge).coerceAtLeast(1.0)
            val totalItemCount = cartItems.sumOf { it.quantity }.toLong().coerceAtLeast(1L)
            val summary = cartItems.joinToString(", ") { "${it.product.name} (${it.quantity} ${it.product.unit})" }.take(2000)
            val orderNum = "SWN-${(System.currentTimeMillis() % 1000000)}"
            val nowLabel = IndianFormatters.formatDateIst(null)
            val initialPaymentStatus = when {
                paymentMethod == "cod" -> "pending_collection"
                upiTransactionRef.isNotBlank() -> "customer_claimed_paid"
                else -> "pending"
            }
            val historyLog = "$nowLabel: Order $orderNum placed by $customerName ($paymentMethod)"

            val payload = mapOf(
                "orderNumber" to orderNum,
                "customerId" to uid,
                "customerName" to customerName.trim().take(100).ifEmpty { "Customer" },
                "customerPhone" to customerPhone.trim().take(25),
                "shopId" to shop.id,
                "shopName" to shop.name.take(120),
                "shopOwnerId" to shop.ownerId,
                "village" to shop.village.take(80),
                "itemsSummary" to summary,
                "itemCount" to totalItemCount,
                "subtotalInr" to subtotal,
                "deliveryChargeInr" to deliveryCharge,
                "discountInr" to 0.0,
                "finalAmountInr" to finalAmount,
                "fulfillmentType" to fulfillmentType,
                "deliveryAddress" to deliveryAddress.trim().take(400),
                "deliveryInstructions" to deliveryInstructions.trim().take(400),
                "orderStatus" to "placed",
                "statusReason" to "",
                "estimatedDeliveryTime" to "45 mins",
                "paymentMethod" to paymentMethod,
                "paymentStatus" to initialPaymentStatus,
                "upiTransactionRef" to upiTransactionRef.trim().take(80),
                "paymentNote" to if (upiTransactionRef.isNotBlank()) "Customer submitted UTR: ${upiTransactionRef.trim()}" else "",
                "statusHistoryLog" to historyLog.take(4000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(orderNum)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitCustomerUpiUtrClaim(order: Order, utr: String, note: String): Result<Unit> {
        var docPath = "orders/${order.id}"
        return try {
            requireUserId()
            val docRef = db.collection("orders").document(order.id)
            docPath = docRef.path
            val nowLabel = IndianFormatters.formatDateIst(null)
            val appendedHistory = "${order.statusHistoryLog}\n$nowLabel: Customer claimed UPI payment (UTR: ${utr.trim()})".take(4000)
            docRef.update(
                mapOf(
                    "upiTransactionRef" to utr.trim().take(80),
                    "paymentStatus" to "customer_claimed_paid",
                    "paymentNote" to note.trim().take(400),
                    "orderStatus" to order.orderStatus,
                    "statusReason" to order.statusReason,
                    "statusHistoryLog" to appendedHistory,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun cancelOrderByCustomer(order: Order, reason: String): Result<Unit> {
        var docPath = "orders/${order.id}"
        return try {
            requireUserId()
            val docRef = db.collection("orders").document(order.id)
            docPath = docRef.path
            val nowLabel = IndianFormatters.formatDateIst(null)
            val appendedHistory = "${order.statusHistoryLog}\n$nowLabel: Cancelled by customer ($reason)".take(4000)
            docRef.update(
                mapOf(
                    "upiTransactionRef" to order.upiTransactionRef,
                    "paymentStatus" to order.paymentStatus,
                    "paymentNote" to order.paymentNote,
                    "orderStatus" to "cancelled",
                    "statusReason" to reason.trim().take(400),
                    "statusHistoryLog" to appendedHistory,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateOrderByShopkeeper(
        order: Order,
        newOrderStatus: String,
        newPaymentStatus: String,
        statusReason: String,
        estimatedDeliveryTime: String,
        paymentNote: String
    ): Result<Unit> {
        var docPath = "orders/${order.id}"
        return try {
            requireUserId()
            val docRef = db.collection("orders").document(order.id)
            docPath = docRef.path
            val nowLabel = IndianFormatters.formatDateIst(null)
            val appendedHistory = "${order.statusHistoryLog}\n$nowLabel: Shop updated status -> $newOrderStatus | Payment -> $newPaymentStatus".take(4000)
            docRef.update(
                mapOf(
                    "orderStatus" to newOrderStatus,
                    "statusReason" to statusReason.trim().take(400),
                    "estimatedDeliveryTime" to estimatedDeliveryTime.trim().take(100),
                    "paymentStatus" to newPaymentStatus,
                    "paymentNote" to paymentNote.trim().take(400),
                    "statusHistoryLog" to appendedHistory,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
