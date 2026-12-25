const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_uid_001";
const ADMIN_EMAIL = "kavinkavin289@gmail.com";
const SELLER_UID = "seller_uid_002";
const BUYER_UID = "buyer_uid_003";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validListingPayload(overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    sellerId: SELLER_UID,
    sellerName: "BlazeTrader",
    title: "S2 Sakura + Max Draco AK",
    ffUid: "1948275631",
    level: 78,
    evoGunsCount: 5,
    bundlesCount: 140,
    diamondsCount: 1850,
    likesCount: 24500,
    kdRatio: 4.6,
    primeHighlights: ["Draco AK Max", "Criminal Red", "Cobra MP40"],
    bindMethod: "GOOGLE",
    priceAmount: 185.0,
    currency: "USD",
    description: "Clean single Google bind.",
    artTheme: "GRANDMASTER",
    status: "PENDING_APPROVAL",
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function validThreadPayload(userId, overrides = {}) {
  const past = new Date(Date.now() - 3000);
  return {
    userId,
    userName: "BlazeTrader",
    userRole: "SELLER",
    listingId: "listing_1",
    listingTitle: "S2 Sakura + Max Draco AK",
    lastMessage: "Please review my listing.",
    lastSenderId: userId,
    lastSenderRole: "USER",
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Only admin can approve listings; sellers cannot self-approve or bypass PENDING_APPROVAL", async () => {
  const sellerDb = testEnv.authenticatedContext(SELLER_UID).firestore();
  const buyerDb = testEnv.authenticatedContext(BUYER_UID).firestore();
  const spoofAdminDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  const adminDb = adminContext().firestore();

  // Seller cannot create listing directly as AVAILABLE
  await assertFails(
    sellerDb.collection("listings").doc("bypass_1").set(validListingPayload({ status: "AVAILABLE" }))
  );

  // Seller creates as PENDING_APPROVAL
  await assertSucceeds(
    sellerDb.collection("listings").doc("listing_1").set(validListingPayload())
  );

  // Buyer cannot read unapproved listing
  await assertFails(buyerDb.collection("listings").doc("listing_1").get());

  // Seller cannot self-approve
  await assertFails(
    sellerDb.collection("listings").doc("listing_1").update({
      status: "AVAILABLE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Unverified email spoof CANNOT approve
  await assertFails(
    spoofAdminDb.collection("listings").doc("listing_1").update({
      status: "AVAILABLE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin can query pending listings and approve
  await assertSucceeds(
    adminDb.collection("listings").where("status", "==", "PENDING_APPROVAL").get()
  );
  await assertSucceeds(
    adminDb.collection("listings").doc("listing_1").update({
      status: "AVAILABLE",
      adminNote: "Verified ID stats.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Now buyer can see approved listing via marketplace query
  await assertSucceeds(
    buyerDb.collection("listings").where("status", "==", "AVAILABLE").get()
  );

  // Admin can reject another pending listing with note; seller can resubmit
  await assertSucceeds(
    sellerDb.collection("listings").doc("listing_2").set(validListingPayload())
  );
  await assertSucceeds(
    adminDb.collection("listings").doc("listing_2").update({
      status: "REJECTED",
      adminNote: "Screenshot UID mismatch.",
      updatedAt: new Date(Date.now() - 800),
    })
  );
  await assertSucceeds(
    sellerDb.collection("listings").doc("listing_2").update({
      status: "PENDING_APPROVAL",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Admin chat threads and messages enforce participant/admin isolation and role integrity", async () => {
  const sellerDb = testEnv.authenticatedContext(SELLER_UID).firestore();
  const buyerDb = testEnv.authenticatedContext(BUYER_UID).firestore();
  const adminDb = adminContext().firestore();
  const past = new Date(Date.now() - 1000);

  // Seller creates thread with admin
  await assertSucceeds(
    sellerDb.collection("chatThreads").doc(`${SELLER_UID}_listing_1`).set(validThreadPayload(SELLER_UID))
  );

  // Buyer cannot spoof admin role in thread or read seller's thread
  await assertFails(
    buyerDb.collection("chatThreads").doc(`${SELLER_UID}_listing_1`).get()
  );
  await assertFails(
    buyerDb.collection("chatThreads").doc(`${BUYER_UID}_support`).set(
      validThreadPayload(BUYER_UID, { lastSenderRole: "ADMIN" })
    )
  );

  // Seller sends user message; cannot spoof ADMIN senderRole
  await assertSucceeds(
    sellerDb
      .collection("chatThreads")
      .doc(`${SELLER_UID}_listing_1`)
      .collection("messages")
      .doc("msg_1")
      .set({
        threadUserId: SELLER_UID,
        senderId: SELLER_UID,
        senderName: "BlazeTrader",
        senderRole: "USER",
        text: "When will my listing be approved?",
        createdAt: past,
      })
  );
  await assertFails(
    sellerDb
      .collection("chatThreads")
      .doc(`${SELLER_UID}_listing_1`)
      .collection("messages")
      .doc("msg_spoof")
      .set({
        threadUserId: SELLER_UID,
        senderId: SELLER_UID,
        senderName: "FakeAdmin",
        senderRole: "ADMIN",
        text: "Approved!",
        createdAt: past,
      })
  );

  // Seller queries own messages; buyer denied
  await assertSucceeds(
    sellerDb
      .collection("chatThreads")
      .doc(`${SELLER_UID}_listing_1`)
      .collection("messages")
      .where("threadUserId", "==", SELLER_UID)
      .get()
  );
  await assertFails(
    buyerDb
      .collection("chatThreads")
      .doc(`${SELLER_UID}_listing_1`)
      .collection("messages")
      .where("threadUserId", "==", SELLER_UID)
      .get()
  );

  // Admin can list all threads, read messages, reply as ADMIN, and update thread preview
  await assertSucceeds(adminDb.collection("chatThreads").get());
  await assertSucceeds(
    adminDb
      .collection("chatThreads")
      .doc(`${SELLER_UID}_listing_1`)
      .collection("messages")
      .get()
  );
  await assertSucceeds(
    adminDb
      .collection("chatThreads")
      .doc(`${SELLER_UID}_listing_1`)
      .collection("messages")
      .doc("msg_2")
      .set({
        threadUserId: SELLER_UID,
        senderId: ADMIN_UID,
        senderName: "Lhex Admin",
        senderRole: "ADMIN",
        text: "Checking your UID now, will approve shortly!",
        createdAt: new Date(Date.now() - 500),
      })
  );
  await assertSucceeds(
    adminDb.collection("chatThreads").doc(`${SELLER_UID}_listing_1`).update({
      lastMessage: "Checking your UID now, will approve shortly!",
      lastSenderId: ADMIN_UID,
      lastSenderRole: "ADMIN",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Admin can initiate a chat thread directly with a buyer and buyer can reply", async () => {
  const adminDb = adminContext().firestore();
  const buyerDb = testEnv.authenticatedContext(BUYER_UID).firestore();

  await assertSucceeds(
    adminDb.collection("chatThreads").doc(`${BUYER_UID}_general`).set(
      validThreadPayload(BUYER_UID, {
        userName: "ApexBuyer",
        userRole: "BUYER",
        listingId: "",
        listingTitle: "Store Support",
        lastMessage: "Hi, how can I help with your order?",
        lastSenderId: ADMIN_UID,
        lastSenderRole: "ADMIN",
      })
    )
  );
  await assertSucceeds(
    buyerDb.collection("chatThreads").where("userId", "==", BUYER_UID).get()
  );
  await assertSucceeds(
    buyerDb
      .collection("chatThreads")
      .doc(`${BUYER_UID}_general`)
      .collection("messages")
      .doc("msg_reply")
      .set({
        threadUserId: BUYER_UID,
        senderId: BUYER_UID,
        senderName: "ApexBuyer",
        senderRole: "USER",
        text: "I want to confirm escrow details.",
        createdAt: new Date(Date.now() - 500),
      })
  );
});

test("Unauthenticated users and admins collection remain strictly locked down", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const buyerDb = testEnv.authenticatedContext(BUYER_UID).firestore();

  await assertFails(unauth.collection("listings").where("status", "==", "AVAILABLE").get());
  await assertFails(unauth.collection("chatThreads").get());
  await assertFails(buyerDb.collection("admins").doc(BUYER_UID).set({ userId: BUYER_UID }));
});

test("User can check existence and create first-time support chatThread, but cannot probe others", async () => {
  const buyerDb = testEnv.authenticatedContext(BUYER_UID).firestore();
  const ownThreadRef = buyerDb.collection("chatThreads").doc(`${BUYER_UID}_general`);
  const otherThreadRef = buyerDb.collection("chatThreads").doc(`${SELLER_UID}_general`);

  // Checking existence of own missing thread must succeed
  const missingSnap = await assertSucceeds(ownThreadRef.get());
  if (missingSnap.exists) {
    throw new Error("Expected thread not to exist yet");
  }

  // Probing another user's missing thread must fail
  await assertFails(otherThreadRef.get());

  // Creating own support thread with empty initial lastMessage must succeed
  await assertSucceeds(
    ownThreadRef.set(
      validThreadPayload(BUYER_UID, {
        userName: "Lukesh",
        userRole: "SUPPORT",
        listingId: "",
        listingTitle: "Store Support",
        lastMessage: "",
        lastSenderId: BUYER_UID,
        lastSenderRole: "USER",
      })
    )
  );

  // Reading own newly created thread must succeed
  await assertSucceeds(ownThreadRef.get());
});
