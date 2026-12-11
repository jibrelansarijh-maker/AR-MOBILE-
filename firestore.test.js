const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_uid_01";
const ADMIN_EMAIL = "ar3095643@gmail.com";
const ALICE_UID = "alice_uid_01";
const BOB_UID = "bob_uid_02";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function spoofedUnverifiedAdminContext() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
}

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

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

test("Unauthenticated users are blocked from all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("products").get());
  await assertFails(unauthDb.collection("repairs").get());
  await assertFails(unauthDb.collection("offers").get());
  await assertFails(unauthDb.collection("orders").get());
  await assertFails(unauthDb.collection("product_costs").get());
  await assertFails(unauthDb.collection("expenses").get());
});

test("Spoofed unverified admin email is rejected", async () => {
  const spoofDb = spoofedUnverifiedAdminContext().firestore();
  const ts = pastDate();
  await assertFails(
    spoofDb.collection("products").doc("prod_1").set({
      name: "Fake Product",
      description: "Test",
      category: "Earbuds",
      sellingPrice: 1000,
      discountPrice: 900,
      stock: 5,
      imageUrl: "cat:earbuds",
      featured: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Admin can manage products and admin-only product_costs; customers can only read products", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const ts = pastDate();

  // Admin creates product + cost
  await assertSucceeds(
    adminDb.collection("products").doc("prod_earbuds_1").set({
      name: "AR Pro Buds ANC",
      description: "Active noise cancellation earbuds",
      category: "Earbuds",
      sellingPrice: 1999,
      discountPrice: 1499,
      stock: 12,
      imageUrl: "cat:earbuds",
      featured: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    adminDb.collection("product_costs").doc("prod_earbuds_1").set({
      productId: "prod_earbuds_1",
      purchasePrice: 950,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Customer can read products, CANNOT read product_costs or write products
  await assertSucceeds(aliceDb.collection("products").get());
  await assertSucceeds(aliceDb.collection("products").doc("prod_earbuds_1").get());
  await assertFails(aliceDb.collection("product_costs").doc("prod_earbuds_1").get());
  await assertFails(aliceDb.collection("product_costs").get());
  await assertFails(
    aliceDb.collection("products").doc("prod_earbuds_1").update({
      stock: 0,
      updatedAt: pastDate(1000),
    })
  );

  // Reject ghost field or @DocumentId `id` field in product
  await assertFails(
    adminDb.collection("products").doc("prod_ghost").set({
      id: "prod_ghost",
      name: "Ghost",
      description: "Test",
      category: "Earbuds",
      sellingPrice: 500,
      discountPrice: 400,
      stock: 1,
      imageUrl: "cat:earbuds",
      featured: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Customer profile isolation and role escalation protection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  // Alice cannot self-assign admin role
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "admin",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice creates valid customer profile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      phone: "9876543210",
      address: "Khanapur",
      role: "customer",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob cannot read or list users
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
});

test("User cart subcollection CRUD isolated by userId", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cart").doc("prod_1").set({
      productId: "prod_1",
      productName: "Fast Charger 33W",
      imageUrl: "cat:chargers",
      unitPrice: 699,
      quantity: 2,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("cart").get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cart").doc("prod_1").update({
      quantity: 3,
      updatedAt: pastDate(1000),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cart").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cart").doc("prod_1").delete());
});

test("Orders: customer filtered query & lifecycle, admin confirmation, cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = adminContext().firestore();
  const ts = pastDate();

  // Customer cannot create order already Confirmed or stockDeducted=true
  await assertFails(
    aliceDb.collection("orders").doc("ord_bad").set({
      userId: ALICE_UID,
      customerName: "Alice",
      customerPhone: "9876543210",
      customerAddress: "Khanapur",
      notes: "",
      items: [{ productId: "prod_1", productName: "Charger", quantity: 1, unitPrice: 699 }],
      totalAmount: 699,
      status: "Confirmed",
      stockDeducted: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid order creation by Alice
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1").set({
      userId: ALICE_UID,
      customerName: "Alice",
      customerPhone: "9876543210",
      customerAddress: "Abdullah Chowk, Khanapur",
      notes: "Call on arrival",
      items: [{ productId: "prod_1", productName: "Charger", quantity: 1, unitPrice: 699 }],
      totalAmount: 699,
      status: "Pending",
      stockDeducted: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered query succeeds for Alice; unfiltered fails for Alice
  await assertSucceeds(aliceDb.collection("orders").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("orders").get());

  // Bob cannot read Alice's order
  await assertFails(bobDb.collection("orders").doc("ord_1").get());

  // Admin can list all orders and confirm ord_1
  await assertSucceeds(adminDb.collection("orders").get());
  await assertSucceeds(
    adminDb.collection("orders").doc("ord_1").update({
      status: "Confirmed",
      stockDeducted: true,
      updatedAt: pastDate(1000),
    })
  );

  // Once Confirmed, Alice cannot cancel it
  await assertFails(
    aliceDb.collection("orders").doc("ord_1").update({
      status: "Cancelled",
      updatedAt: pastDate(500),
    })
  );
});

test("Repairs, Offers, Enquiries, and Admin-only Expenses", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    adminDb.collection("repairs").doc("rep_1").set({
      serviceName: "AMOLED Display Replacement",
      category: "Display Repair",
      description: "Original grade display with 90-day warranty",
      price: 2499,
      estimatedTime: "45 mins",
      warranty: "90 Days",
      imageUrl: "cat:display",
      available: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("repairs").get());
  await assertFails(aliceDb.collection("repairs").doc("rep_1").update({ price: 1, updatedAt: pastDate(1000) }));

  await assertSucceeds(
    adminDb.collection("offers").doc("off_1").set({
      title: "Festive Audio Sale",
      subtitle: "Flat 20% off on Earbuds & Neckbands",
      badgeText: "20% OFF",
      discountPercent: 20,
      code: "ARMOBILE20",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("offers").get());

  // Customer enquiry
  await assertSucceeds(
    aliceDb.collection("enquiries").doc("enq_1").set({
      userId: ALICE_UID,
      customerName: "Alice",
      customerPhone: "9876543210",
      enquiryType: "Product",
      subject: "Bulk enquiry",
      message: "Need 2 chargers",
      productId: "prod_1",
      productName: "Fast Charger 33W",
      quantity: 2,
      status: "New",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("enquiries").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("enquiries").get());
  await assertSucceeds(adminDb.collection("enquiries").get());

  // Admin expenses
  await assertSucceeds(
    adminDb.collection("expenses").doc("exp_1").set({
      title: "Shop Electricity Bill",
      category: "Utilities",
      amount: 1850,
      note: "Monthly bill",
      expenseDateMillis: Date.now() - 1000,
      createdBy: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(aliceDb.collection("expenses").get());

  // Reject future timestamp
  await assertFails(
    adminDb.collection("expenses").doc("exp_future").set({
      title: "Future",
      category: "Misc",
      amount: 100,
      note: "",
      expenseDateMillis: Date.now(),
      createdBy: ADMIN_UID,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: ts,
    })
  );
});
