package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel. initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.*
import com.example.ui.*
import com.example.ui.theme.MyApplicationTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                SiwanConnectAppNavigation()
            }
        }
    }
}

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
fun SiwanConnectAppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            SiwanConnectMainShell(
                currentUserId = user.uid,
                currentUserEmail = user.email
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiwanConnectMainShell(
    currentUserId: String,
    currentUserEmail: String?
) {
    val viewModel: SiwanViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                SiwanViewModel(
                    siwanRepo = SiwanRepository(db),
                    communityRepo = CommunityRepository(db),
                    weatherRepo = WeatherRepository(),
                    currentUserId = currentUserId,
                    currentUserEmail = currentUserEmail
                )
            }
        }
    )

    val lang by viewModel.language.collectAsStateWithLifecycle()
    val selectedVillage by viewModel.selectedVillage.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val subDestination by viewModel.subDestination.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val showDemoSample by viewModel.showDemoSampleData.collectAsStateWithLifecycle()

    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val weather by viewModel.weatherState.collectAsStateWithLifecycle()
    val weatherLoading by viewModel.weatherLoading.collectAsStateWithLifecycle()
    val shops by viewModel.shops.collectAsStateWithLifecycle()
    val myShops by viewModel.myShops.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val myShopProducts by viewModel.myShopProducts.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val cartShop by viewModel.cartShop.collectAsStateWithLifecycle()
    val customerOrders by viewModel.customerOrders.collectAsStateWithLifecycle()
    val shopOwnerOrders by viewModel.shopOwnerOrders.collectAsStateWithLifecycle()
    val posts by viewModel.posts.collectAsStateWithLifecycle()
    val chatThreads by viewModel.chatThreads.collectAsStateWithLifecycle()
    val selectedThread by viewModel.selectedThread.collectAsStateWithLifecycle()
    val notices by viewModel.notices.collectAsStateWithLifecycle()
    val mandiPrices by viewModel.mandiPrices.collectAsStateWithLifecycle()
    val services by viewModel.services.collectAsStateWithLifecycle()
    val myReports by viewModel.myReports.collectAsStateWithLifecycle()

    if (subDestination != SubDestination.NONE || selectedThread != null || activeTab != PrimaryTab.HOME) {
        BackHandler {
            if (selectedThread != null || subDestination != SubDestination.NONE) {
                viewModel.navigateBackToTab()
            } else {
                viewModel.selectPrimaryTab(PrimaryTab.HOME)
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Siwan Connect • सीवान कनेक्ट",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${selectedVillage.nameEn} (${selectedVillage.nameHi}), Siwan • PIN ${selectedVillage.pincode}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    if (subDestination != SubDestination.NONE || selectedThread != null) {
                        IconButton(onClick = { viewModel.navigateBackToTab() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            val nextLang = when (lang) {
                                AppLanguage.ENGLISH -> AppLanguage.HINDI
                                AppLanguage.HINDI -> AppLanguage.BHOJPURI
                                AppLanguage.BHOJPURI -> AppLanguage.ENGLISH
                            }
                            viewModel.setLanguage(nextLang)
                        },
                        modifier = Modifier.testTag("language_toggle_button")
                    ) {
                        Text(
                            text = when (lang) {
                                AppLanguage.ENGLISH -> "हिन्दी"
                                AppLanguage.HINDI -> "भोजपुरी"
                                AppLanguage.BHOJPURI -> "EN"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                    BadgedBox(
                        badge = {
                            if (cartItems.isNotEmpty()) {
                                Badge { Text("${cartItems.sumOf { it.quantity }}") }
                            }
                        }
                    ) {
                        IconButton(
                            onClick = { viewModel.openSubDestination(SubDestination.CART_CHECKOUT) },
                            modifier = Modifier.testTag("top_cart_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ShoppingCart,
                                contentDescription = "Cart"
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = activeTab == PrimaryTab.HOME && subDestination == SubDestination.NONE,
                    onClick = { viewModel.selectPrimaryTab(PrimaryTab.HOME) },
                    icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                    label = { Text(AppStrings.tabHome(lang)) },
                    modifier = Modifier.testTag("nav_tab_home")
                )
                NavigationBarItem(
                    selected = activeTab == PrimaryTab.MARKET && subDestination == SubDestination.NONE,
                    onClick = { viewModel.selectPrimaryTab(PrimaryTab.MARKET) },
                    icon = { Icon(Icons.Default.Storefront, contentDescription = "Market") },
                    label = { Text(AppStrings.tabMarket(lang)) },
                    modifier = Modifier.testTag("nav_tab_market")
                )
                NavigationBarItem(
                    selected = activeTab == PrimaryTab.COMMUNITY && subDestination == SubDestination.NONE,
                    onClick = { viewModel.selectPrimaryTab(PrimaryTab.COMMUNITY) },
                    icon = { Icon(Icons.Default.Groups, contentDescription = "Community") },
                    label = { Text(AppStrings.tabCommunity(lang)) },
                    modifier = Modifier.testTag("nav_tab_community")
                )
                NavigationBarItem(
                    selected = activeTab == PrimaryTab.CHATS && subDestination == SubDestination.NONE,
                    onClick = { viewModel.selectPrimaryTab(PrimaryTab.CHATS) },
                    icon = { Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "Chats") },
                    label = { Text(AppStrings.tabChats(lang)) },
                    modifier = Modifier.testTag("nav_tab_chats")
                )
                NavigationBarItem(
                    selected = activeTab == PrimaryTab.PROFILE && subDestination == SubDestination.NONE,
                    onClick = { viewModel.selectPrimaryTab(PrimaryTab.PROFILE) },
                    icon = { Icon(Icons.Default.Person, contentDescription = "Profile") },
                    label = { Text(AppStrings.tabProfile(lang)) },
                    modifier = Modifier.testTag("nav_tab_profile")
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedVisibility(visible = statusBanner != null) {
                statusBanner?.let { msg ->
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { viewModel.dismissBanner() }) {
                                Icon(Icons.Default.Close, contentDescription = "Dismiss")
                            }
                        }
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                when (subDestination) {
                    SubDestination.WEATHER_DETAIL -> WeatherDetailScreen(
                        viewModel = viewModel,
                        lang = lang,
                        village = selectedVillage,
                        weather = weather,
                        loading = weatherLoading
                    )
                    SubDestination.AGRICULTURE_HUB -> AgricultureAndMandiScreen(
                        viewModel = viewModel,
                        lang = lang,
                        village = selectedVillage,
                        mandiPrices = mandiPrices
                    )
                    SubDestination.NOTICES_BOARD -> NoticesBoardScreen(
                        viewModel = viewModel,
                        lang = lang,
                        village = selectedVillage,
                        notices = notices
                    )
                    SubDestination.SERVICES_DIRECTORY -> ServicesDirectoryScreen(
                        viewModel = viewModel,
                        lang = lang,
                        services = services
                    )
                    SubDestination.CART_CHECKOUT -> CartAndUpiCheckoutScreen(
                        viewModel = viewModel,
                        lang = lang,
                        cartShop = cartShop,
                        cartItems = cartItems,
                        userProfile = userProfile
                    )
                    SubDestination.CUSTOMER_ORDERS -> CustomerOrdersTrackingScreen(
                        viewModel = viewModel,
                        lang = lang,
                        orders = customerOrders
                    )
                    SubDestination.SHOPKEEPER_DASHBOARD -> ShopkeeperDashboardScreen(
                        viewModel = viewModel,
                        lang = lang,
                        myShops = myShops,
                        myProducts = myShopProducts,
                        shopOrders = shopOwnerOrders
                    )
                    SubDestination.MODERATOR_ADMIN_PANEL -> ModeratorAndSuperAdminScreen(
                        viewModel = viewModel,
                        lang = lang
                    )
                    SubDestination.NONE -> {
                        when (activeTab) {
                            PrimaryTab.HOME -> HomeDashboardScreen(
                                viewModel = viewModel,
                                lang = lang,
                                selectedVillage = selectedVillage,
                                weather = weather,
                                weatherLoading = weatherLoading,
                                shops = shops,
                                posts = posts,
                                notices = notices,
                                mandiPrices = mandiPrices,
                                showDemoBanner = showDemoSample
                            )
                            PrimaryTab.MARKET -> MarketplaceScreen(
                                viewModel = viewModel,
                                lang = lang,
                                shops = shops,
                                products = products,
                                cartItems = cartItems,
                                cartShop = cartShop
                            )
                            PrimaryTab.COMMUNITY -> CommunityFeedScreen(
                                viewModel = viewModel,
                                lang = lang,
                                posts = posts
                            )
                            PrimaryTab.CHATS -> TextChatsScreen(
                                viewModel = viewModel,
                                lang = lang,
                                threads = chatThreads,
                                activeThread = selectedThread
                            )
                            PrimaryTab.PROFILE -> ProfileAndDashboardsScreen(
                                viewModel = viewModel,
                                lang = lang,
                                userProfile = userProfile,
                                myReports = myReports,
                                showDemoSample = showDemoSample
                            )
                        }
                    }
                }
            }
        }
    }
}
