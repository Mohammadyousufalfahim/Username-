const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_root";
const ADMIN_EMAIL = "mohammadyousufalfahim@gmail.com";
const MOD_UID = "mod_user_1";
const ALICE_UID = "alice_donor";
const BOB_UID = "bob_donor";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

let testEnv;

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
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

function validUserPayload(uid, status = "PENDING") {
  const now = pastDate();
  return {
    userId: uid,
    fullName: "Rahim Uddin",
    bloodGroup: "O+",
    division: "Chattogram",
    district: "Cox's Bazar",
    upazila: "Eidgah",
    status,
    donationCount: 3,
    lastDonationEpochMs: Date.now() - 86400000 * 10,
    profilePhotoBase64: "",
    coverPhotoBase64: "",
    bio: "Regular donor",
    deviceHash: "abcdef1234567890",
    dateOfBirth: "1999-05-14",
    gender: "MALE",
    createdAt: now,
    updatedAt: now,
  };
}

function validPrivatePayload(uid) {
  const now = pastDate();
  return {
    userId: uid,
    phone: "01812345678",
    email: `${uid}@example.com`,
    deviceHash: "abcdef1234567890",
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated users cannot read or write collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").where("status", "==", "APPROVED").get());
  await assertFails(db.collection("posts").where("status", "==", "ACTIVE").get());
  await assertFails(db.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));
});

test("Donor registration enforces PENDING status and blocks self-approval", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Cannot self-approve
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, "APPROVED")));

  // Can register as PENDING
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, "PENDING")));
  await assertSucceeds(aliceDb.collection("users_private").doc(ALICE_UID).set(validPrivatePayload(ALICE_UID)));

  // Invalid gender is rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      gender: "INVALID_VALUE",
      updatedAt: pastDate(1000),
    })
  );

  // Valid dateOfBirth and gender update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dateOfBirth: "2000-01-20",
      gender: "FEMALE",
      updatedAt: pastDate(900),
    })
  );

  // Cannot self-promote to APPROVED via update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      status: "APPROVED",
      updatedAt: pastDate(800),
    })
  );

  // Cannot self-update donationCount or lastDonationEpochMs
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      donationCount: 10,
      lastDonationEpochMs: Date.now(),
      updatedAt: pastDate(700),
    })
  );

  // Admin can approve and update donationCount/lastDonationEpochMs
  await assertSucceeds(
    adminCtx().firestore().collection("users").doc(ALICE_UID).update({
      status: "APPROVED",
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    adminCtx().firestore().collection("users").doc(ALICE_UID).update({
      donationCount: 4,
      lastDonationEpochMs: Date.now(),
      updatedAt: pastDate(400),
    })
  );
});

test("PII isolation: peers and moderators CANNOT read phone/email or verification docs", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set(validUserPayload(BOB_UID, "APPROVED"));
    await db.collection("users_private").doc(BOB_UID).set(validPrivatePayload(BOB_UID));
    await db.collection("verification_docs").doc(BOB_UID).set({
      userId: BOB_UID,
      fullName: "Bob Donor",
      phone: "01700000000",
      email: "bob@example.com",
      bloodGroup: "A+",
      division: "Chattogram",
      district: "Cox's Bazar",
      upazila: "Eidgah",
      selfieBase64: "",
      nidFrontBase64: "",
      nidBackBase64: "",
      telegramSent: false,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    });
    await db.collection("roles").doc(MOD_UID).set({
      userId: MOD_UID,
      role: "MODERATOR",
      displayName: "Mod One",
      email: "mod@example.com",
      assignedBy: ADMIN_UID,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    });
    await db.collection("admin_settings").doc("telegram").set({
      botToken: "123456:SECRET_TEST_TOKEN",
      chatId: "99999",
      enabled: true,
      updatedBy: ADMIN_UID,
      updatedAt: pastDate(),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const modDb = testEnv.authenticatedContext(MOD_UID).firestore();

  // Peer can read approved public donor profile
  await assertSucceeds(aliceDb.collection("users").doc(BOB_UID).get());
  await assertSucceeds(aliceDb.collection("users").where("status", "==", "APPROVED").get());

  // Peer & Moderator CANNOT read private PII or verification docs or Telegram config
  await assertFails(aliceDb.collection("users_private").doc(BOB_UID).get());
  await assertFails(modDb.collection("users_private").doc(BOB_UID).get());
  await assertFails(modDb.collection("users_private").get());
  await assertFails(modDb.collection("verification_docs").doc(BOB_UID).get());
  await assertFails(modDb.collection("admin_settings").doc("telegram").get());

  // Spoofed unverified admin email is rejected
  await assertFails(spoofedAdminCtx().firestore().collection("users_private").doc(BOB_UID).get());

  // Real verified Admin CAN read PII, verification docs, and Telegram config
  await assertSucceeds(adminCtx().firestore().collection("users_private").doc(BOB_UID).get());
  await assertSucceeds(adminCtx().firestore().collection("verification_docs").doc(BOB_UID).get());
  await assertSucceeds(adminCtx().firestore().collection("admin_settings").doc("telegram").get());
});

test("Posts, likes, comments, reports, and Moderator removal work safely", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("roles").doc(MOD_UID).set({
      userId: MOD_UID,
      role: "MODERATOR",
      displayName: "Mod One",
      email: "mod@example.com",
      assignedBy: ADMIN_UID,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const modDb = testEnv.authenticatedContext(MOD_UID).firestore();

  const now = pastDate();
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorBloodGroup: "O+",
      authorPhotoBase64: "",
      authorLastDonationEpochMs: 0,
      content: "Urgent O+ blood needed at Eidgah Hospital!",
      category: "REQUEST",
      bloodGroupNeeded: "O+",
      division: "Chattogram",
      district: "Cox's Bazar",
      upazila: "Eidgah",
      imageBase64: "",
      status: "ACTIVE",
      likeCount: 0,
      commentCount: 0,
      reportCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Aligned query succeeds; unfiltered list fails for regular user
  await assertSucceeds(bobDb.collection("posts").where("status", "==", "ACTIVE").get());
  await assertFails(bobDb.collection("posts").get());

  // Bob likes & comments & reports
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("likes").doc(BOB_UID).set({
      userId: BOB_UID,
      createdAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").update({
      likeCount: 1,
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("comments").doc("c_1").set({
      postId: "post_1",
      authorId: BOB_UID,
      authorName: "Bob",
      authorBloodGroup: "A+",
      authorPhotoBase64: "",
      text: "On my way!",
      createdAt: pastDate(500),
    })
  );
  await assertSucceeds(
    bobDb.collection("reports").doc("rep_1").set({
      postId: "post_1",
      postContentSnippet: "Urgent O+ blood needed",
      postAuthorName: "Alice",
      reporterId: BOB_UID,
      reporterName: "Bob",
      reason: "Test report",
      status: "OPEN",
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Moderator can list reports, remove reported post, and resolve report
  await assertSucceeds(modDb.collection("reports").get());
  await assertSucceeds(
    modDb.collection("posts").doc("post_1").update({
      status: "REMOVED",
      updatedAt: pastDate(200),
    })
  );
  await assertSucceeds(
    modDb.collection("reports").doc("rep_1").update({
      status: "RESOLVED",
      updatedAt: pastDate(200),
    })
  );
});

test("Admin config (Blue Tick), notifications, and device blocklist enforce admin-only writes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const aDb = adminCtx().firestore();

  await assertFails(
    aliceDb.collection("app_config").doc("global").set({
      blueTickDurationDays: 1,
      blueTickValue: 1,
      blueTickUnit: "days",
      updatedBy: ALICE_UID,
      updatedAt: pastDate(),
    })
  );
  await assertSucceeds(
    aDb.collection("app_config").doc("global").set({
      blueTickDurationDays: 120,
      blueTickValue: 4,
      blueTickUnit: "months",
      updatedBy: ADMIN_UID,
      updatedAt: pastDate(),
    })
  );
  await assertSucceeds(aliceDb.collection("app_config").doc("global").get());

  await assertSucceeds(
    aDb.collection("notifications").doc("notif_1").set({
      titleBn: "জরুরি বিজ্ঞপ্তি",
      titleEn: "Urgent Notice",
      bodyBn: "রক্তদান শিবির",
      bodyEn: "Blood donation camp",
      category: "NOTICE",
      visible: true,
      createdBy: ADMIN_UID,
      createdAt: pastDate(),
    })
  );
  await assertSucceeds(aliceDb.collection("notifications").where("visible", "==", true).get());
  await assertFails(aliceDb.collection("notifications").get());

  await assertFails(
    aliceDb.collection("blocked_devices").doc("devhash1234").set({
      deviceHash: "devhash1234",
      reason: "test",
      blockedBy: ALICE_UID,
      createdAt: pastDate(),
    })
  );
  await assertSucceeds(
    aDb.collection("blocked_devices").doc("devhash1234").set({
      deviceHash: "devhash1234",
      reason: "Spam",
      userName: "Spammer",
      blockedBy: ADMIN_UID,
      createdAt: pastDate(),
    })
  );
});
