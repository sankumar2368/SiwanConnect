package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class AppLanguage(val code: String, val displayName: String) {
    ENGLISH("en", "English"),
    HINDI("hi", "हिन्दी (Hindi)"),
    BHOJPURI("bho", "भोजपुरी (Bhojpuri)")
}

@Keep
@IgnoreExtraProperties
data class VillageLocation(
    val nameEn: String = "Dhobwaliya",
    val nameHi: String = "धोबवलिया",
    val blockName: String = "Siwan Sadar",
    val district: String = "Siwan",
    val latitude: Double = 26.2245,
    val longitude: Double = 84.3612,
    val pincode: String = "841226"
)

val SIWAN_VILLAGES = listOf(
    VillageLocation("Dhobwaliya", "धोबवलिया", "Siwan Sadar", "Siwan", 26.2245, 84.3612, "841226"),
    VillageLocation("Siwan Town", "सीवान शहर", "Siwan Sadar", "Siwan", 26.2205, 84.3560, "841226"),
    VillageLocation("Mairwa", "मैरवा", "Mairwa", "Siwan", 26.2351, 84.1528, "841239"),
    VillageLocation("Ziradei", "जीरादेई", "Ziradei", "Siwan", 26.2018, 84.2610, "841245"),
    VillageLocation("Maharajganj", "महाराजगंज", "Maharajganj", "Siwan", 26.1120, 84.4922, "841238"),
    VillageLocation("Barharia", "बड़हरिया", "Barharia", "Siwan", 26.3204, 84.4519, "841232"),
    VillageLocation("Hussainganj", "हुसैनगंज", "Hussainganj", "Siwan", 26.1610, 84.3240, "841237")
)

val MARKET_CATEGORIES = listOf(
    "All",
    "Kirana",
    "Grocery",
    "Vegetables",
    "Fruits",
    "Sweets",
    "Dairy",
    "Bakery",
    "Snacks",
    "Household Essentials",
    "Stationery",
    "Other Local Products"
)

val PRODUCT_UNITS = listOf("kg", "gram", "litre", "piece", "packet", "dozen", "quintal")

val POST_CATEGORIES = listOf(
    "All",
    "Local News",
    "Agriculture",
    "Education",
    "Jobs",
    "Government Schemes",
    "Events",
    "Lost and Found",
    "Public Issues",
    "Business Offers",
    "General"
)

val SERVICE_CATEGORIES = listOf(
    "All",
    "Electrician",
    "Plumber",
    "Mechanic",
    "Tutor",
    "Doctor / Clinic",
    "Tailor",
    "Tractor & Agri Equipment",
    "Transport & Tempo"
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val village: String = "Dhobwaliya",
    val about: String = "",
    val role: String = "customer", // customer, shopkeeper, moderator, super_admin
    val accountStatus: String = "active", // active, suspended, deletion_requested
    val publicProfile: Boolean = true,
    val defaultAddressText: String = "",
    val defaultAddressLat: Double = 26.2245,
    val defaultAddressLng: Double = 84.3612,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Shop(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val name: String = "",
    val category: String = "Kirana",
    val description: String = "",
    val address: String = "",
    val village: String = "Dhobwaliya",
    val phone: String = "",
    val openingHours: String = "07:00 AM - 09:00 PM",
    val deliveryAvailable: Boolean = true,
    val pickupAvailable: Boolean = true,
    val deliveryRadiusKm: Double = 5.0,
    val deliveryCharge: Double = 15.0,
    val minOrderAmount: Double = 100.0,
    val upiId: String = "",
    val upiPayeeName: String = "",
    val operatingStatus: String = "open", // open, closed
    val approvalStatus: String = "pending", // pending, approved, rejected
    val rating: Double = 4.6,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val sampleRecord: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val shopId: String = "",
    val shopName: String = "",
    val ownerId: String = "",
    val village: String = "Dhobwaliya",
    val name: String = "",
    val category: String = "Kirana",
    val description: String = "",
    val priceInr: Double = 0.0,
    val unit: String = "kg",
    val stockCount: Long = 10L,
    val available: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val sampleRecord: Boolean = false
)

data class CartItem(
    val product: Product,
    val quantity: Int = 1
) {
    val lineTotalInr: Double get() = product.priceInr * quantity
}

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val orderNumber: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val shopId: String = "",
    val shopName: String = "",
    val shopOwnerId: String = "",
    val village: String = "Dhobwaliya",
    val itemsSummary: String = "",
    val itemCount: Long = 1L,
    val subtotalInr: Double = 0.0,
    val deliveryChargeInr: Double = 0.0,
    val discountInr: Double = 0.0,
    val finalAmountInr: Double = 0.0,
    val fulfillmentType: String = "home_delivery", // home_delivery, pickup
    val deliveryAddress: String = "",
    val deliveryInstructions: String = "",
    val orderStatus: String = "placed", // placed, accepted, rejected, preparing, packed, ready_for_pickup, out_for_delivery, delivered, cancelled
    val statusReason: String = "",
    val estimatedDeliveryTime: String = "45 mins",
    val paymentMethod: String = "upi", // upi, cod
    val paymentStatus: String = "pending", // pending, customer_claimed_paid, verification_pending, verified_paid, rejected, disputed, refunded_outside_app, pending_collection, collected
    val upiTransactionRef: String = "",
    val paymentNote: String = "",
    val statusHistoryLog: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val sampleRecord: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class CommunityPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val village: String = "Dhobwaliya",
    val category: String = "Local News",
    val content: String = "",
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val moderationStatus: String = "published", // pending, published, rejected, flagged
    val officialAnnouncement: Boolean = false,
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val sampleRecord: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class PostComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatThread(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val village: String = "Dhobwaliya",
    val groupChat: Boolean = true,
    val publicGroup: Boolean = true,
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val lastMessageText: String = "",
    val lastSenderName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val threadId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val memberUids: List<String> = emptyList(),
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MandiPrice(
    @DocumentId val id: String = "",
    val contributorId: String = "",
    val contributorName: String = "",
    val commodity: String = "",
    val marketName: String = "Siwan Mandi",
    val village: String = "Dhobwaliya",
    val priceInr: Double = 0.0,
    val unit: String = "Quintal",
    val sourceLabel: String = "Farmer Reported",
    val verifiedEntry: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    val sampleRecord: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class LocalNotice(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "Public Notice",
    val village: String = "Dhobwaliya",
    val priority: String = "normal", // normal, high, emergency
    val expiryDateText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    val sampleRecord: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class ServiceListing(
    @DocumentId val id: String = "",
    val providerId: String = "",
    val name: String = "",
    val category: String = "Electrician",
    val description: String = "",
    val village: String = "Dhobwaliya",
    val address: String = "",
    val publicPhone: String = "",
    val contactConsent: Boolean = true,
    val openingHours: String = "08:00 AM - 07:00 PM",
    val verificationStatus: String = "verified", // pending, verified, rejected
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val sampleRecord: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class IssueReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val reporterName: String = "",
    val reportType: String = "civic_problem", // content_report, civic_problem, order_dispute
    val targetType: String = "village_infrastructure",
    val targetId: String = "general",
    val category: String = "Damaged Road",
    val village: String = "Dhobwaliya",
    val description: String = "",
    val locationText: String = "",
    val status: String = "open", // open, acknowledged, resolved, dismissed
    val resolutionNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object IndianFormatters {
    private val istTimeZone: TimeZone = TimeZone.getTimeZone("Asia/Kolkata")

    fun formatDateIst(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: Date()
        val sdf = SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.forLanguageTag("en-IN"))
        sdf.timeZone = istTimeZone
        return sdf.format(date)
    }

    fun formatShortDateIst(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: Date()
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.forLanguageTag("en-IN"))
        sdf.timeZone = istTimeZone
        return sdf.format(date)
    }

    fun formatInr(amount: Double): String {
        return if (amount % 1.0 == 0.0) {
            "₹${amount.toLong()}"
        } else {
            String.format(Locale.forLanguageTag("en-IN"), "₹%.2f", amount)
        }
    }
}
