const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const ADMIN_UID = "admin_789";
const ADMIN_EMAIL = "sujitkumarrout46@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 1000) {
  return new Date(Date.now() - offsetMs);
}

function validUserPayload(uid, overrides = {}) {
  const now = pastDate(2000);
  return {
    userId: uid,
    username: "creator_alice",
    instagramHandle: "alice.creates",
    niche: "Lifestyle",
    coinsBalance: 50,
    totalCoinsEarned: 50,
    totalCoinsSpent: 0,
    dailyStreak: 0,
    lastDailyClaimDay: "",
    referralCode: "IGALICE12",
    referredBy: "",
    completedTaskIds: [],
    followersCount: 1200,
    accountStatus: "ACTIVE",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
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

test("Unauthenticated user: denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));
  await assertFails(unauthDb.collection("promotions").where("status", "==", "ACTIVE").get());
  await assertFails(unauthDb.collection("featured_listings").where("status", "==", "FEATURED").get());
  await assertFails(unauthDb.collection("support_tickets").where("userId", "==", ALICE_UID).get());
});

test("User profile & subcollections: owner create, partial update, cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Valid create
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));

  // Reject ghost field / @DocumentId 'id' injection
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      ...validUserPayload(BOB_UID),
      id: BOB_UID,
    })
  );

  // Reject creating profile with elevated initial coins (> 200) or SUSPENDED
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set(validUserPayload(BOB_UID, { coinsBalance: 9999 }))
  );

  // Reject cross-user read and list
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());

  // Valid partial update (daily reward claim)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coinsBalance: 75,
      totalCoinsEarned: 75,
      dailyStreak: 1,
      lastDailyClaimDay: "2026-11-29",
      updatedAt: pastDate(500),
    })
  );

  // Reject immutable field mutation (referralCode, accountStatus, createdAt)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      accountStatus: "SUSPENDED",
      updatedAt: pastDate(400),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );

  // Subcollections: transactions, analytics_snapshots, notifications
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      type: "DAILY_REWARD",
      amount: 25,
      title: "Day 1 Check-in",
      description: "Daily login streak bonus",
      createdAt: pastDate(500),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("analytics_snapshots").doc("snap_1").set({
      userId: ALICE_UID,
      dateLabel: "Nov 29",
      followers: 1250,
      avgLikes: 140,
      avgViews: 980,
      engagementRate: 4.8,
      createdAt: pastDate(500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("analytics_snapshots").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").set({
      userId: ALICE_UID,
      title: "Welcome Bonus",
      message: "You received 50 InstaGrow coins!",
      category: "REWARD",
      read: false,
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").update({
      read: true,
      updatedAt: pastDate(300),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("notifications").get()
  );
});

test("Promotions & Featured Listings: query alignment, community reach increment, and ownership guards", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(2000);

  await assertSucceeds(
    aliceDb.collection("promotions").doc("promo_1").set({
      userId: ALICE_UID,
      instagramHandle: "alice.creates",
      displayName: "Alice Studio",
      niche: "Lifestyle",
      packageName: "Reel Spotlight Boost",
      goal: "Reach creative lifestyle followers",
      coinsSpent: 100,
      targetReach: 500,
      currentReach: 0,
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered queries succeed; unfiltered list query fails for non-admin
  await assertSucceeds(aliceDb.collection("promotions").where("userId", "==", ALICE_UID).get());
  await assertSucceeds(bobDb.collection("promotions").where("status", "==", "ACTIVE").get());
  await assertFails(bobDb.collection("promotions").get());

  // Bob can support an active promotion by incrementing currentReach by +1
  await assertSucceeds(
    bobDb.collection("promotions").doc("promo_1").update({
      currentReach: 1,
      updatedAt: pastDate(500),
    })
  );

  // Bob cannot pause Alice's promotion or jump currentReach by +50
  await assertFails(
    bobDb.collection("promotions").doc("promo_1").update({
      status: "PAUSED",
      updatedAt: pastDate(400),
    })
  );
  await assertFails(
    bobDb.collection("promotions").doc("promo_1").update({
      currentReach: 51,
      updatedAt: pastDate(400),
    })
  );

  // Featured listings
  await assertSucceeds(
    aliceDb.collection("featured_listings").doc("feat_1").set({
      userId: ALICE_UID,
      instagramHandle: "alice.creates",
      displayName: "Alice Studio",
      niche: "Lifestyle",
      bio: "Daily minimalist workspace & reels",
      followersLabel: "1.2K",
      tier: "SPOTLIGHT_24H",
      coinsSpent: 200,
      profileClicks: 0,
      status: "FEATURED",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("featured_listings").where("status", "==", "FEATURED").get());
  await assertFails(bobDb.collection("featured_listings").get());
  await assertSucceeds(
    bobDb.collection("featured_listings").doc("feat_1").update({
      profileClicks: 1,
      updatedAt: pastDate(500),
    })
  );
});

test("Support tickets & Admin Dashboard: email spoofing blocked, verified admin allowed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_1", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  const realAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  const now = pastDate(2000);

  await assertSucceeds(
    aliceDb.collection("support_tickets").doc("ticket_1").set({
      userId: ALICE_UID,
      username: "creator_alice",
      subject: "Question about featured slots",
      category: "Promotions",
      message: "How long does the 24h featured spotlight stay pinned?",
      status: "OPEN",
      adminReply: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice can query her own tickets; Bob cannot read Alice's ticket or list all tickets
  await assertSucceeds(aliceDb.collection("support_tickets").where("userId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("support_tickets").doc("ticket_1").get());
  await assertFails(bobDb.collection("support_tickets").get());

  // Spoofed unverified admin email MUST fail
  await assertFails(spoofedAdminDb.collection("support_tickets").get());
  await assertFails(
    spoofedAdminDb.collection("reward_tasks").doc("task_1").set({
      title: "Fake Task",
      description: "Spoofed",
      coinReward: 100,
      category: "Community",
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Verified admin succeeds across admin operations
  await assertSucceeds(realAdminDb.collection("support_tickets").get());
  await assertSucceeds(
    realAdminDb.collection("support_tickets").doc("ticket_1").update({
      status: "RESOLVED",
      adminReply: "Featured spotlights remain pinned for a full 24 hours from activation.",
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    realAdminDb.collection("reward_tasks").doc("task_1").set({
      title: "Explore 3 Niche Creators",
      description: "Discover creators in your category on the Discover tab",
      coinReward: 40,
      category: "Community",
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("reward_tasks").where("status", "==", "ACTIVE").get());
});
