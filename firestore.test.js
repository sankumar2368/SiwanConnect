const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const CUSTOMER_UID = "customer_ramesh_1";
const SHOPKEEPER_UID = "shopkeeper_mohan_2";
const OTHER_UID = "stranger_3";
const ADMIN_UID = "admin_sandeep_1";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("shops").get());
  await assertFails(unauthDb.collection("users").doc(CUSTOMER_UID).get());
  await assertFails(unauthDb.collection("orders").get());
});

test("User profile creation enforces customer role and PII isolation", async () => {
  const customerDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Cannot self-assign super_admin
  await assertFails(
    customerDb.collection("users").doc(CUSTOMER_UID).set({
      userId: CUSTOMER_UID,
      fullName: "Ramesh Kumar",
      email: "ramesh@example.com",
      phone: "+919876543210",
      village: "Dhobwaliya",
      about: "Farmer in Dhobwaliya",
      role: "super_admin",
      accountStatus: "active",
      publicProfile: true,
      defaultAddressText: "Near Kali Mandir, Dhobwaliya",
      defaultAddressLat: 26.22,
      defaultAddressLng: 84.36,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid customer profile succeeds
  await assertSucceeds(
    customerDb.collection("users").doc(CUSTOMER_UID).set({
      userId: CUSTOMER_UID,
      fullName: "Ramesh Kumar",
      email: "ramesh@example.com",
      phone: "+919876543210",
      village: "Dhobwaliya",
      about: "Farmer in Dhobwaliya",
      role: "customer",
      accountStatus: "active",
      publicProfile: true,
      defaultAddressText: "Near Kali Mandir, Dhobwaliya",
      defaultAddressLat: 26.22,
      defaultAddressLng: 84.36,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Another non-admin user cannot read private PII profile
  await assertFails(otherDb.collection("users").doc(CUSTOMER_UID).get());
  await assertSucceeds(customerDb.collection("users").doc(CUSTOMER_UID).get());
});

test("Shop creation defaults to pending and only Super Admin can approve", async () => {
  const shopDb = testEnv.authenticatedContext(SHOPKEEPER_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "sandeepk.desk@gmail.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  // Shopkeeper cannot create pre-approved shop
  await assertFails(
    shopDb.collection("shops").doc("shop_1").set({
      ownerId: SHOPKEEPER_UID,
      ownerName: "Mohan Prasad",
      name: "Maa Tara Kirana Store",
      category: "Kirana",
      description: "Daily essentials & groceries in Dhobwaliya",
      address: "Main Road, Dhobwaliya",
      village: "Dhobwaliya",
      phone: "+919812345678",
      openingHours: "07:00 AM - 09:00 PM",
      deliveryAvailable: true,
      pickupAvailable: true,
      deliveryRadiusKm: 5,
      deliveryCharge: 15,
      minOrderAmount: 100,
      upiId: "maatara@upi",
      upiPayeeName: "Maa Tara Kirana",
      operatingStatus: "open",
      approvalStatus: "approved",
      rating: 4.7,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid pending shop creation succeeds
  await assertSucceeds(
    shopDb.collection("shops").doc("shop_1").set({
      ownerId: SHOPKEEPER_UID,
      ownerName: "Mohan Prasad",
      name: "Maa Tara Kirana Store",
      category: "Kirana",
      description: "Daily essentials & groceries in Dhobwaliya",
      address: "Main Road, Dhobwaliya",
      village: "Dhobwaliya",
      phone: "+919812345678",
      openingHours: "07:00 AM - 09:00 PM",
      deliveryAvailable: true,
      pickupAvailable: true,
      deliveryRadiusKm: 5,
      deliveryCharge: 15,
      minOrderAmount: 100,
      upiId: "maatara@upi",
      upiPayeeName: "Maa Tara Kirana",
      operatingStatus: "open",
      approvalStatus: "pending",
      rating: 4.7,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Super Admin can approve shop
  await assertSucceeds(
    adminDb.collection("shops").doc("shop_1").update({
      approvalStatus: "approved",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Order workflow: Customer places order & claims UPI UTR, only Shopkeeper can mark verified_paid", async () => {
  const customerDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const shopDb = testEnv.authenticatedContext(SHOPKEEPER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const now = new Date(Date.now() - 3000);

  // Customer cannot create order as already verified_paid
  await assertFails(
    customerDb.collection("orders").doc("order_101").set({
      orderNumber: "SWN-2026-101",
      customerId: CUSTOMER_UID,
      customerName: "Ramesh Kumar",
      customerPhone: "+919876543210",
      shopId: "shop_1",
      shopName: "Maa Tara Kirana Store",
      shopOwnerId: SHOPKEEPER_UID,
      village: "Dhobwaliya",
      itemsSummary: "Aashirvaad Atta 5kg x1, Mustard Oil 1L x1",
      itemCount: 2,
      subtotalInr: 410,
      deliveryChargeInr: 15,
      discountInr: 0,
      finalAmountInr: 425,
      fulfillmentType: "home_delivery",
      deliveryAddress: "Near Kali Mandir, Dhobwaliya",
      deliveryInstructions: "Call on arrival",
      orderStatus: "placed",
      statusReason: "",
      estimatedDeliveryTime: "45 mins",
      paymentMethod: "upi",
      paymentStatus: "verified_paid",
      upiTransactionRef: "434512349876",
      paymentNote: "",
      statusHistoryLog: "07/12/2026: Order placed",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid order creation with pending UPI status
  await assertSucceeds(
    customerDb.collection("orders").doc("order_101").set({
      orderNumber: "SWN-2026-101",
      customerId: CUSTOMER_UID,
      customerName: "Ramesh Kumar",
      customerPhone: "+919876543210",
      shopId: "shop_1",
      shopName: "Maa Tara Kirana Store",
      shopOwnerId: SHOPKEEPER_UID,
      village: "Dhobwaliya",
      itemsSummary: "Aashirvaad Atta 5kg x1, Mustard Oil 1L x1",
      itemCount: 2,
      subtotalInr: 410,
      deliveryChargeInr: 15,
      discountInr: 0,
      finalAmountInr: 425,
      fulfillmentType: "home_delivery",
      deliveryAddress: "Near Kali Mandir, Dhobwaliya",
      deliveryInstructions: "Call on arrival",
      orderStatus: "placed",
      statusReason: "",
      estimatedDeliveryTime: "45 mins",
      paymentMethod: "upi",
      paymentStatus: "pending",
      upiTransactionRef: "",
      paymentNote: "",
      statusHistoryLog: "07/12/2026: Order placed",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Customer submits UTR and claims paid
  await assertSucceeds(
    customerDb.collection("orders").doc("order_101").update({
      upiTransactionRef: "434599887766",
      paymentStatus: "customer_claimed_paid",
      paymentNote: "Paid via PhonePe",
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  // Customer cannot self-verify payment
  await assertFails(
    customerDb.collection("orders").doc("order_101").update({
      paymentStatus: "verified_paid",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Shopkeeper verifies payment and accepts order
  await assertSucceeds(
    shopDb.collection("orders").doc("order_101").update({
      orderStatus: "accepted",
      paymentStatus: "verified_paid",
      estimatedDeliveryTime: "30 mins",
      statusHistoryLog: "07/12/2026: Order placed | UPI verified & Accepted by shop",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Unrelated user cannot view the order
  await assertFails(otherDb.collection("orders").doc("order_101").get());

  // Customer filtered query succeeds
  await assertSucceeds(
    customerDb.collection("orders").where("customerId", "==", CUSTOMER_UID).get()
  );
});

test("Chat threads & messages restrict read/write to memberUids", async () => {
  const customerDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    customerDb.collection("chats").doc("thread_1").set({
      name: "Dhobwaliya Kisan Group",
      description: "Farming & Mandi discussions",
      village: "Dhobwaliya",
      groupChat: true,
      publicGroup: false,
      ownerId: CUSTOMER_UID,
      memberUids: [CUSTOMER_UID, SHOPKEEPER_UID],
      lastMessageText: "Pranam sabhi kisan bhaiyon ko",
      lastSenderName: "Ramesh Kumar",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Non-member cannot read private thread
  await assertFails(otherDb.collection("chats").doc("thread_1").get());

  // Member can post a text message
  await assertSucceeds(
    customerDb.collection("chats").doc("thread_1").collection("messages").doc("msg_1").set({
      threadId: "thread_1",
      senderId: CUSTOMER_UID,
      senderName: "Ramesh Kumar",
      memberUids: [CUSTOMER_UID, SHOPKEEPER_UID],
      text: "Aaj gehu ka mandi bhav kya hai?",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Non-member cannot read messages
  await assertFails(
    otherDb.collection("chats").doc("thread_1").collection("messages").doc("msg_1").get()
  );
});
