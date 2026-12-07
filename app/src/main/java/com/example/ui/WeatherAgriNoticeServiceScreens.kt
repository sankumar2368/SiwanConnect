package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.*

@Composable
fun WeatherDetailScreen(
    viewModel: SiwanViewModel,
    lang: AppLanguage,
    village: VillageLocation,
    weather: WeatherSnapshot?,
    loading: Boolean
) {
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
                        text = "${village.nameEn} (${village.nameHi}) Weather Dashboard",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Grid Coordinates: ${village.latitude}°N, ${village.longitude}°E • Timezone: Asia/Kolkata",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(onClick = { viewModel.refreshWeather(force = true) }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Refresh")
                }
            }
        }

        if (loading && weather == null) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        } else if (weather != null) {
            if (weather.isStaleCached) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "STALE DATA INDICATOR: Showing cached forecast fetched at ${weather.fetchedAtIst}. Live network refresh failed.",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "${weather.currentTempC}°C • ${weather.weatherConditionText}",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Feels Like: ${weather.feelsLikeC}°C • Min: ${weather.minTempC}°C / Max: ${weather.maxTempC}°C",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = "Humidity: ${weather.humidityPct}% • Wind: ${weather.windSpeedKmh} km/h (${weather.windDirectionDeg}°)",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "Precipitation Probability: ${weather.precipitationProbPct}% • Model Estimated Rainfall: ${weather.estimatedRainMm} mm",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        HorizontalDivider()
                        Text(
                            text = "Forecast Source & Transparency: ${weather.sourceAttribution}\nLast Updated: ${weather.fetchedAtIst}\nNote: Values represent Open-Meteo meteorological model grid forecasts for Siwan district coordinates, not an physical rain gauge inside ${village.nameEn}.",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Next 12 Hours Forecast (Asia/Kolkata)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            items(weather.hourlyForecast) { h ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = h.timeLabel, fontWeight = FontWeight.SemiBold)
                        Text(text = "${h.tempC}°C")
                        Text(text = "Rain Prob: ${h.rainProbabilityPct}% (${h.rainMm} mm)")
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "7-Day Village Forecast (DD/MM/YYYY)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            items(weather.sevenDayForecast) { day ->
                Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = day.dateLabel, fontWeight = FontWeight.Bold)
                        Text(text = "${day.minTempC}°C - ${day.maxTempC}°C")
                        Text(
                            text = "Rain: ${day.rainProbabilityPct}% (${day.estimatedRainMm} mm)",
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AgricultureAndMandiScreen(
    viewModel: SiwanViewModel,
    lang: AppLanguage,
    village: VillageLocation,
    mandiPrices: List<MandiPrice>
) {
    var showAddPriceDialog by remember { mutableStateOf(false) }
    var commodityInput by remember { mutableStateOf("") }
    var marketInput by remember { mutableStateOf("Siwan Krishi Mandi") }
    var priceInput by remember { mutableStateOf("") }
    var unitInput by remember { mutableStateOf("Quintal") }

    if (showAddPriceDialog) {
        AlertDialog(
            onDismissRequest = { showAddPriceDialog = false },
            title = { Text("Submit Community Mandi Price") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = commodityInput,
                        onValueChange = { commodityInput = it },
                        label = { Text("Commodity (e.g., Wheat / गेहूँ, Mustard / सरसों)") }
                    )
                    OutlinedTextField(
                        value = marketInput,
                        onValueChange = { marketInput = it },
                        label = { Text("Mandi / Bazar Name") }
                    )
                    OutlinedTextField(
                        value = priceInput,
                        onValueChange = { priceInput = it },
                        label = { Text("Price in INR (₹)") }
                    )
                    OutlinedTextField(
                        value = unitInput,
                        onValueChange = { unitInput = it },
                        label = { Text("Unit (Quintal / kg)") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val p = priceInput.toDoubleOrNull() ?: 0.0
                        if (commodityInput.isNotBlank() && p > 0) {
                            viewModel.submitMandiRate(
                                commodity = commodityInput,
                                marketName = marketInput,
                                priceInr = p,
                                unit = unitInput,
                                sourceLabel = "Community Submitted • Farmer Board"
                            )
                            commodityInput = ""
                            priceInput = ""
                            showAddPriceDialog = false
                        }
                    }
                ) {
                    Text("Submit Price")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddPriceDialog = false }) {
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AppStrings.tr(lang, "Agriculture & Siwan Mandi Board", "कृषि सलाह और सीवान मंडी भाव"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Rabi/Kharif guidance & clearly labelled community mandi prices",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                Button(onClick = { showAddPriceDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Rate", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Rate")
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Seasonal Crop Reference • Siwan District (Rabi Season)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "• Wheat (गेहूँ): First crown-root irrigation (CRI stage) at 21 days after sowing. Avoid irrigation during high wind (>25 km/h).\n• Mustard (सरसों): Monitor for aphids (लाही कीट) during cloudy spells.\n• Disclaimer: General reference from Bihar Krishi Vibhag / KVK Siwan calendars. Consult KVK Siwan agronomists for soil-specific prescriptions.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        items(mandiPrices, key = { it.id }) { item ->
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = item.commodity,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${IndianFormatters.formatInr(item.priceInr)} / ${item.unit}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = "Market: ${item.marketName} • Contributor: ${item.contributorName}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Source: ${item.sourceLabel} (User-Submitted)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = {
                                viewModel.submitCivicOrContentReport(
                                    reportType = "content_report",
                                    targetType = "mandi_price",
                                    targetId = item.id,
                                    category = "Inaccurate Mandi Price",
                                    description = "Reported inaccurate rate for ${item.commodity}",
                                    locationText = item.marketName
                                )
                            }
                        ) {
                            Text("Report Rate")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NoticesBoardScreen(
    viewModel: SiwanViewModel,
    lang: AppLanguage,
    village: VillageLocation,
    notices: List<LocalNotice>
) {
    var showCreateNoticeDialog by remember { mutableStateOf(false) }
    var titleInput by remember { mutableStateOf("") }
    var bodyInput by remember { mutableStateOf("") }
    var categoryInput by remember { mutableStateOf("Electricity Outage") }
    var priorityInput by remember { mutableStateOf("normal") }
    var expiryInput by remember { mutableStateOf("20/12/2026") }

    if (showCreateNoticeDialog) {
        AlertDialog(
            onDismissRequest = { showCreateNoticeDialog = false },
            title = { Text("Publish Village Public Notice") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text("Notice Title") }
                    )
                    OutlinedTextField(
                        value = categoryInput,
                        onValueChange = { categoryInput = it },
                        label = { Text("Category (Electricity, Water, Road, Camp)") }
                    )
                    OutlinedTextField(
                        value = bodyInput,
                        onValueChange = { bodyInput = it },
                        label = { Text("Details & Instructions") },
                        minLines = 3
                    )
                    OutlinedTextField(
                        value = expiryInput,
                        onValueChange = { expiryInput = it },
                        label = { Text("Expiry Date (DD/MM/YYYY)") }
                    )
                    if (viewModel.isModeratorOrAdmin()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("normal", "high", "emergency").forEach { p ->
                                FilterChip(
                                    selected = priorityInput == p,
                                    onClick = { priorityInput = p },
                                    label = { Text(p.uppercase()) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (titleInput.isNotBlank() && bodyInput.isNotBlank()) {
                            viewModel.createLocalNotice(titleInput, bodyInput, categoryInput, priorityInput, expiryInput)
                            titleInput = ""
                            bodyInput = ""
                            showCreateNoticeDialog = false
                        }
                    }
                ) {
                    Text("Publish Notice")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateNoticeDialog = false }) {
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${village.nameEn} Public Notice Board",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Electricity, water, health camps, school notices & emergency alerts",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                Button(onClick = { showCreateNoticeDialog = true }) {
                    Text("Add Notice")
                }
            }
        }

        items(notices, key = { it.id }) { notice ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (notice.priority == "emergency") {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${notice.category} • Priority: ${notice.priority.uppercase()}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Expires: ${notice.expiryDateText}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    Text(
                        text = notice.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = notice.body,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Issued by: ${notice.authorName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun ServicesDirectoryScreen(
    viewModel: SiwanViewModel,
    lang: AppLanguage,
    services: List<ServiceListing>
) {
    val context = LocalContext.current
    var showAddServiceDialog by remember { mutableStateOf(false) }
    var nameInput by remember { mutableStateOf("") }
    var categoryInput by remember { mutableStateOf("Electrician") }
    var descInput by remember { mutableStateOf("") }
    var addressInput by remember { mutableStateOf("") }
    var phoneInput by remember { mutableStateOf("") }
    var consentChecked by remember { mutableStateOf(true) }

    if (showAddServiceDialog) {
        AlertDialog(
            onDismissRequest = { showAddServiceDialog = false },
            title = { Text("Submit Local Service Provider") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Provider / Business Name") }
                    )
                    OutlinedTextField(
                        value = categoryInput,
                        onValueChange = { categoryInput = it },
                        label = { Text("Category (Electrician, Plumber, Tractor, Tutor)") }
                    )
                    OutlinedTextField(
                        value = descInput,
                        onValueChange = { descInput = it },
                        label = { Text("Services Offered") }
                    )
                    OutlinedTextField(
                        value = addressInput,
                        onValueChange = { addressInput = it },
                        label = { Text("Tola / Village Address") }
                    )
                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { phoneInput = it },
                        label = { Text("Public Contact Phone (+91)") }
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = consentChecked, onCheckedChange = { consentChecked = it })
                        Text(
                            text = "I have explicit consent to display this contact number publicly in the village directory.",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = consentChecked && nameInput.isNotBlank() && phoneInput.isNotBlank(),
                    onClick = {
                        viewModel.submitServiceDirectoryEntry(
                            name = nameInput,
                            category = categoryInput,
                            description = descInput,
                            address = addressInput,
                            publicPhone = phoneInput,
                            openingHours = "08:00 AM - 07:00 PM"
                        )
                        nameInput = ""
                        descInput = ""
                        phoneInput = ""
                        showAddServiceDialog = false
                    }
                ) {
                    Text("Submit for Verification")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddServiceDialog = false }) {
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AppStrings.tr(lang, "Local Services Directory", "स्थानीय सेवा निर्देशिका"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Electricians, Plumbers, Tractor Services, Tutors & Doctors (Consent-verified contacts)",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                Button(onClick = { showAddServiceDialog = true }) {
                    Text("Add Listing")
                }
            }
        }

        items(services, key = { it.id }) { service ->
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = service.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Badge(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                            Text(
                                text = service.category,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(text = service.description, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "${service.village} • ${service.address} • Hours: ${service.openingHours}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (service.contactConsent && service.publicPhone.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Phone: ${service.publicPhone}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            FilledTonalButton(
                                onClick = {
                                    val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${service.publicPhone}"))
                                    context.startActivity(dialIntent)
                                }
                            ) {
                                Icon(Icons.Default.Call, contentDescription = "Call", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Call Provider")
                            }
                        }
                    }
                }
            }
        }
    }
}
