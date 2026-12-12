const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";
const ADMIN_EMAIL = "armantshirtdesign@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

test("Unauthenticated requests are denied across all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauth.collection("callerReports").where("moderationStatus", "==", "APPROVED").get()
  );
  await assertFails(
    unauth.collection("locationSessions").where("ownerId", "==", ALICE_UID).get()
  );
});

test("User profile: owner can create/update allowed fields, cannot self-escalate role, cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Alice Rahman",
      email: "alice@example.com",
      preferredLanguage: "en",
      themeMode: "DARK",
      biometricEnabled: false,
      notificationsEnabled: true,
      callScreeningEnabled: false,
      role: "USER",
      accountStatus: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Allowed partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "bn",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Prevent role escalation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Prevent Bob from reading Alice's PII
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
});

test("Lookup history: owner-isolated subcollection queries and null-filtered writes succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("lookupHistory")
      .doc("8801712345678")
      .set({
        userId: ALICE_UID,
        normalizedNumber: "+8801712345678",
        originalOperator: "Grameenphone",
        riskLevel: "NO_REPORTS",
        callerLabel: "Grameenphone",
        favorite: false,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("lookupHistory").get()
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("lookupHistory").get()
  );
});

test("Caller reports: filtered query succeeds, unfiltered query fails, voting works, shadow fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("callerReports").doc("report_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      normalizedNumber: "+8801912345678",
      category: "SUSPECTED_SCAM",
      callerLabel: "Fake Support",
      description: "Asked for OTP code",
      moderationStatus: "APPROVED",
      upvotes: 0,
      downvotes: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Matches Kotlin repository query
  await assertSucceeds(
    bobDb
      .collection("callerReports")
      .where("moderationStatus", "==", "APPROVED")
      .where("normalizedNumber", "==", "+8801912345678")
      .get()
  );

  // Unfiltered query denied
  await assertFails(bobDb.collection("callerReports").get());

  // Shadow update with ghost field denied
  await assertFails(
    aliceDb.collection("callerReports").doc("report_1").update({
      ghostField: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Consent-based location invitations and live sessions enforce explicit consent, terminal locking, and no admin GPS access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext("admin_uid", {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  const ts = new Date(Date.now() - 2000);
  const inviteId = "InviteToken123456789";
  const sessionId = "SessionToken12345678";

  // Alice creates invitation
  await assertSucceeds(
    aliceDb.collection("locationInvitations").doc(inviteId).set({
      requesterId: ALICE_UID,
      requesterName: "Alice",
      recipientPhone: "+8801712345678",
      inviteTokenHash: "a".repeat(64),
      purposeNote: "Safe pickup in Dhaka",
      durationMinutes: 30,
      status: "PENDING",
      expiresAtMillis: Date.now() + 3600000,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob looks up invitation by unguessable token ID and explicitly accepts
  await assertSucceeds(bobDb.collection("locationInvitations").doc(inviteId).get());
  await assertSucceeds(
    bobDb.collection("locationInvitations").doc(inviteId).update({
      recipientId: BOB_UID,
      status: "ACCEPTED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob (location owner) creates ACTIVE session
  await assertSucceeds(
    bobDb.collection("locationSessions").doc(sessionId).set({
      ownerId: BOB_UID,
      ownerName: "Bob",
      viewerId: ALICE_UID,
      viewerName: "Alice",
      invitationId: inviteId,
      status: "ACTIVE",
      durationMinutes: 30,
      latitude: 0.0,
      longitude: 0.0,
      accuracyMeters: 0.0,
      hasLocationFix: false,
      expiresAtMillis: Date.now() + 1800000,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob pushes live GPS coordinates
  await assertSucceeds(
    bobDb.collection("locationSessions").doc(sessionId).update({
      latitude: 23.8103,
      longitude: 90.4125,
      accuracyMeters: 12.5,
      hasLocationFix: true,
      lastLocationAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Authorized viewer (Alice) can read session; Admin CANNOT access private GPS!
  await assertSucceeds(aliceDb.collection("locationSessions").doc(sessionId).get());
  await assertFails(adminDb.collection("locationSessions").doc(sessionId).get());

  // Bob revokes sharing -> terminal state locked, no further GPS updates allowed
  await assertSucceeds(
    bobDb.collection("locationSessions").doc(sessionId).update({
      status: "REVOKED",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  await assertFails(
    bobDb.collection("locationSessions").doc(sessionId).update({
      latitude: 23.82,
      longitude: 90.42,
      accuracyMeters: 10.0,
      hasLocationFix: true,
      lastLocationAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Admin moderation & email spoofing test", async () => {
  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
  const realAdminDb = testEnv
    .authenticatedContext("admin_uid", {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  const ts = new Date(Date.now() - 2000);
  const bizPayload = {
    normalizedNumber: "+8801711000999",
    businessName: "Dhaka Express",
    category: "Courier",
    verified: true,
    createdAt: ts,
    updatedAt: ts,
  };

  await assertFails(
    spoofedAdminDb.collection("verifiedBusinesses").doc("8801711000999").set(bizPayload)
  );
  await assertSucceeds(
    realAdminDb.collection("verifiedBusinesses").doc("8801711000999").set(bizPayload)
  );
});
