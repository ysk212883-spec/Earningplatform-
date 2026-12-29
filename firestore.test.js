const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_EMAIL = "ysk212883@gmail.com";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";
const ADMIN_UID = "admin_uid_001";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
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

function adminCtx() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function spoofedAdminCtx() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
}

function validOrderPayload(uid, utrNumber, ts) {
  return {
    userId: uid,
    customerName: "Alice Kumar",
    customerEmail: "alice@example.com",
    customerPhone: "9876543210",
    customerUpiId: "alice@okaxis",
    packageId: "pkg_1000",
    packageTitle: "Striker Pack",
    priceInr: 1000,
    credits: 1080,
    utrNumber,
    sellerUpiId: "earningplatform@upi",
    receiptUploaded: true,
    status: "pending",
    deliveryStatus: "awaiting_verification",
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("packages").get());
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("orders").where("userId", "==", ALICE_UID).get());
  await assertFails(db.collection("audit_logs").get());
});

test("Customer profile creation blocks self-crediting and role escalation", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const ts = pastDate();

  // Valid customer profile
  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Kumar",
      email: "alice@example.com",
      phoneNumber: "9876543210",
      gamerTag: "ALICE99",
      defaultUpiId: "alice@okaxis",
      role: "customer",
      creditsBalance: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid profile update (phone, gamerTag, defaultUpiId, displayName)
  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).update({
      phoneNumber: "9123456780",
      gamerTag: "ALICEPRO",
      updatedAt: pastDate(1000),
    })
  );

  // Self-crediting rejected
  await assertFails(
    db.collection("users").doc(ALICE_UID).update({
      creditsBalance: 50000,
      updatedAt: pastDate(500),
    })
  );

  // Role escalation rejected
  await assertFails(
    db.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: pastDate(500),
    })
  );

  // Self-creating admin role on fresh user rejected
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      email: "bob@example.com",
      role: "admin",
      creditsBalance: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // PII isolation: Bob cannot read Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
});

test("Atomic order + UTR lock + receipt creation succeeds once and blocks duplicate UTR", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const ts = pastDate();
  const utr = "432198765432";

  // Standalone order without UTR lock MUST fail
  await assertFails(
    aliceDb.collection("orders").doc("order_nolock").set(validOrderPayload(ALICE_UID, "111122223333", ts))
  );

  // Atomic batch with order + UTR lock + receipt + audit log MUST succeed
  const batch = aliceDb.batch();
  batch.set(aliceDb.collection("orders").doc("order_001"), validOrderPayload(ALICE_UID, utr, ts));
  batch.set(aliceDb.collection("utr_locks").doc(utr), { orderId: "order_001", userId: ALICE_UID, createdAt: ts });
  batch.set(aliceDb.collection("receipts").doc("order_001"), {
    orderId: "order_001",
    userId: ALICE_UID,
    imageBase64: "ABCDEFGHIJKLMNOPQRSTUVWXYZ1234567890",
    mimeType: "image/jpeg",
    sizeBytes: 12000,
    createdAt: ts,
  });
  batch.set(aliceDb.collection("audit_logs").doc("log_001"), {
    action: "order_created",
    actorUid: ALICE_UID,
    actorRole: "customer",
    targetId: "order_001",
    summary: "Order submitted for Striker Pack",
    createdAt: ts,
  });
  await assertSucceeds(batch.commit());

  // Duplicate UTR by Bob MUST fail
  const dupBatch = bobDb.batch();
  dupBatch.set(bobDb.collection("orders").doc("order_002"), validOrderPayload(BOB_UID, utr, ts));
  dupBatch.set(bobDb.collection("utr_locks").doc(utr), { orderId: "order_002", userId: BOB_UID, createdAt: ts });
  await assertFails(dupBatch.commit());

  // Cross-user read of order and receipt MUST fail
  await assertFails(bobDb.collection("orders").doc("order_001").get());
  await assertFails(bobDb.collection("receipts").doc("order_001").get());

  // Filtered query succeeds for Alice; unfiltered query fails for Alice
  await assertSucceeds(aliceDb.collection("orders").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("orders").get());

  // Customer cannot self-approve order
  await assertFails(
    aliceDb.collection("orders").doc("order_001").update({
      status: "approved",
      deliveryStatus: "delivered",
      updatedAt: pastDate(1000),
    })
  );
});

test("Email spoofing fails; verified Admin can approve orders, credit users, manage packages & logs", async () => {
  const ts = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Kumar",
      email: "alice@example.com",
      phoneNumber: "9876543210",
      role: "customer",
      creditsBalance: 0,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("orders").doc("order_100").set(validOrderPayload(ALICE_UID, "998877665544", ts));
    await db.collection("utr_locks").doc("998877665544").set({ orderId: "order_100", userId: ALICE_UID, createdAt: ts });
    await db.collection("receipts").doc("order_100").set({
      orderId: "order_100",
      userId: ALICE_UID,
      imageBase64: "ABCDEFGHIJKLMNOPQRSTUVWXYZ1234567890",
      mimeType: "image/jpeg",
      sizeBytes: 9500,
      createdAt: ts,
    });
  });

  // Spoofed unverified admin email MUST fail
  const spoofDb = spoofedAdminCtx().firestore();
  await assertFails(spoofDb.collection("orders").get());
  await assertFails(spoofDb.collection("users").get());
  await assertFails(spoofDb.collection("audit_logs").get());

  // Verified Admin can list orders, read receipt, approve & credit atomically
  const adminDb = adminCtx().firestore();
  await assertSucceeds(adminDb.collection("orders").get());
  await assertSucceeds(adminDb.collection("receipts").doc("order_100").get());
  await assertSucceeds(adminDb.collection("users").get());

  const now = pastDate(500);
  const approveBatch = adminDb.batch();
  approveBatch.update(adminDb.collection("orders").doc("order_100"), {
    status: "approved",
    deliveryStatus: "delivered",
    adminNote: "Verified against bank UPI statement",
    verifiedBy: ADMIN_UID,
    verifiedAt: now,
    updatedAt: now,
  });
  approveBatch.update(adminDb.collection("users").doc(ALICE_UID), {
    creditsBalance: 1080,
    updatedAt: now,
  });
  approveBatch.set(adminDb.collection("transactions").doc("tx_100"), {
    userId: ALICE_UID,
    orderId: "order_100",
    utrNumber: "998877665544",
    type: "CREDIT_PURCHASE",
    amountInr: 1000,
    creditsDelta: 1080,
    verifiedBy: ADMIN_UID,
    note: "Verified Striker Pack purchase",
    createdAt: now,
  });
  approveBatch.set(adminDb.collection("audit_logs").doc("log_approve_100"), {
    action: "order_approved",
    actorUid: ADMIN_UID,
    actorRole: "admin",
    targetId: "order_100",
    summary: "Approved order_100 and credited 1080 credits",
    createdAt: now,
  });
  await assertSucceeds(approveBatch.commit());

  // Admin can manage packages and seller config
  await assertSucceeds(
    adminDb.collection("packages").doc("pkg_100").set({
      title: "Starter Pack",
      description: "Entry gaming credits pack for casual play.",
      priceInr: 100,
      credits: 100,
      bonusCredits: 0,
      tier: "STANDARD",
      sortOrder: 1,
      active: true,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("config").doc("seller").set({
      upiId: "earningplatform@upi",
      merchantName: "Earning Platform Official",
      supportEmail: "support@earningplatform.in",
      supportHours: "10:00 AM - 8:00 PM IST",
      updatedBy: ADMIN_UID,
      updatedAt: now,
    })
  );

  // Admin cannot delete immutable orders or audit logs
  await assertFails(adminDb.collection("orders").doc("order_100").delete());
  await assertFails(adminDb.collection("audit_logs").doc("log_approve_100").delete());

  // Reject future timestamp tampering
  await assertFails(
    adminDb.collection("config").doc("seller").update({
      updatedAt: new Date(Date.now() + 120000),
    })
  );
});

test("Support ticket isolation and admin reply workflow", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const adminDb = adminCtx().firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb.collection("support_tickets").doc("tkt_1").set({
      userId: ALICE_UID,
      customerName: "Alice Kumar",
      customerPhone: "9876543210",
      subject: "UTR check request",
      message: "Please verify my order submitted 20 minutes ago.",
      orderId: "order_100",
      status: "open",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob cannot read Alice's support ticket
  await assertFails(bobDb.collection("support_tickets").doc("tkt_1").get());
  await assertFails(aliceDb.collection("support_tickets").get());
  await assertSucceeds(aliceDb.collection("support_tickets").where("userId", "==", ALICE_UID).get());

  // Admin can reply and resolve ticket
  await assertSucceeds(
    adminDb.collection("support_tickets").doc("tkt_1").update({
      status: "resolved",
      adminReply: "Your payment is verified and credits are delivered.",
      handledBy: ADMIN_UID,
      updatedAt: pastDate(500),
    })
  );
});
