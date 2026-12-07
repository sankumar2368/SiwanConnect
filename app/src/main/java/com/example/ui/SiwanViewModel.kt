package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class PrimaryTab {
    HOME,
    MARKET,
    COMMUNITY,
    CHATS,
    PROFILE
}

enum class SubDestination {
    NONE,
    WEATHER_DETAIL,
    AGRICULTURE_HUB,
    NOTICES_BOARD,
    SERVICES_DIRECTORY,
    CART_CHECKOUT,
    CUSTOMER_ORDERS,
    SHOPKEEPER_DASHBOARD,
    MODERATOR_ADMIN_PANEL
}

class SiwanViewModel(
    private val siwanRepo: SiwanRepository,
    private val communityRepo: CommunityRepository,
    private val weatherRepo: WeatherRepository,
    val currentUserId: String,
    val currentUserEmail: String?
) : ViewModel() {

    private val _language = MutableStateFlow(AppLanguage.ENGLISH)
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _selectedVillage = MutableStateFlow(SIWAN_VILLAGES.first())
    val selectedVillage: StateFlow<VillageLocation> = _selectedVillage.asStateFlow()

    private val _showDemoSampleData = MutableStateFlow(true)
    val showDemoSampleData: StateFlow<Boolean> = _showDemoSampleData.asStateFlow()

    private val _activeTab = MutableStateFlow(PrimaryTab.HOME)
    val activeTab: StateFlow<PrimaryTab> = _activeTab.asStateFlow()

    private val _subDestination = MutableStateFlow(SubDestination.NONE)
    val subDestination: StateFlow<SubDestination> = _subDestination.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _weatherState = MutableStateFlow<WeatherSnapshot?>(null)
    val weatherState: StateFlow<WeatherSnapshot?> = _weatherState.asStateFlow()

    private val _weatherLoading = MutableStateFlow(false)
    val weatherLoading: StateFlow<Boolean> = _weatherLoading.asStateFlow()

    // Single-shop cart state
    private val _cartShop = MutableStateFlow<Shop?>(null)
    val cartShop: StateFlow<Shop?> = _cartShop.asStateFlow()

    private val _cartItems = MutableStateFlow<List<CartItem>>(emptyList())
    val cartItems: StateFlow<List<CartItem>> = _cartItems.asStateFlow()

    // Selected chat thread
    private val _selectedThread = MutableStateFlow<ChatThread?>(null)
    val selectedThread: StateFlow<ChatThread?> = _selectedThread.asStateFlow()

    // User profile flow
    val userProfile: StateFlow<UserProfile?> = siwanRepo.observeCurrentUserProfile(currentUserId)
        .catch { e ->
            val fsError = generateSequence(e) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsError == null && e is CancellationException) throw e
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    // Live Approved Shops + optional labelled sample shops
    private val liveApprovedShops: StateFlow<List<Shop>> = siwanRepo.observeApprovedShops()
        .catch { e ->
            val fsError = generateSequence(e) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsError == null && e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val shops: StateFlow<List<Shop>> = combine(liveApprovedShops, _showDemoSampleData) { live, demo ->
        if (demo) live + DemoSeedData.sampleShops else live
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DemoSeedData.sampleShops)

    val myShops: StateFlow<List<Shop>> = siwanRepo.observeMyShops(currentUserId)
        .catch { e ->
            val fsError = generateSequence(e) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsError == null && e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Live Products + optional labelled sample products
    private val liveProducts: StateFlow<List<Product>> = siwanRepo.observeAvailableProducts()
        .catch { e ->
            val fsError = generateSequence(e) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsError == null && e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val products: StateFlow<List<Product>> = combine(liveProducts, _showDemoSampleData) { live, demo ->
        if (demo) live + DemoSeedData.sampleProducts else live
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DemoSeedData.sampleProducts)

    val myShopProducts: StateFlow<List<Product>> = siwanRepo.observeMyShopProducts(currentUserId)
        .catch { e ->
            val fsError = generateSequence(e) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsError == null && e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Customer & Shopkeeper Orders
    val customerOrders: StateFlow<List<Order>> = siwanRepo.observeCustomerOrders(currentUserId)
        .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
        .catch { e ->
            val fsError = generateSequence(e) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsError == null && e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val shopOwnerOrders: StateFlow<List<Order>> = siwanRepo.observeShopOwnerOrders(currentUserId)
        .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
        .catch { e ->
            val fsError = generateSequence(e) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsError == null && e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Community Posts
    private val livePosts: StateFlow<List<CommunityPost>> = communityRepo.observePublishedPosts()
        .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
        .catch { e ->
            val fsError = generateSequence(e) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsError == null && e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val posts: StateFlow<List<CommunityPost>> = combine(livePosts, _showDemoSampleData) { live, demo ->
        val combined = if (demo) live + DemoSeedData.samplePosts else live
        combined.sortedWith(compareByDescending<CommunityPost> { it.pinned }.thenByDescending { it.createdAt ?: Timestamp(0, 0) })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DemoSeedData.samplePosts)

    // Chat Threads
    private val myChatThreads: StateFlow<List<ChatThread>> = communityRepo.observeMyChatThreads(currentUserId)
        .catch { e ->
            val fsError = generateSequence(e) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsError == null && e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val publicGroupThreads: StateFlow<List<ChatThread>> = communityRepo.observePublicGroupChats()
        .catch { e ->
            val fsError = generateSequence(e) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsError == null && e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val chatThreads: StateFlow<List<ChatThread>> = combine(myChatThreads, publicGroupThreads) { mine, pub ->
        (mine + pub).distinctBy { it.id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Notices
    private val liveNotices: StateFlow<List<LocalNotice>> = _selectedVillage
        .flatMapLatest { village -> communityRepo.observeNotices(village.nameEn) }
        .catch { e ->
            val fsError = generateSequence(e) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsError == null && e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val notices: StateFlow<List<LocalNotice>> = combine(liveNotices, _showDemoSampleData) { live, demo ->
        if (demo) live + DemoSeedData.sampleNotices else live
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DemoSeedData.sampleNotices)

    // Mandi Prices
    private val liveMandiPrices: StateFlow<List<MandiPrice>> = _selectedVillage
        .flatMapLatest { village -> communityRepo.observeMandiPrices(village.nameEn) }
        .catch { e ->
            val fsError = generateSequence(e) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsError == null && e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val mandiPrices: StateFlow<List<MandiPrice>> = combine(liveMandiPrices, _showDemoSampleData) { live, demo ->
        if (demo) live + DemoSeedData.sampleMandiPrices else live
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DemoSeedData.sampleMandiPrices)

    // Services Directory
    private val liveServices: StateFlow<List<ServiceListing>> = communityRepo.observeVerifiedServices()
        .catch { e ->
            val fsError = generateSequence(e) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsError == null && e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val services: StateFlow<List<ServiceListing>> = combine(liveServices, _showDemoSampleData) { live, demo ->
        if (demo) live + DemoSeedData.sampleServices else live
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DemoSeedData.sampleServices)

    // User's Reports
    val myReports: StateFlow<List<IssueReport>> = communityRepo.observeMyReports(currentUserId)
        .catch { e ->
            val fsError = generateSequence(e) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsError == null && e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        viewModelScope.launch {
            siwanRepo.ensureUserProfileInitialized()
        }
        refreshWeather(force = false)
    }

    fun isSuperAdmin(): Boolean {
        val role = userProfile.value?.role
        return role == "super_admin" || siwanRepo.isBootstrapSuperAdminEmail(currentUserEmail)
    }

    fun isModeratorOrAdmin(): Boolean {
        val role = userProfile.value?.role
        return isSuperAdmin() || role == "moderator"
    }

    fun setLanguage(lang: AppLanguage) {
        _language.value = lang
    }

    fun selectVillage(village: VillageLocation) {
        _selectedVillage.value = village
        refreshWeather(force = false)
    }

    fun toggleDemoSampleData(enabled: Boolean) {
        _showDemoSampleData.value = enabled
    }

    fun selectPrimaryTab(tab: PrimaryTab) {
        _activeTab.value = tab
        _subDestination.value = SubDestination.NONE
    }

    fun openSubDestination(dest: SubDestination) {
        _subDestination.value = dest
    }

    fun navigateBackToTab() {
        if (_selectedThread.value != null) {
            _selectedThread.value = null
        } else {
            _subDestination.value = SubDestination.NONE
        }
    }

    fun dismissBanner() {
        _statusBanner.value = null
    }

    fun postBanner(msg: String) {
        _statusBanner.value = msg
    }

    fun refreshWeather(force: Boolean) {
        viewModelScope.launch {
            _weatherLoading.value = true
            val res = weatherRepo.fetchVillageWeather(_selectedVillage.value, forceRefresh = force)
            res.onSuccess { snapshot ->
                _weatherState.value = snapshot
            }.onFailure { err ->
                _statusBanner.value = "Weather sync unavailable (${err.localizedMessage ?: "Network error"})."
            }
            _weatherLoading.value = false
        }
    }

    // Single-shop Cart Management
    fun addToCart(product: Product, shop: Shop) {
        val currentCartShop = _cartShop.value
        if (currentCartShop != null && currentCartShop.id != shop.id && _cartItems.value.isNotEmpty()) {
            _statusBanner.value = "Single-Shop Rule: Cart cleared from ${currentCartShop.name} to add items from ${shop.name}."
            _cartItems.value = listOf(CartItem(product, 1))
            _cartShop.value = shop
            return
        }
        _cartShop.value = shop
        val existingList = _cartItems.value.toMutableList()
        val idx = existingList.indexOfFirst { it.product.id == product.id }
        if (idx >= 0) {
            val current = existingList[idx]
            existingList[idx] = current.copy(quantity = current.quantity + 1)
        } else {
            existingList.add(CartItem(product, 1))
        }
        _cartItems.value = existingList
        _statusBanner.value = "Added ${product.name} to cart (${existingList.sumOf { it.quantity }} items)"
    }

    fun updateCartQuantity(productId: String, delta: Int) {
        val list = _cartItems.value.toMutableList()
        val idx = list.indexOfFirst { it.product.id == productId }
        if (idx >= 0) {
            val newQty = list[idx].quantity + delta
            if (newQty <= 0) {
                list.removeAt(idx)
            } else {
                list[idx] = list[idx].copy(quantity = newQty)
            }
            _cartItems.value = list
            if (list.isEmpty()) {
                _cartShop.value = null
            }
        }
    }

    fun clearCart() {
        _cartItems.value = emptyList()
        _cartShop.value = null
    }

    fun placeOrder(
        fulfillmentType: String,
        deliveryAddress: String,
        deliveryInstructions: String,
        paymentMethod: String,
        upiTransactionRef: String,
        onOrderCreated: (String) -> Unit
    ) {
        val shop = _cartShop.value ?: return
        val items = _cartItems.value
        if (items.isEmpty()) return
        val profile = userProfile.value
        val customerName = profile?.fullName?.takeIf { it.isNotBlank() } ?: "Siwan Resident"
        val customerPhone = profile?.phone ?: ""

        viewModelScope.launch {
            val res = siwanRepo.placeOrder(
                customerName = customerName,
                customerPhone = customerPhone,
                shop = shop,
                cartItems = items,
                fulfillmentType = fulfillmentType,
                deliveryAddress = deliveryAddress,
                deliveryInstructions = deliveryInstructions,
                paymentMethod = paymentMethod,
                upiTransactionRef = upiTransactionRef
            )
            res.onSuccess { orderNum ->
                clearCart()
                _statusBanner.value = "Order $orderNum placed with ${shop.name}!"
                onOrderCreated(orderNum)
                _subDestination.value = SubDestination.CUSTOMER_ORDERS
            }.onFailure { e ->
                _statusBanner.value = "Could not place order: ${e.localizedMessage}"
            }
        }
    }

    fun submitUtrClaim(order: Order, utr: String, note: String) {
        viewModelScope.launch {
            val res = siwanRepo.submitCustomerUpiUtrClaim(order, utr, note)
            res.onSuccess {
                _statusBanner.value = "Submitted UPI Reference ($utr) for shopkeeper verification."
            }.onFailure { e ->
                _statusBanner.value = "Failed to submit UTR: ${e.localizedMessage}"
            }
        }
    }

    fun cancelCustomerOrder(order: Order, reason: String) {
        viewModelScope.launch {
            val res = siwanRepo.cancelOrderByCustomer(order, reason)
            res.onSuccess {
                _statusBanner.value = "Order ${order.orderNumber} cancelled."
            }.onFailure { e ->
                _statusBanner.value = "Could not cancel order: ${e.localizedMessage}"
            }
        }
    }

    fun updateOrderByShopkeeper(
        order: Order,
        newOrderStatus: String,
        newPaymentStatus: String,
        statusReason: String,
        estimatedTime: String,
        paymentNote: String
    ) {
        viewModelScope.launch {
            val res = siwanRepo.updateOrderByShopkeeper(
                order = order,
                newOrderStatus = newOrderStatus,
                newPaymentStatus = newPaymentStatus,
                statusReason = statusReason,
                estimatedDeliveryTime = estimatedTime,
                paymentNote = paymentNote
            )
            res.onSuccess {
                _statusBanner.value = "Order ${order.orderNumber} updated to $newOrderStatus ($newPaymentStatus)."
            }.onFailure { e ->
                _statusBanner.value = "Order update failed: ${e.localizedMessage}"
            }
        }
    }

    fun registerNewShop(
        name: String,
        category: String,
        description: String,
        address: String,
        village: String,
        phone: String,
        openingHours: String,
        deliveryCharge: Double,
        minOrderAmount: Double,
        upiId: String,
        upiPayeeName: String
    ) {
        val ownerName = userProfile.value?.fullName ?: "Shopkeeper"
        viewModelScope.launch {
            val res = siwanRepo.registerShop(
                ownerName = ownerName,
                name = name,
                category = category,
                description = description,
                address = address,
                village = village,
                phone = phone,
                openingHours = openingHours,
                deliveryAvailable = true,
                pickupAvailable = true,
                deliveryRadiusKm = 5.0,
                deliveryCharge = deliveryCharge,
                minOrderAmount = minOrderAmount,
                upiId = upiId,
                upiPayeeName = upiPayeeName,
                isSuperAdmin = isSuperAdmin()
            )
            res.onSuccess {
                _statusBanner.value = if (isSuperAdmin()) {
                    "Shop '$name' registered and approved!"
                } else {
                    "Shop '$name' submitted for Admin approval."
                }
            }.onFailure { e ->
                _statusBanner.value = "Shop registration error: ${e.localizedMessage}"
            }
        }
    }

    fun addShopProduct(
        shop: Shop,
        name: String,
        category: String,
        description: String,
        priceInr: Double,
        unit: String,
        stockCount: Long
    ) {
        viewModelScope.launch {
            val res = siwanRepo.addProduct(
                shopId = shop.id,
                shopName = shop.name,
                village = shop.village,
                name = name,
                category = category,
                description = description,
                priceInr = priceInr,
                unit = unit,
                stockCount = stockCount
            )
            res.onSuccess {
                _statusBanner.value = "Product '$name' added to ${shop.name}!"
            }.onFailure { e ->
                _statusBanner.value = "Could not add product: ${e.localizedMessage}"
            }
        }
    }

    fun toggleProductStock(product: Product) {
        viewModelScope.launch {
            siwanRepo.toggleProductAvailability(product.id, !product.available, product.stockCount)
        }
    }

    fun approveOrRejectShopAsAdmin(shopId: String, approvalStatus: String) {
        viewModelScope.launch {
            val res = siwanRepo.updateShopApprovalStatus(shopId, approvalStatus)
            res.onSuccess {
                _statusBanner.value = "Shop status updated to $approvalStatus."
            }.onFailure { e ->
                _statusBanner.value = "Admin update failed: ${e.localizedMessage}"
            }
        }
    }

    fun createCommunityPost(category: String, content: String, officialAnnouncement: Boolean, pinned: Boolean) {
        val authorName = userProfile.value?.fullName ?: "Siwan Resident"
        val village = _selectedVillage.value.nameEn
        viewModelScope.launch {
            val res = communityRepo.createPost(
                authorName = authorName,
                village = village,
                category = category,
                content = content,
                officialAnnouncement = officialAnnouncement && isModeratorOrAdmin(),
                pinned = pinned && isModeratorOrAdmin()
            )
            res.onSuccess {
                _statusBanner.value = "Post published to $village Chaupal!"
            }.onFailure { e ->
                _statusBanner.value = "Could not publish post: ${e.localizedMessage}"
            }
        }
    }

    fun likeCommunityPost(post: CommunityPost) {
        if (post.sampleRecord) {
            _statusBanner.value = "Sample post preview liked! Publish a real post to persist likes in Firestore."
            return
        }
        viewModelScope.launch {
            communityRepo.likePost(post)
        }
    }

    fun addPostComment(post: CommunityPost, text: String) {
        if (post.sampleRecord) {
            _statusBanner.value = "Sample post preview: create a live community post to add real comments."
            return
        }
        val authorName = userProfile.value?.fullName ?: "Resident"
        viewModelScope.launch {
            val res = communityRepo.addComment(post, authorName, text)
            res.onSuccess {
                _statusBanner.value = "Comment added!"
            }.onFailure { e ->
                _statusBanner.value = "Comment failed: ${e.localizedMessage}"
            }
        }
    }

    fun deleteCommunityPost(post: CommunityPost) {
        if (post.sampleRecord) return
        viewModelScope.launch {
            communityRepo.deletePost(post.id)
        }
    }

    fun openChatThread(thread: ChatThread?) {
        _selectedThread.value = thread
    }

    fun createNewChatGroup(name: String, description: String, publicGroup: Boolean) {
        val creatorName = userProfile.value?.fullName ?: "Resident"
        val village = _selectedVillage.value.nameEn
        viewModelScope.launch {
            val res = communityRepo.createChatThread(
                name = name,
                description = description,
                village = village,
                groupChat = true,
                publicGroup = publicGroup,
                creatorName = creatorName
            )
            res.onSuccess {
                _statusBanner.value = "Created group '$name'!"
            }.onFailure { e ->
                _statusBanner.value = "Failed to create chat group: ${e.localizedMessage}"
            }
        }
    }

    fun joinAndOpenChatThread(thread: ChatThread) {
        viewModelScope.launch {
            if (currentUserId !in thread.memberUids) {
                communityRepo.joinPublicGroup(thread)
            }
            _selectedThread.value = thread.copy(memberUids = (thread.memberUids + currentUserId).distinct())
        }
    }

    fun observeMessagesForThread(threadId: String): Flow<List<ChatMessage>> {
        return communityRepo.observeThreadMessages(threadId, currentUserId)
            .map { list -> list.sortedBy { it.createdAt ?: Timestamp(0, 0) } }
            .catch { e ->
                val fsError = generateSequence(e) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsError == null && e is CancellationException) throw e
                emit(emptyList())
            }
    }

    fun sendChatMessage(thread: ChatThread, text: String) {
        val senderName = userProfile.value?.fullName ?: "Resident"
        viewModelScope.launch {
            val res = communityRepo.sendTextMessage(thread, senderName, text)
            res.onFailure { e ->
                _statusBanner.value = "Could not send message: ${e.localizedMessage}"
            }
        }
    }

    fun submitMandiRate(commodity: String, marketName: String, priceInr: Double, unit: String, sourceLabel: String) {
        val contributorName = userProfile.value?.fullName ?: "Farmer"
        val village = _selectedVillage.value.nameEn
        viewModelScope.launch {
            val res = communityRepo.submitMandiPrice(
                contributorName = contributorName,
                commodity = commodity,
                marketName = marketName,
                village = village,
                priceInr = priceInr,
                unit = unit,
                sourceLabel = sourceLabel
            )
            res.onSuccess {
                _statusBanner.value = "Mandi price for $commodity submitted!"
            }.onFailure { e ->
                _statusBanner.value = "Could not submit mandi price: ${e.localizedMessage}"
            }
        }
    }

    fun createLocalNotice(title: String, body: String, category: String, priority: String, expiryDateText: String) {
        val authorName = userProfile.value?.fullName ?: "Gram Desk"
        val village = _selectedVillage.value.nameEn
        viewModelScope.launch {
            val safePriority = if (priority == "emergency" && !isModeratorOrAdmin()) "high" else priority
            val res = communityRepo.publishNotice(
                authorName = authorName,
                title = title,
                body = body,
                category = category,
                village = village,
                priority = safePriority,
                expiryDateText = expiryDateText
            )
            res.onSuccess {
                _statusBanner.value = "Public notice '$title' posted for $village!"
            }.onFailure { e ->
                _statusBanner.value = "Failed to post notice: ${e.localizedMessage}"
            }
        }
    }

    fun submitServiceDirectoryEntry(
        name: String,
        category: String,
        description: String,
        address: String,
        publicPhone: String,
        openingHours: String
    ) {
        val village = _selectedVillage.value.nameEn
        viewModelScope.launch {
            val res = communityRepo.submitServiceListing(
                name = name,
                category = category,
                description = description,
                village = village,
                address = address,
                publicPhone = publicPhone,
                openingHours = openingHours,
                isAdminOrMod = isModeratorOrAdmin()
            )
            res.onSuccess {
                _statusBanner.value = if (isModeratorOrAdmin()) {
                    "Service listing '$name' published!"
                } else {
                    "Service listing '$name' submitted for admin verification."
                }
            }.onFailure { e ->
                _statusBanner.value = "Service submission failed: ${e.localizedMessage}"
            }
        }
    }

    fun submitCivicOrContentReport(
        reportType: String,
        targetType: String,
        targetId: String,
        category: String,
        description: String,
        locationText: String
    ) {
        val reporterName = userProfile.value?.fullName ?: "Resident"
        val village = _selectedVillage.value.nameEn
        viewModelScope.launch {
            val res = communityRepo.submitReport(
                reporterName = reporterName,
                reportType = reportType,
                targetType = targetType,
                targetId = targetId,
                category = category,
                village = village,
                description = description,
                locationText = locationText
            )
            res.onSuccess {
                _statusBanner.value = "Report submitted ($category). You can track its status in Profile."
            }.onFailure { e ->
                _statusBanner.value = "Failed to submit report: ${e.localizedMessage}"
            }
        }
    }

    fun saveUserProfileSettings(
        fullName: String,
        phone: String,
        village: String,
        about: String,
        publicProfile: Boolean,
        defaultAddressText: String,
        defaultAddressLat: Double,
        defaultAddressLng: Double,
        requestAccountDeletion: Boolean = false
    ) {
        viewModelScope.launch {
            val status = if (requestAccountDeletion) "deletion_requested" else "active"
            val res = siwanRepo.updateUserProfile(
                fullName = fullName,
                phone = phone,
                village = village,
                about = about,
                publicProfile = publicProfile,
                defaultAddressText = defaultAddressText,
                defaultAddressLat = defaultAddressLat,
                defaultAddressLng = defaultAddressLng,
                accountStatus = status
            )
            res.onSuccess {
                _statusBanner.value = if (requestAccountDeletion) {
                    "Account deletion request recorded."
                } else {
                    "Profile & private delivery address saved!"
                }
            }.onFailure { e ->
                _statusBanner.value = "Could not update profile: ${e.localizedMessage}"
            }
        }
    }

    fun observeAllShopsForAdminFlow(): Flow<List<Shop>> {
        return siwanRepo.observeAllShopsForAdmin()
            .catch { e ->
                val fsError = generateSequence(e) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsError == null && e is CancellationException) throw e
                emit(emptyList())
            }
    }
}
