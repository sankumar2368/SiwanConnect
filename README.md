# Siwan Connect (सीवान कनेक्ट) — Dhobwaliya & Siwan Digital Ecosystem

**Siwan Connect** is a production-oriented village and district digital ecosystem built for **Dhobwaliya, Siwan, Bihar (PIN 841226)** and neighbouring blocks (Siwan Town, Mairwa, Ziradei, Maharajganj, Barharia, Hussainganj).

## Key Capabilities
1. **Authentication & Privacy-First User Profiles**:
   - Powered by Firebase Authentication with Google Sign-In (`CredentialManager` / `GetSignInWithGoogleOption`).
   - Role-based access control (`customer`, `shopkeeper`, `moderator`, `super_admin`) enforced at the Firestore security rules layer (`firestore.rules`).
   - Phone numbers, emails, and exact residential delivery coordinates remain strictly private by default.
2. **Local Marketplace & Single-Shop Cart (0% Commission)**:
   - Supports Kirana, Grocery, Vegetables, Fruits, Sweets, Dairy, Bakery, Snacks, Household Essentials, and Stationery.
   - Enforces single-shop checkout per order with transparent INR item subtotals, delivery charges, and shop pickup (`₹0` delivery).
3. **Direct External UPI Intent & Cash on Delivery (COD)**:
   - Generates standard `upi://pay` deep links (`pa`, `pn`, `am`, `cu=INR`, `tn`) to open external UPI apps (GPay, PhonePe, Paytm, BHIM) directly, with one-tap UPI ID copy fallback.
   - Never requests a UPI PIN inside the app and never holds customer funds.
   - Supports auditable payment states (`pending`, `customer_claimed_paid`, `verified_paid`, `pending_collection`, `collected`, `disputed`) where the shopkeeper verifies their bank/UPI statement before marking payment verified.
4. **Village Chaupal (Community Feed) & Text-Only Chats**:
   - Community posts clearly distinguish `COMMUNITY SUBMITTED` posts from `ADMIN VERIFIED` official announcements.
   - Text-only 1-to-1 and village group messaging protected by participant-scoped Firestore rules (`memberUids`).
5. **Live Open-Meteo Weather & Agriculture Mandi Board**:
   - Real-time Open-Meteo grid forecast for Siwan villages (`Asia/Kolkata` timezone, `DD/MM/YYYY` dates) with 15-minute caching, stale-data banner, and explicit grid-forecast vs. rain-gauge attribution.
   - Seasonal Rabi/Kharif crop guidance and a community Mandi price board with reporting for inaccurate rates.
6. **Public Notice Board, Local Services Directory & Governance**:
   - Electricity, water, health camp, and emergency alerts, consent-verified local service providers (Electricians, Tractor Services, Tutors, Plumbers), and civic issue reporting.

## Firebase Configuration & Deployment Guide
- **Provisioned Project ID**: `gen-lang-client-0598557493`
- **Named Firestore Database**: Configured in `app/src/main/res/values/firebase_applet_config.xml` (`R.string.firestore_database_id`).
- **Security Rules Verification**: Run `FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js` against the local Firestore emulator.
- **Future Roadmap**: Optional delivery partner assignment and additional Firebase console extensions (such as Cloud Storage for media or FCM background push tokens) can be enabled directly in the Firebase Console.
