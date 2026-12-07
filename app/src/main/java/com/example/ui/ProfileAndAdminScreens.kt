package com.example.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*

@Composable
fun ProfileAndDashboardsScreen(
    viewModel: SiwanViewModel,
    lang: AppLanguage,
    userProfile: UserProfile?,
    myReports: List<IssueReport>,
    showDemoSample: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var fullName by remember(userProfile) { mutableStateOf(userProfile?.fullName ?: "Siwan Resident") }
    var phone by remember(userProfile) { mutableStateOf(userProfile?.phone ?: "") }
    var village by remember(userProfile) { mutableStateOf(userProfile?.village ?: "Dhobwaliya") }
    var about by remember(userProfile) { mutableStateOf(userProfile?.about ?: "") }
    var publicProfile by remember(userProfile) { mutableStateOf(userProfile?.publicProfile ?: true) }
    var addressText by remember(userProfile) {
        mutableStateOf(userProfile?.defaultAddressText ?: "Main Tola, Dhobwaliya, Siwan")
    }
    var addressLat by remember(userProfile) { mutableStateOf(userProfile?.defaultAddressLat ?: 26.2245) }
    var addressLng by remember(userProfile) { mutableStateOf(userProfile?.defaultAddressLng ?: 84.3612) }

    var showCivicProblemDialog by remember { mutableStateOf(false) }
    var civicCategory by remember { mutableStateOf("Damaged Road") }
    var civicDesc by remember { mutableStateOf("") }
    var civicLocation by remember { mutableStateOf("Near Panchayat Bhawan, Dhobwaliya") }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            tryReadLastKnownLocation(context)?.let { (lat, lng) ->
                addressLat = lat
                addressLng = lng
                viewModel.postBanner("Updated private home pin from device GPS: ${String.format("%.4f", lat)}, ${String.format("%.4f", lng)}")
            } ?: run {
                viewModel.postBanner("Location permission granted. Tap the interactive map grid below to fine-tune your delivery pin.")
            }
        } else {
            viewModel.postBanner("Location permission denied. Using manual address fallback & tap-to-pin grid.")
        }
    }

    if (showCivicProblemDialog) {
        AlertDialog(
            onDismissRequest = { showCivicProblemDialog = false },
            title = { Text("Report Local Civic Problem") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Damaged Road", "Broken Streetlight", "Drainage / Waterlogging", "Garbage", "Water Supply").forEach { c ->
                            FilterChip(
                                selected = civicCategory == c,
                                onClick = { civicCategory = c },
                                label = { Text(c) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = civicLocation,
                        onValueChange = { civicLocation = it },
                        label = { Text("Location / Landmark in Village") }
                    )
                    OutlinedTextField(
                        value = civicDesc,
                        onValueChange = { civicDesc = it },
                        label = { Text("Describe the issue...") },
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (civicDesc.isNotBlank()) {
                            viewModel.submitCivicOrContentReport(
                                reportType = "civic_problem",
                                targetType = "village_infrastructure",
                                targetId = civicCategory,
                                category = civicCategory,
                                description = civicDesc,
                                locationText = civicLocation
                            )
                            civicDesc = ""
                            showCivicProblemDialog = false
                        }
                    }
                ) {
                    Text("Submit Report")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCivicProblemDialog = false }) {
                    Text("Cancel")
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
        // 1. Language Selector & Demo Toggle
        item {
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Language / भाषा चुनें (English, हिन्दी, भोजपुरी)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { l ->
                            FilterChip(
                                selected = lang == l,
                                onClick = { viewModel.setLanguage(l) },
                                label = { Text(l.displayName) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Show Labelled [SAMPLE] Demo Data", fontWeight = FontWeight.SemiBold)
                            Text(
                                "Displays clearly marked [SAMPLE] Dhobwaliya shops & mandi rates alongside live Firestore data",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Switch(
                            checked = showDemoSample,
                            onCheckedChange = { viewModel.toggleDemoSampleData(it) }
                        )
                    }
                }
            }
        }

        // 2. Role-Based Dashboards Access Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val effectiveRole = if (viewModel.isSuperAdmin()) "super_admin" else (userProfile?.role ?: "customer")
                    Text(
                        text = "Role-Based Dashboards (Active Role: ${effectiveRole.uppercase()})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.openSubDestination(SubDestination.CUSTOMER_ORDERS) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("My Orders")
                        }
                        Button(
                            onClick = { viewModel.openSubDestination(SubDestination.SHOPKEEPER_DASHBOARD) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Shopkeeper Panel")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showCivicProblemDialog = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Report Civic Issue")
                        }
                        if (viewModel.isModeratorOrAdmin()) {
                            Button(
                                onClick = { viewModel.openSubDestination(SubDestination.MODERATOR_ADMIN_PANEL) },
                                modifier = Modifier.weight(1f).testTag("open_admin_panel_button")
                            ) {
                                Text("Admin / Mod Panel")
                            }
                        }
                    }
                }
            }
        }

        // 3. Profile & Private Delivery Address / Coordinate Pinning
        item {
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "My Profile & Privacy Controls",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Email: ${viewModel.currentUserEmail ?: "Signed In"} • Account Status: ${userProfile?.accountStatus ?: "active"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Indian Phone (+91 - Private by default)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = about,
                        onValueChange = { about = it },
                        label = { Text("About / Bio") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = publicProfile, onCheckedChange = { publicProfile = it })
                        Text(
                            text = "Make my name & bio public (Phone, Email & Exact Home Coordinates remain strictly private)",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }

                    HorizontalDivider()
                    Text(
                        text = "Private Delivery Address & Siwan Coordinate Pin",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = addressText,
                        onValueChange = { addressText = it },
                        label = { Text("Manual Delivery Address (Fallback without GPS)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Private Pin: ${String.format("%.4f", addressLat)}°N, ${String.format("%.4f", addressLng)}°E",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        FilledTonalButton(
                            onClick = {
                                locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                            }
                        ) {
                            Icon(Icons.Default.MyLocation, contentDescription = "GPS", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Use Device GPS")
                        }
                    }

                    // Interactive Siwan Village Coordinate Grid Canvas (OpenStreetMap-aligned bounding box for Siwan)
                    Text(
                        text = "Tap on the Dhobwaliya-Siwan coordinate map below to adjust your private delivery pin:",
                        style = MaterialTheme.typography.labelSmall
                    )
                    SiwanCoordinatePinCanvas(
                        lat = addressLat,
                        lng = addressLng,
                        onPinMoved = { newLat, newLng ->
                            addressLat = newLat
                            addressLng = newLng
                        }
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                viewModel.saveUserProfileSettings(
                                    fullName = fullName,
                                    phone = phone,
                                    village = village,
                                    about = about,
                                    publicProfile = publicProfile,
                                    defaultAddressText = addressText,
                                    defaultAddressLat = addressLat,
                                    defaultAddressLng = addressLng,
                                    requestAccountDeletion = false
                                )
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Save Profile & Pin")
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.saveUserProfileSettings(
                                    fullName = fullName,
                                    phone = phone,
                                    village = village,
                                    about = about,
                                    publicProfile = publicProfile,
                                    defaultAddressText = addressText,
                                    defaultAddressLat = addressLat,
                                    defaultAddressLng = addressLng,
                                    requestAccountDeletion = true
                                )
                            }
                        ) {
                            Text("Request Deletion")
                        }
                    }
                }
            }
        }

        // 4. My Submitted Reports Status
        if (myReports.isNotEmpty()) {
            item {
                Text(
                    text = "My Submitted Civic & Moderation Reports (${myReports.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(myReports, key = { it.id }) { rep ->
                Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "${rep.category} (${rep.reportType})", fontWeight = FontWeight.Bold)
                            Badge { Text(rep.status.uppercase()) }
                        }
                        Text(text = rep.description, style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "Location: ${rep.locationText} • Date: ${IndianFormatters.formatShortDateIst(rep.createdAt)}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }

        // 5. Sign Out Button
        item {
            OutlinedButton(
                onClick = {
                    signOut(credentialManager = credentialManager, scope = scope)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.Default.Logout, contentDescription = "Sign Out", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out of Siwan Connect • लॉग आउट करें")
            }
        }
    }
}

@Composable
private fun SiwanCoordinatePinCanvas(
    lat: Double,
    lng: Double,
    onPinMoved: (Double, Double) -> Unit
) {
    // Bounding box around Dhobwaliya & Siwan (Lat 26.15..26.30, Lng 84.25..84.45)
    val minLat = 26.15
    val maxLat = 26.30
    val minLng = 84.25
    val maxLng = 84.45
    val primaryColor = MaterialTheme.colorScheme.primary
    val accentColor = MaterialTheme.colorScheme.secondary

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val normX = (offset.x / size.width).coerceIn(0f, 1f)
                        val normY = 1f - (offset.y / size.height).coerceIn(0f, 1f)
                        val newLng = minLng + normX * (maxLng - minLng)
                        val newLat = minLat + normY * (maxLat - minLat)
                        onPinMoved(newLat, newLng)
                    }
                }
        ) {
            val stepX = size.width / 6f
            val stepY = size.height / 4f
            for (i in 1..5) {
                drawLine(
                    color = Color.Gray.copy(alpha = 0.25f),
                    start = Offset(i * stepX, 0f),
                    end = Offset(i * stepX, size.height),
                    strokeWidth = 1.5f
                )
            }
            for (j in 1..3) {
                drawLine(
                    color = Color.Gray.copy(alpha = 0.25f),
                    start = Offset(0f, j * stepY),
                    end = Offset(size.width, j * stepY),
                    strokeWidth = 1.5f
                )
            }

            // Plot current pin
            val px = (((lng - minLng) / (maxLng - minLng)).coerceIn(0.05, 0.95) * size.width).toFloat()
            val py = ((1.0 - ((lat - minLat) / (maxLat - minLat)).coerceIn(0.05, 0.95)) * size.height).toFloat()

            drawCircle(
                color = primaryColor.copy(alpha = 0.25f),
                radius = 28f,
                center = Offset(px, py)
            )
            drawCircle(
                color = accentColor,
                radius = 11f,
                center = Offset(px, py)
            )
        }
    }
}

@SuppressLint("MissingPermission")
private fun tryReadLastKnownLocation(context: Context): Pair<Double, Double>? {
    return try {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val loc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
        if (loc != null) loc.latitude to loc.longitude else null
    } catch (_: Exception) {
        null
    }
}

@Composable
fun ShopkeeperDashboardScreen(
    viewModel: SiwanViewModel,
    lang: AppLanguage,
    myShops: List<Shop>,
    myProducts: List<Product>,
    shopOrders: List<Order>
) {
    var showRegisterShopDialog by remember { mutableStateOf(false) }
    var shopName by remember { mutableStateOf("") }
    var shopCategory by remember { mutableStateOf("Kirana") }
    var shopDesc by remember { mutableStateOf("") }
    var shopAddress by remember { mutableStateOf("Main Road, Dhobwaliya") }
    var shopVillage by remember { mutableStateOf("Dhobwaliya") }
    var shopPhone by remember { mutableStateOf("+91 ") }
    var shopUpiId by remember { mutableStateOf("") }
    var shopUpiPayee by remember { mutableStateOf("") }
    var deliveryChargeInput by remember { mutableStateOf("15") }
    var minOrderInput by remember { mutableStateOf("100") }

    var showAddProductDialogForShop by remember { mutableStateOf<Shop?>(null) }
    var prodName by remember { mutableStateOf("") }
    var prodCategory by remember { mutableStateOf("Kirana") }
    var prodDesc by remember { mutableStateOf("") }
    var prodPrice by remember { mutableStateOf("") }
    var prodUnit by remember { mutableStateOf("kg") }
    var prodStock by remember { mutableStateOf("25") }

    if (showRegisterShopDialog) {
        AlertDialog(
            onDismissRequest = { showRegisterShopDialog = false },
            title = { Text("Register Local Shop in Siwan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = shopName, onValueChange = { shopName = it }, label = { Text("Shop Name") })
                    OutlinedTextField(value = shopCategory, onValueChange = { shopCategory = it }, label = { Text("Category (Kirana, Sweets, Vegetables)") })
                    OutlinedTextField(value = shopDesc, onValueChange = { shopDesc = it }, label = { Text("Shop Description") })
                    OutlinedTextField(value = shopAddress, onValueChange = { shopAddress = it }, label = { Text("Tola / Address") })
                    OutlinedTextField(value = shopPhone, onValueChange = { shopPhone = it }, label = { Text("Shop Phone") })
                    OutlinedTextField(value = shopUpiId, onValueChange = { shopUpiId = it }, label = { Text("Merchant UPI ID (e.g., myshop@upi)") })
                    OutlinedTextField(value = shopUpiPayee, onValueChange = { shopUpiPayee = it }, label = { Text("UPI Payee Display Name") })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = deliveryChargeInput,
                            onValueChange = { deliveryChargeInput = it },
                            label = { Text("Delivery ₹") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = minOrderInput,
                            onValueChange = { minOrderInput = it },
                            label = { Text("Min Order ₹") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (shopName.isNotBlank() && shopUpiId.isNotBlank()) {
                            viewModel.registerNewShop(
                                name = shopName,
                                category = shopCategory,
                                description = shopDesc,
                                address = shopAddress,
                                village = shopVillage,
                                phone = shopPhone,
                                openingHours = "07:00 AM - 09:00 PM",
                                deliveryCharge = deliveryChargeInput.toDoubleOrNull() ?: 15.0,
                                minOrderAmount = minOrderInput.toDoubleOrNull() ?: 100.0,
                                upiId = shopUpiId,
                                upiPayeeName = shopUpiPayee.ifBlank { shopName }
                            )
                            shopName = ""
                            showRegisterShopDialog = false
                        }
                    }
                ) {
                    Text("Submit Shop")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRegisterShopDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showAddProductDialogForShop != null) {
        val targetShop = showAddProductDialogForShop!!
        AlertDialog(
            onDismissRequest = { showAddProductDialogForShop = null },
            title = { Text("Add Product to ${targetShop.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = prodName, onValueChange = { prodName = it }, label = { Text("Product Name") })
                    OutlinedTextField(value = prodCategory, onValueChange = { prodCategory = it }, label = { Text("Category") })
                    OutlinedTextField(value = prodDesc, onValueChange = { prodDesc = it }, label = { Text("Description") })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = prodPrice,
                            onValueChange = { prodPrice = it },
                            label = { Text("Price (₹)") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = prodUnit,
                            onValueChange = { prodUnit = it },
                            label = { Text("Unit (kg/piece)") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(value = prodStock, onValueChange = { prodStock = it }, label = { Text("Stock Quantity") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val price = prodPrice.toDoubleOrNull() ?: 0.0
                        val stock = prodStock.toLongOrNull() ?: 10L
                        if (prodName.isNotBlank() && price > 0) {
                            viewModel.addShopProduct(
                                shop = targetShop,
                                name = prodName,
                                category = prodCategory,
                                description = prodDesc,
                                priceInr = price,
                                unit = prodUnit,
                                stockCount = stock
                            )
                            prodName = ""
                            prodPrice = ""
                            showAddProductDialogForShop = null
                        }
                    }
                ) {
                    Text("Add Product")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddProductDialogForShop = null }) { Text("Cancel") }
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Shopkeeper Dashboard • दुकानदार पैनल",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Manage shop profile, products, order statuses & manual UPI bank verification",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                Button(onClick = { showRegisterShopDialog = true }) {
                    Text("Register Shop")
                }
            }
        }

        if (myShops.isEmpty()) {
            item {
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "You haven't registered a shop yet. Tap 'Register Shop' above to configure your UPI ID, delivery charges, and submit your shop for approval.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        items(myShops, key = { it.id }) { shop ->
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = shop.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Badge { Text("Approval: ${shop.approvalStatus.uppercase()}") }
                    }
                    Text(
                        text = "UPI ID: ${shop.upiId} • Min Order: ${IndianFormatters.formatInr(shop.minOrderAmount)} • Delivery: ${IndianFormatters.formatInr(shop.deliveryCharge)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(onClick = { showAddProductDialogForShop = shop }) {
                        Icon(Icons.Default.Add, contentDescription = "Add Product", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Product to ${shop.name}")
                    }
                }
            }
        }

        if (myProducts.isNotEmpty()) {
            item {
                Text(
                    text = "My Shop Products (${myProducts.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(myProducts, key = { it.id }) { prod ->
                Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = prod.name, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${IndianFormatters.formatInr(prod.priceInr)} / ${prod.unit} • Stock: ${prod.stockCount}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        FilterChip(
                            selected = prod.available,
                            onClick = { viewModel.toggleProductStock(prod) },
                            label = { Text(if (prod.available) "In Stock" else "Out of Stock") }
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Incoming Customer Orders & Manual UPI Verification (${shopOrders.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "CRITICAL POLICY: Always check your bank / UPI app statement independently for the customer's UTR before clicking 'Mark UPI Verified'.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        items(shopOrders, key = { it.id }) { order ->
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "${order.orderNumber} • Customer: ${order.customerName} (${order.customerPhone})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(text = "Items: ${order.itemsSummary}")
                    Text(text = "Delivery Address: ${order.deliveryAddress} (${order.fulfillmentType})")
                    Text(
                        text = "Amount: ${IndianFormatters.formatInr(order.finalAmountInr)} • Payment: ${order.paymentMethod.uppercase()} (${order.paymentStatus})",
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (order.upiTransactionRef.isNotBlank()) {
                        Text(
                            text = "Customer Claimed UTR: ${order.upiTransactionRef} (${order.paymentNote})",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (order.paymentMethod == "upi" && order.paymentStatus != "verified_paid") {
                            Button(
                                onClick = {
                                    viewModel.updateOrderByShopkeeper(
                                        order = order,
                                        newOrderStatus = if (order.orderStatus == "placed") "accepted" else order.orderStatus,
                                        newPaymentStatus = "verified_paid",
                                        statusReason = "UPI UTR verified in shopkeeper bank statement",
                                        estimatedTime = "35 mins",
                                        paymentNote = "Shopkeeper verified UTR ${order.upiTransactionRef}"
                                    )
                                }
                            ) {
                                Text("✓ Mark UPI Verified & Accept")
                            }
                        }
                        listOf("accepted", "preparing", "packed", "out_for_delivery", "delivered", "rejected").forEach { nextStatus ->
                            OutlinedButton(
                                onClick = {
                                    val nextPay = if (nextStatus == "delivered" && order.paymentMethod == "cod") {
                                        "collected"
                                    } else {
                                        order.paymentStatus
                                    }
                                    viewModel.updateOrderByShopkeeper(
                                        order = order,
                                        newOrderStatus = nextStatus,
                                        newPaymentStatus = nextPay,
                                        statusReason = "Updated by shopkeeper",
                                        estimatedTime = "30 mins",
                                        paymentNote = order.paymentNote
                                    )
                                }
                            ) {
                                Text(nextStatus.replace("_", " ").uppercase())
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ModeratorAndSuperAdminScreen(
    viewModel: SiwanViewModel,
    lang: AppLanguage
) {
    val allShops by remember { viewModel.observeAllShopsForAdminFlow() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val posts by viewModel.posts.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 14.dp)
    ) {
        item {
            Text(
                text = "Super Admin & Moderator Governance Panel",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Approve local shops, audit community posts, and issue emergency village alerts.",
                style = MaterialTheme.typography.labelSmall
            )
        }

        item {
            Text(
                text = "Shop Registrations & Approvals (${allShops.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(allShops, key = { it.id }) { shop ->
            Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "${shop.name} (${shop.village})", fontWeight = FontWeight.Bold)
                        Badge { Text(shop.approvalStatus.uppercase()) }
                    }
                    Text(
                        text = "Owner: ${shop.ownerName} • Phone: ${shop.phone} • UPI: ${shop.upiId}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { viewModel.approveOrRejectShopAsAdmin(shop.id, "approved") }) {
                            Text("Approve Shop")
                        }
                        OutlinedButton(onClick = { viewModel.approveOrRejectShopAsAdmin(shop.id, "rejected") }) {
                            Text("Reject")
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Community Feed Moderation (${posts.count { !it.sampleRecord }} live posts)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(posts.filter { !it.sampleRecord }, key = { it.id }) { post ->
            Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "${post.authorName} • ${post.category}", fontWeight = FontWeight.Bold)
                        Text(text = post.content, maxLines = 2)
                    }
                    OutlinedButton(onClick = { viewModel.deleteCommunityPost(post) }) {
                        Text("Remove")
                    }
                }
            }
        }
    }
}
