package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.*

@Composable
fun HomeDashboardScreen(
    viewModel: SiwanViewModel,
    lang: AppLanguage,
    selectedVillage: VillageLocation,
    weather: WeatherSnapshot?,
    weatherLoading: Boolean,
    shops: List<Shop>,
    posts: List<CommunityPost>,
    notices: List<LocalNotice>,
    mandiPrices: List<MandiPrice>,
    showDemoBanner: Boolean
) {
    var showVillagePicker by remember { mutableStateOf(false) }

    if (showVillagePicker) {
        AlertDialog(
            onDismissRequest = { showVillagePicker = false },
            title = {
                Text(
                    AppStrings.tr(
                        lang,
                        "Select Village / Block in Siwan",
                        "सीवान में अपना गाँव / ब्लॉक चुनें"
                    )
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SIWAN_VILLAGES.forEach { v ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (v.nameEn == selectedVillage.nameEn) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.selectVillage(v)
                                    showVillagePicker = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${v.nameEn} (${v.nameHi})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Block: ${v.blockName} • PIN: ${v.pincode}",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                if (v.nameEn == selectedVillage.nameEn) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showVillagePicker = false }) {
                    Text("Close")
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(vertical = 14.dp)
    ) {
        // 1. Demo Mode Transparency Banner
        if (showDemoBanner) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Demo Sample Notice",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = AppStrings.demoModeBanner(lang),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        TextButton(onClick = { viewModel.toggleDemoSampleData(false) }) {
                            Text("Hide Sample")
                        }
                    }
                }
            }
        }

        // 2. Hero Greeting & Village Selector Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Box(modifier = Modifier.height(145.dp).fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_siwan_hero_1796642300396),
                            contentDescription = "Siwan Connect Banner",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.88f),
                            shape = RoundedCornerShape(bottomEnd = 18.dp),
                            modifier = Modifier.align(Alignment.TopStart)
                        ) {
                            Text(
                                text = AppStrings.zeroCommissionNotice(lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = AppStrings.greeting(lang),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "${selectedVillage.nameEn} (${selectedVillage.nameHi}), ${selectedVillage.district}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            FilledTonalButton(
                                onClick = { showVillagePicker = true },
                                modifier = Modifier.testTag("change_village_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = "Change Village",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(AppStrings.tr(lang, "Village", "गाँव बदलें"))
                            }
                        }
                    }
                }
            }
        }

        // 3. Quick Ecosystem Hub Buttons (Weather, Agriculture, Notices, Services, Orders, Shop Dashboard)
        item {
            Text(
                text = AppStrings.tr(lang, "Village Services & Hubs", "गाँव की मुख्य सुविधाएँ"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickHubChip(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.WbSunny,
                    label = AppStrings.tr(lang, "Weather", "मौसम"),
                    onClick = { viewModel.openSubDestination(SubDestination.WEATHER_DETAIL) }
                )
                QuickHubChip(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Agriculture,
                    label = AppStrings.tr(lang, "Krishi & Mandi", "कृषि मंडी"),
                    onClick = { viewModel.openSubDestination(SubDestination.AGRICULTURE_HUB) }
                )
                QuickHubChip(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Campaign,
                    label = AppStrings.tr(lang, "Notices", "सूचना पट्ट"),
                    onClick = { viewModel.openSubDestination(SubDestination.NOTICES_BOARD) }
                )
                QuickHubChip(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Build,
                    label = AppStrings.tr(lang, "Services", "सेवाएँ"),
                    onClick = { viewModel.openSubDestination(SubDestination.SERVICES_DIRECTORY) }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { viewModel.openSubDestination(SubDestination.CUSTOMER_ORDERS) },
                    modifier = Modifier.weight(1f).testTag("my_orders_quick_button")
                ) {
                    Icon(Icons.Default.ReceiptLong, contentDescription = "My Orders", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(AppStrings.tr(lang, "My Orders", "मेरे ऑर्डर"))
                }
                OutlinedButton(
                    onClick = { viewModel.openSubDestination(SubDestination.SHOPKEEPER_DASHBOARD) },
                    modifier = Modifier.weight(1f).testTag("shopkeeper_dashboard_quick_button")
                ) {
                    Icon(Icons.Default.Store, contentDescription = "Shopkeeper Panel", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(AppStrings.tr(lang, "Shop Panel", "दुकानदार पैनल"))
                }
            }
        }

        // 4. Live Weather Summary Widget
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.openSubDestination(SubDestination.WEATHER_DETAIL) }
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Cloud,
                                contentDescription = "Weather",
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "${selectedVillage.nameEn} Weather (${selectedVillage.nameHi})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = weather?.sourceAttribution ?: "Fetching Open-Meteo grid forecast...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (weatherLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else if (weather != null) {
                            Text(
                                text = "${weather.currentTempC}°C",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (weather != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = weather.weatherConditionText,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Rain Prob: ${weather.precipitationProbPct}% • Wind: ${weather.windSpeedKmh} km/h",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        if (weather.warningBanner != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = weather.warningBanner,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Urgent Local Notices Summary
        if (notices.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = AppStrings.tr(lang, "Local Notice Board & Alerts", "ग्राम सूचना पट्ट और अलर्ट"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = { viewModel.openSubDestination(SubDestination.NOTICES_BOARD) }) {
                        Text(AppStrings.tr(lang, "View All", "सभी देखें"))
                    }
                }
                val topNotice = notices.first()
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (topNotice.priority == "emergency") {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Badge(
                                containerColor = if (topNotice.priority == "emergency") {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            ) {
                                Text(
                                    text = "${topNotice.category} • ${topNotice.priority.uppercase()}",
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = "Valid till: ${topNotice.expiryDateText}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = topNotice.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = topNotice.body,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 6. Nearby Local Shops Preview
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = AppStrings.tr(lang, "Local Shops in ${selectedVillage.nameEn}", "${selectedVillage.nameHi} की स्थानीय दुकानें"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = { viewModel.selectPrimaryTab(PrimaryTab.MARKET) }) {
                    Text(AppStrings.tr(lang, "Open Market", "बाज़ार खोलें"))
                }
            }
        }

        items(shops.take(3), key = { it.id }) { shop ->
            ShopSummaryCard(
                shop = shop,
                onClick = { viewModel.selectPrimaryTab(PrimaryTab.MARKET) }
            )
        }

        // 7. Agriculture & Mandi Price Highlights
        if (mandiPrices.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.openSubDestination(SubDestination.AGRICULTURE_HUB) }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = AppStrings.tr(lang, "Siwan Krishi Mandi Bhav", "सीवान कृषि मंडी भाव"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = AppStrings.tr(lang, "Community Reported", "किसान द्वारा दर्ज"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        mandiPrices.take(2).forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = "${item.commodity} (${item.marketName})", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "${IndianFormatters.formatInr(item.priceInr)} / ${item.unit}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickHubChip(
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
            .height(74.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ShopSummaryCard(
    shop: Shop,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = shop.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${shop.category} • ${shop.village} • ${shop.address}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = if (shop.operatingStatus == "open") {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (shop.operatingStatus == "open") "OPEN • खुला है" else "CLOSED • बंद",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (shop.operatingStatus == "open") {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.error
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Min Order: ${IndianFormatters.formatInr(shop.minOrderAmount)} • Delivery: ${IndianFormatters.formatInr(shop.deliveryCharge)}",
                    style = MaterialTheme.typography.labelSmall
                )
                Text(
                    text = "★ ${shop.rating} • UPI & COD",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun MarketplaceScreen(
    viewModel: SiwanViewModel,
    lang: AppLanguage,
    shops: List<Shop>,
    products: List<Product>,
    cartItems: List<CartItem>,
    cartShop: Shop?
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedShopFilter by remember { mutableStateOf<Shop?>(null) }

    val filteredShops = remember(shops, selectedCategory, searchQuery) {
        shops.filter { shop ->
            (selectedCategory == "All" || shop.category.equals(selectedCategory, ignoreCase = true)) &&
                (searchQuery.isBlank() ||
                    shop.name.contains(searchQuery, ignoreCase = true) ||
                    shop.description.contains(searchQuery, ignoreCase = true))
        }
    }

    val filteredProducts = remember(products, selectedCategory, selectedShopFilter, searchQuery) {
        products.filter { prod ->
            (selectedShopFilter == null || prod.shopId == selectedShopFilter!!.id) &&
                (selectedCategory == "All" || prod.category.equals(selectedCategory, ignoreCase = true)) &&
                (searchQuery.isBlank() ||
                    prod.name.contains(searchQuery, ignoreCase = true) ||
                    prod.description.contains(searchQuery, ignoreCase = true) ||
                    prod.shopName.contains(searchQuery, ignoreCase = true))
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp)
        ) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(AppStrings.tr(lang, "Search shops, atta, oil, peda, vegetables...", "दुकान या सामान खोजें (आटा, तेल, सब्ज़ी, पेड़ा)..."))
                    },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("marketplace_search_input")
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MARKET_CATEGORIES.forEach { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text(category) }
                        )
                    }
                }
            }

            if (selectedShopFilter != null) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Browsing: ${selectedShopFilter!!.name}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "UPI ID: ${selectedShopFilter!!.upiId} • Delivery: ${IndianFormatters.formatInr(selectedShopFilter!!.deliveryCharge)}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            TextButton(onClick = { selectedShopFilter = null }) {
                                Text("Show All Shops")
                            }
                        }
                    }
                }
            } else {
                item {
                    Text(
                        text = AppStrings.tr(lang, "Approved Village Shops (${filteredShops.size})", "प्रमाणित स्थानीय दुकानें (${filteredShops.size})"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(filteredShops, key = { it.id }) { shop ->
                    ShopSummaryCard(
                        shop = shop,
                        onClick = { selectedShopFilter = shop }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = AppStrings.tr(lang, "Available Local Products (${filteredProducts.size})", "उपलब्ध सामान (${filteredProducts.size})"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            items(filteredProducts, key = { it.id }) { product ->
                val parentShop = shops.find { it.id == product.shopId }
                    ?: DemoSeedData.sampleShops.first()
                val qtyInCart = cartItems.find { it.product.id == product.id }?.quantity ?: 0

                Card(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = product.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = product.shopName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (product.description.isNotBlank()) {
                                Text(
                                    text = product.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${IndianFormatters.formatInr(product.priceInr)} / ${product.unit} • Stock: ${product.stockCount}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        if (qtyInCart > 0) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { viewModel.updateCartQuantity(product.id, -1) }) {
                                    Icon(Icons.Default.RemoveCircleOutline, contentDescription = "Decrease")
                                }
                                Text(
                                    text = qtyInCart.toString(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(onClick = { viewModel.updateCartQuantity(product.id, 1) }) {
                                    Icon(Icons.Default.AddCircleOutline, contentDescription = "Increase")
                                }
                            }
                        } else {
                            Button(
                                onClick = { viewModel.addToCart(product, parentShop) },
                                modifier = Modifier.testTag("add_to_cart_${product.id}")
                            ) {
                                Icon(Icons.Default.AddShoppingCart, contentDescription = "Add", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(AppStrings.tr(lang, "Add", "जोड़ें"))
                            }
                        }
                    }
                }
            }
        }

        // Floating Cart Summary Bar
        if (cartItems.isNotEmpty() && cartShop != null) {
            val totalItems = cartItems.sumOf { it.quantity }
            val subtotal = cartItems.sumOf { it.lineTotalInr }
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(16.dp)
                    .clickable { viewModel.openSubDestination(SubDestination.CART_CHECKOUT) }
                    .testTag("view_cart_checkout_bar")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "$totalItems items • ${IndianFormatters.formatInr(subtotal)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Text(
                            text = "Shop: ${cartShop.name} (Single-Shop Checkout)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = AppStrings.tr(lang, "Checkout", "चेकआउट"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.ArrowForward,
                            contentDescription = "Checkout",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CartAndUpiCheckoutScreen(
    viewModel: SiwanViewModel,
    lang: AppLanguage,
    cartShop: Shop?,
    cartItems: List<CartItem>,
    userProfile: UserProfile?
) {
    val context = LocalContext.current
    var fulfillmentType by remember { mutableStateOf("home_delivery") }
    var deliveryAddress by remember(userProfile) {
        mutableStateOf(userProfile?.defaultAddressText?.ifBlank { "Near Kali Mandir, Dhobwaliya, Siwan" } ?: "Main Tola, Dhobwaliya, Siwan")
    }
    var deliveryInstructions by remember { mutableStateOf("Call on reaching gate") }
    var paymentMethod by remember { mutableStateOf("upi") } // upi or cod
    var upiUtrReference by remember { mutableStateOf("") }
    var confirmDialogVisible by remember { mutableStateOf(false) }

    if (cartShop == null || cartItems.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.ShoppingCart,
                contentDescription = "Empty Cart",
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = AppStrings.tr(lang, "Your cart is empty", "आपकी टोकरी खाली है"),
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = { viewModel.selectPrimaryTab(PrimaryTab.MARKET) }) {
                Text(AppStrings.tr(lang, "Browse Village Shops", "गाँव की दुकानें देखें"))
            }
        }
        return
    }

    val subtotal = cartItems.sumOf { it.lineTotalInr }
    val deliveryCharge = if (fulfillmentType == "home_delivery") cartShop.deliveryCharge else 0.0
    val finalAmount = subtotal + deliveryCharge
    val upiDeepLink = remember(cartShop, finalAmount) {
        val payeeVpa = cartShop.upiId.ifBlank { "shopkeeper@upi" }
        val payeeName = Uri.encode(cartShop.upiPayeeName.ifBlank { cartShop.name })
        val txNote = Uri.encode("SiwanConnect Order at ${cartShop.name}")
        "upi://pay?pa=$payeeVpa&pn=$payeeName&am=${String.format("%.2f", finalAmount)}&cu=INR&tn=$txNote"
    }

    if (confirmDialogVisible) {
        AlertDialog(
            onDismissRequest = { confirmDialogVisible = false },
            title = { Text(AppStrings.tr(lang, "Confirm Village Order", "ऑर्डर की पुष्टि करें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Shop: ${cartShop.name}")
                    Text("Final Payable Amount: ${IndianFormatters.formatInr(finalAmount)}")
                    Text("Payment Mode: ${paymentMethod.uppercase()}")
                    if (paymentMethod == "upi") {
                        Text(
                            text = "Note: Siwan Connect does not hold funds. Your UPI payment goes directly to the shopkeeper (${cartShop.upiId}). The shopkeeper will verify their bank/UPI statement before marking payment verified. Refunds are handled directly between customer and shopkeeper.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDialogVisible = false
                        viewModel.placeOrder(
                            fulfillmentType = fulfillmentType,
                            deliveryAddress = deliveryAddress,
                            deliveryInstructions = deliveryInstructions,
                            paymentMethod = paymentMethod,
                            upiTransactionRef = upiUtrReference,
                            onOrderCreated = {}
                        )
                    },
                    modifier = Modifier.testTag("confirm_place_order_button")
                ) {
                    Text(AppStrings.tr(lang, "Place Order Now", "ऑर्डर दर्ज करें"))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDialogVisible = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = AppStrings.tr(lang, "Single-Shop Checkout • ${cartShop.name}", "चेकआउट • ${cartShop.name}"),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                cartItems.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = item.product.name, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "${IndianFormatters.formatInr(item.product.priceInr)} x ${item.quantity} ${item.product.unit}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { viewModel.updateCartQuantity(item.product.id, -1) }) {
                                Icon(Icons.Default.Remove, contentDescription = "Decrease")
                            }
                            Text(text = "${item.quantity}", fontWeight = FontWeight.Bold)
                            IconButton(onClick = { viewModel.updateCartQuantity(item.product.id, 1) }) {
                                Icon(Icons.Default.Add, contentDescription = "Increase")
                            }
                            Text(
                                text = IndianFormatters.formatInr(item.lineTotalInr),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                }
                HorizontalDivider()
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Item Subtotal")
                    Text(IndianFormatters.formatInr(subtotal))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Delivery Charge")
                    Text(IndianFormatters.formatInr(deliveryCharge))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Platform Commission")
                    Text("₹0 (0% Launch Policy)", color = MaterialTheme.colorScheme.primary)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Final Payable Amount", fontWeight = FontWeight.Bold)
                    Text(
                        text = IndianFormatters.formatInr(finalAmount),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Delivery Mode Selection
        Text(
            text = AppStrings.tr(lang, "Fulfillment & Private Delivery Address", "डिलीवरी या दुकान से पिकअप"),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilterChip(
                selected = fulfillmentType == "home_delivery",
                onClick = { fulfillmentType = "home_delivery" },
                label = { Text("Home Delivery (होम डिलीवरी)") }
            )
            FilterChip(
                selected = fulfillmentType == "pickup",
                onClick = { fulfillmentType = "pickup" },
                label = { Text("Shop Pickup (दुकान से लें - ₹0)") }
            )
        }

        if (fulfillmentType == "home_delivery") {
            OutlinedTextField(
                value = deliveryAddress,
                onValueChange = { deliveryAddress = it },
                label = { Text("Delivery Address (Visible only to shopkeeper for delivery)") },
                modifier = Modifier.fillMaxWidth()
            )
        }
        OutlinedTextField(
            value = deliveryInstructions,
            onValueChange = { deliveryInstructions = it },
            label = { Text("Delivery / Packing Instructions") },
            modifier = Modifier.fillMaxWidth()
        )

        // Payment Method: Direct External UPI Intent or COD
        Text(
            text = AppStrings.tr(lang, "Payment Method (Direct UPI or COD)", "भुगतान का तरीका (सीधा UPI या कैश)"),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilterChip(
                selected = paymentMethod == "upi",
                onClick = { paymentMethod = "upi" },
                label = { Text("Direct External UPI App") }
            )
            FilterChip(
                selected = paymentMethod == "cod",
                onClick = { paymentMethod = "cod" },
                label = { Text("Cash on Delivery (COD)") }
            )
        }

        if (paymentMethod == "upi") {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Direct Shopkeeper UPI Details",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Payee: ${cartShop.upiPayeeName.ifBlank { cartShop.name }}\nUPI ID: ${cartShop.upiId}\nAmount: ${IndianFormatters.formatInr(finalAmount)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Security Guarantee: Siwan Connect NEVER asks for your UPI PIN inside this app and does not hold funds. Tap below to open GPay / PhonePe / Paytm / BHIM or copy the UPI ID.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(upiDeepLink))
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    viewModel.postBanner("No compatible UPI app found on this device. Copy the UPI ID below to pay from any UPI app.")
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.OpenInNew, contentDescription = "Open UPI", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open UPI App")
                        }
                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Shopkeeper UPI ID", cartShop.upiId))
                                viewModel.postBanner("Copied UPI ID: ${cartShop.upiId}")
                            }
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy UPI", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Copy UPI ID")
                        }
                    }

                    OutlinedTextField(
                        value = upiUtrReference,
                        onValueChange = { upiUtrReference = it },
                        label = { Text("Optional 12-Digit UPI UTR / Transaction Ref (Can also submit later)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        Button(
            onClick = { confirmDialogVisible = true },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("proceed_checkout_button")
        ) {
            Text(
                text = AppStrings.tr(
                    lang,
                    "Review & Confirm Order (${IndianFormatters.formatInr(finalAmount)})",
                    "ऑर्डर की समीक्षा और पुष्टि करें (${IndianFormatters.formatInr(finalAmount)})"
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun CustomerOrdersTrackingScreen(
    viewModel: SiwanViewModel,
    lang: AppLanguage,
    orders: List<Order>
) {
    var utrDialogOrder by remember { mutableStateOf<Order?>(null) }
    var utrInput by remember { mutableStateOf("") }
    var paymentNoteInput by remember { mutableStateOf("") }

    if (utrDialogOrder != null) {
        AlertDialog(
            onDismissRequest = { utrDialogOrder = null },
            title = { Text("Submit UPI Transaction Reference (UTR)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Order: ${utrDialogOrder!!.orderNumber} (${IndianFormatters.formatInr(utrDialogOrder!!.finalAmountInr)})\nShopkeeper will verify their bank/UPI statement before marking verified_paid.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = utrInput,
                        onValueChange = { utrInput = it },
                        label = { Text("12-Digit UPI Ref / UTR Number") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = paymentNoteInput,
                        onValueChange = { paymentNoteInput = it },
                        label = { Text("Payment App / Note (e.g., Paid via PhonePe)") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (utrInput.isNotBlank()) {
                            viewModel.submitUtrClaim(utrDialogOrder!!, utrInput, paymentNoteInput)
                            utrDialogOrder = null
                            utrInput = ""
                            paymentNoteInput = ""
                        }
                    }
                ) {
                    Text("Submit Claim")
                }
            },
            dismissButton = {
                TextButton(onClick = { utrDialogOrder = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 14.dp)
    ) {
        item {
            Text(
                text = AppStrings.tr(lang, "My Orders & Live Status History", "मेरे ऑर्डर और स्थिति"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Delivery is managed directly by the local shopkeeper at launch. Refunds are settled directly between customer and shopkeeper.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (orders.isEmpty()) {
            item {
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("No orders placed yet. Browse the Market tab to place a COD or UPI order.")
                    }
                }
            }
        }

        items(orders, key = { it.id }) { order ->
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${order.orderNumber} • ${order.shopName}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Badge(containerColor = MaterialTheme.colorScheme.primary) {
                            Text(
                                text = order.orderStatus.uppercase(),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = order.itemsSummary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Total: ${IndianFormatters.formatInr(order.finalAmountInr)} • Mode: ${order.paymentMethod.uppercase()} • Payment Status: ${order.paymentStatus}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (order.upiTransactionRef.isNotBlank()) {
                        Text(
                            text = "Submitted UTR: ${order.upiTransactionRef} (${order.paymentNote})",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "Immutable Audit Log:",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = order.statusHistoryLog,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (order.paymentMethod == "upi" && order.paymentStatus in listOf("pending", "rejected")) {
                            Button(onClick = { utrDialogOrder = order }) {
                                Text("Submit UPI UTR Claim")
                            }
                        }
                        if (order.orderStatus == "placed") {
                            OutlinedButton(
                                onClick = { viewModel.cancelCustomerOrder(order, "Customer requested cancellation") }
                            ) {
                                Text("Cancel Order")
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.submitCivicOrContentReport(
                                    reportType = "order_dispute",
                                    targetType = "order",
                                    targetId = order.orderNumber,
                                    category = "Payment / Order Dispute",
                                    description = "Dispute inquiry for order ${order.orderNumber} at ${order.shopName}",
                                    locationText = order.village
                                )
                            }
                        ) {
                            Text("Report Issue")
                        }
                    }
                }
            }
        }
    }
}
