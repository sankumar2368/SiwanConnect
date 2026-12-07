package com.example.data

object AppStrings {
    fun tr(lang: AppLanguage, en: String, hi: String, bho: String = hi): String {
        return when (lang) {
            AppLanguage.ENGLISH -> en
            AppLanguage.HINDI -> hi
            AppLanguage.BHOJPURI -> bho
        }
    }

    fun greeting(lang: AppLanguage): String = tr(
        lang,
        "Pranam! Welcome to Siwan Connect",
        "प्रणाम! सीवान कनेक्ट में आपका स्वागत है",
        "प्रणाम! सीवान कनेक्ट में रउआ सब के स्वागत बा"
    )

    fun tabHome(lang: AppLanguage) = tr(lang, "Home", "होम", "घर")
    fun tabMarket(lang: AppLanguage) = tr(lang, "Market", "बाज़ार", "बाजार")
    fun tabCommunity(lang: AppLanguage) = tr(lang, "Community", "चौपाल", "चौपाल")
    fun tabChats(lang: AppLanguage) = tr(lang, "Chats", "संदेश", "बातचीत")
    fun tabProfile(lang: AppLanguage) = tr(lang, "Profile", "प्रोफ़ाइल", "प्रोफाइल")

    fun demoModeBanner(lang: AppLanguage) = tr(
        lang,
        "SAMPLE PREVIEW DATA ENABLED: Items labelled [SAMPLE] are for preview only. Real Firestore orders and posts are stored live.",
        "नमूना डेटा चालू है: [SAMPLE] लिखे आइटम केवल देखने के लिए हैं। आपके असली ऑर्डर और पोस्ट सुरक्षित रूप से सेव होते हैं।",
        "नमूना डेटा चालू बा: [SAMPLE] लिखल सामान खाली देखे खातिर बा।"
    )

    fun zeroCommissionNotice(lang: AppLanguage) = tr(
        lang,
        "0% Commission • Direct Village-to-Shopkeeper Ordering • Direct UPI & COD",
        "0% कमीशन • सीधे गाँव के दुकानदार से ऑर्डर • सीधा UPI और कैश ऑन डिलीवरी",
        "0% कमीशन • सीधे गाँव के दुकान से खरीदारी • सीधा UPI आ कैश"
    )
}

object DemoSeedData {
    val sampleShops = listOf(
        Shop(
            id = "sample_shop_kirana_1",
            ownerId = "demo_owner_1",
            ownerName = "Mohan Prasad",
            name = "[SAMPLE] Maa Tara Kirana & General Store",
            category = "Kirana",
            description = "Fresh daily rations, mustard oil, atta, spices, and household essentials in Dhobwaliya.",
            address = "Main Chauraha, Near Kali Mandir, Dhobwaliya",
            village = "Dhobwaliya",
            phone = "+91 98010 11223",
            openingHours = "06:30 AM - 09:00 PM",
            deliveryAvailable = true,
            pickupAvailable = true,
            deliveryRadiusKm = 5.0,
            deliveryCharge = 15.0,
            minOrderAmount = 100.0,
            upiId = "maatara.dhobwaliya@upi",
            upiPayeeName = "Maa Tara Kirana Store",
            operatingStatus = "open",
            approvalStatus = "approved",
            rating = 4.8,
            sampleRecord = true
        ),
        Shop(
            id = "sample_shop_sweets_2",
            ownerId = "demo_owner_2",
            ownerName = "Brijesh साह (Sah)",
            name = "[SAMPLE] Siwan Mishthan & Dairy Bhandar",
            category = "Sweets",
            description = "Pure desi ghee peda, rasgulla, fresh paneer, curd, and morning cow milk.",
            address = "Station Road, Dhobwaliya - Siwan Link",
            village = "Dhobwaliya",
            phone = "+91 99340 44556",
            openingHours = "06:00 AM - 09:30 PM",
            deliveryAvailable = true,
            pickupAvailable = true,
            deliveryRadiusKm = 6.0,
            deliveryCharge = 20.0,
            minOrderAmount = 150.0,
            upiId = "siwanmishthan@upi",
            upiPayeeName = "Siwan Mishthan Bhandar",
            operatingStatus = "open",
            approvalStatus = "approved",
            rating = 4.9,
            sampleRecord = true
        ),
        Shop(
            id = "sample_shop_veg_3",
            ownerId = "demo_owner_3",
            ownerName = "Ramashankar Kushwaha",
            name = "[SAMPLE] Kisan Taaza Sabzi & Fruit Kendra",
            category = "Vegetables",
            description = "Farm-fresh local seasonal vegetables harvested daily from Dhobwaliya fields.",
            address = "Panchayat Bhawan Road, Dhobwaliya",
            village = "Dhobwaliya",
            phone = "+91 94310 77889",
            openingHours = "06:00 AM - 08:00 PM",
            deliveryAvailable = true,
            pickupAvailable = true,
            deliveryRadiusKm = 4.0,
            deliveryCharge = 10.0,
            minOrderAmount = 80.0,
            upiId = "kisansabzi@upi",
            upiPayeeName = "Kisan Sabzi Kendra",
            operatingStatus = "open",
            approvalStatus = "approved",
            rating = 4.7,
            sampleRecord = true
        )
    )

    val sampleProducts = listOf(
        Product(
            id = "sample_prod_1",
            shopId = "sample_shop_kirana_1",
            shopName = "[SAMPLE] Maa Tara Kirana & General Store",
            ownerId = "demo_owner_1",
            village = "Dhobwaliya",
            name = "Shudh Kachchi Ghani Mustard Oil (सरसों तेल)",
            category = "Kirana",
            description = "Pure cold-pressed mustard oil for traditional Bihar cooking.",
            priceInr = 165.0,
            unit = "litre",
            stockCount = 40L,
            available = true,
            sampleRecord = true
        ),
        Product(
            id = "sample_prod_2",
            shopId = "sample_shop_kirana_1",
            shopName = "[SAMPLE] Maa Tara Kirana & General Store",
            ownerId = "demo_owner_1",
            village = "Dhobwaliya",
            name = "Chakki Fresh Gehu Atta (गेहूँ का आटा - 5 kg)",
            category = "Grocery",
            description = "Locally milled whole wheat flour from Siwan farms.",
            priceInr = 215.0,
            unit = "packet",
            stockCount = 25L,
            available = true,
            sampleRecord = true
        ),
        Product(
            id = "sample_prod_3",
            shopId = "sample_shop_kirana_1",
            shopName = "[SAMPLE] Maa Tara Kirana & General Store",
            ownerId = "demo_owner_1",
            village = "Dhobwaliya",
            name = "Sattu (शुद्ध चना सत्तू)",
            category = "Grocery",
            description = "Roasted gram flour ideal for litti chokha and refreshing sattu drink.",
            priceInr = 120.0,
            unit = "kg",
            stockCount = 30L,
            available = true,
            sampleRecord = true
        ),
        Product(
            id = "sample_prod_4",
            shopId = "sample_shop_sweets_2",
            shopName = "[SAMPLE] Siwan Mishthan & Dairy Bhandar",
            ownerId = "demo_owner_2",
            village = "Dhobwaliya",
            name = "Desi Khoa Peda (देसी खोया पेड़ा)",
            category = "Sweets",
            description = "Freshly prepared traditional milk peda with cardamom.",
            priceInr = 380.0,
            unit = "kg",
            stockCount = 15L,
            available = true,
            sampleRecord = true
        ),
        Product(
            id = "sample_prod_5",
            shopId = "sample_shop_sweets_2",
            shopName = "[SAMPLE] Siwan Mishthan & Dairy Bhandar",
            ownerId = "demo_owner_2",
            village = "Dhobwaliya",
            name = "Taaza Malai Paneer (ताज़ा पनीर)",
            category = "Dairy",
            description = "Soft fresh dairy paneer made every morning.",
            priceInr = 340.0,
            unit = "kg",
            stockCount = 12L,
            available = true,
            sampleRecord = true
        ),
        Product(
            id = "sample_prod_6",
            shopId = "sample_shop_veg_3",
            shopName = "[SAMPLE] Kisan Taaza Sabzi & Fruit Kendra",
            ownerId = "demo_owner_3",
            village = "Dhobwaliya",
            name = "Desi Naya Aloo (ताज़ा नया आलू)",
            category = "Vegetables",
            description = "Freshly dug new harvest potatoes from Dhobwaliya fields.",
            priceInr = 28.0,
            unit = "kg",
            stockCount = 80L,
            available = true,
            sampleRecord = true
        ),
        Product(
            id = "sample_prod_7",
            shopId = "sample_shop_veg_3",
            shopName = "[SAMPLE] Kisan Taaza Sabzi & Fruit Kendra",
            ownerId = "demo_owner_3",
            village = "Dhobwaliya",
            name = "Taaza Phool Gobhi (फूलगोभी)",
            category = "Vegetables",
            description = "Crisp white winter cauliflower directly from local farmers.",
            priceInr = 25.0,
            unit = "piece",
            stockCount = 35L,
            available = true,
            sampleRecord = true
        )
    )

    val samplePosts = listOf(
        CommunityPost(
            id = "sample_post_1",
            authorId = "demo_admin",
            authorName = "Gram Panchayat Notice Desk (Sample)",
            village = "Dhobwaliya",
            category = "Government Schemes",
            content = "[SAMPLE PREVIEW] PM-Kisan e-KYC & Agriculture Input Subsidy camp will be held at Dhobwaliya Panchayat Bhawan this Thursday from 10:00 AM to 4:00 PM. Bring Aadhaar and land passbook.",
            likesCount = 24L,
            commentsCount = 5L,
            moderationStatus = "published",
            officialAnnouncement = true,
            pinned = true,
            sampleRecord = true
        ),
        CommunityPost(
            id = "sample_post_2",
            authorId = "demo_farmer_1",
            authorName = "Arvind Singh (Farmer)",
            village = "Dhobwaliya",
            category = "Agriculture",
            content = "[SAMPLE PREVIEW] Wheat sowing (गेहूँ की बुवाई) has progressed well across the eastern canal belt. Fellow farmers needing certified HD-2967 seed or rotavator booking can connect in the Kisan group.",
            likesCount = 18L,
            commentsCount = 3L,
            moderationStatus = "published",
            officialAnnouncement = false,
            pinned = false,
            sampleRecord = true
        )
    )

    val sampleNotices = listOf(
        LocalNotice(
            id = "sample_notice_1",
            authorId = "demo_admin",
            authorName = "Electricity Maintenance Desk (Sample)",
            title = "[SAMPLE] Scheduled Feeder Maintenance - 11KV Siwan Rural",
            body = "Power supply in Dhobwaliya and Ziradei feeder will remain paused for tree-trimming and transformer servicing between 11:00 AM and 02:00 PM tomorrow. Please charge water pumps and phones in advance.",
            category = "Electricity Outage",
            village = "Dhobwaliya",
            priority = "high",
            expiryDateText = "10/12/2026",
            sampleRecord = true
        ),
        LocalNotice(
            id = "sample_notice_2",
            authorId = "demo_admin",
            authorName = "Health Sub-Centre Dhobwaliya (Sample)",
            title = "[SAMPLE] Free Eye Checkup & Immunization Camp",
            body = "Routine childhood immunization and senior citizen cataract screening camp at Primary School compound on Saturday 09:00 AM.",
            category = "Health Camp",
            village = "Dhobwaliya",
            priority = "normal",
            expiryDateText = "14/12/2026",
            sampleRecord = true
        )
    )

    val sampleMandiPrices = listOf(
        MandiPrice(
            id = "sample_mandi_1",
            contributorId = "demo_farmer_1",
            contributorName = "Rajeshwar Mahto",
            commodity = "Wheat (गेहूँ - लोकवन/HD)",
            marketName = "Siwan Krishi Mandi",
            village = "Dhobwaliya",
            priceInr = 2425.0,
            unit = "Quintal",
            sourceLabel = "[SAMPLE] Community Reported • Siwan Mandi",
            verifiedEntry = true,
            sampleRecord = true
        ),
        MandiPrice(
            id = "sample_mandi_2",
            contributorId = "demo_farmer_2",
            contributorName = "Dinesh Kushwaha",
            commodity = "Mustard Seed (सरसों / राई)",
            marketName = "Siwan Krishi Mandi",
            village = "Dhobwaliya",
            priceInr = 5650.0,
            unit = "Quintal",
            sourceLabel = "[SAMPLE] Community Reported • Siwan Mandi",
            verifiedEntry = true,
            sampleRecord = true
        ),
        MandiPrice(
            id = "sample_mandi_3",
            contributorId = "demo_farmer_3",
            contributorName = "Suresh प्रसाद",
            commodity = "Paddy (धान - सामान्य)",
            marketName = "Mairwa Bazar Mandi",
            village = "Dhobwaliya",
            priceInr = 2300.0,
            unit = "Quintal",
            sourceLabel = "[SAMPLE] Community Reported • Mairwa Mandi",
            verifiedEntry = false,
            sampleRecord = true
        )
    )

    val sampleServices = listOf(
        ServiceListing(
            id = "sample_service_1",
            providerId = "demo_provider_1",
            name = "[SAMPLE] Santosh Electrical & Motor Winding",
            category = "Electrician",
            description = "House wiring, inverter repair, submersible pump starter and fan repair across Dhobwaliya.",
            village = "Dhobwaliya",
            address = "Near Middle School, Dhobwaliya",
            publicPhone = "+91 98011 22334",
            contactConsent = true,
            openingHours = "08:00 AM - 07:00 PM",
            verificationStatus = "verified",
            sampleRecord = true
        ),
        ServiceListing(
            id = "sample_service_2",
            providerId = "demo_provider_2",
            name = "[SAMPLE] Yadav Tractor, Rotavator & Thresher Seva",
            category = "Tractor & Agri Equipment",
            description = "Field ploughing, rotavator tilling, seed drill sowing, and trolley transport on hourly rental.",
            village = "Dhobwaliya",
            address = "Canal Road, Tola West, Dhobwaliya",
            publicPhone = "+91 99342 55667",
            contactConsent = true,
            openingHours = "05:30 AM - 08:00 PM",
            verificationStatus = "verified",
            sampleRecord = true
        ),
        ServiceListing(
            id = "sample_service_3",
            providerId = "demo_provider_3",
            name = "[SAMPLE] Pragati Maths & Science Coaching Centre",
            category = "Tutor",
            description = "Class 6 to 12 Bihar Board & CBSE tuition in Mathematics, Science, and English.",
            village = "Dhobwaliya",
            address = "kali Mandir Road, Dhobwaliya",
            publicPhone = "+91 91234 88990",
            contactConsent = true,
            openingHours = "06:30 AM - 10:00 AM & 03:30 PM - 06:30 PM",
            verificationStatus = "verified",
            sampleRecord = true
        )
    )
}
