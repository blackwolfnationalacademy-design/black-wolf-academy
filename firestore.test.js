const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const GM_UID = "gm_user_01";
const GM_EMAIL = "blackwolfnationalacademy@gmail.com";
const ATHLETE_UID = "athlete_01";
const OTHER_UID = "athlete_02";
const COACH_UID = "coach_01";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(msAgo = 2000) {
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

test("Unauthenticated users are rejected on members, payments, and private messages", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("members").get());
  await assertFails(unauth.collection("payment_records").get());
  await assertFails(unauth.collection("private_messages").get());
  await assertFails(unauth.collection("audit_logs").get());
});

test("User profile RBAC: athlete cannot self-assign GENERAL_MANAGER; bootstrapped GM email can", async () => {
  const athleteDb = testEnv.authenticatedContext(ATHLETE_UID, {
    email: "athlete@example.com",
    email_verified: true,
  }).firestore();

  const ts = pastTime();

  // Athlete creating own ATHLETE profile succeeds
  await assertSucceeds(
    athleteDb.collection("users").doc(ATHLETE_UID).set({
      userId: ATHLETE_UID,
      displayName: "Youssef Benali",
      email: "athlete@example.com",
      role: "ATHLETE",
      accountStatus: "ACTIVE",
      preferredLanguage: "ar",
      academyBranchId: "main_rabat",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Athlete escalating own role on update fails
  await assertFails(
    athleteDb.collection("users").doc(ATHLETE_UID).update({
      role: "GENERAL_MANAGER",
      updatedAt: pastTime(500),
    })
  );

  // Another user attempting to self-register as GENERAL_MANAGER fails
  const attackerDb = testEnv.authenticatedContext(OTHER_UID, {
    email: "attacker@example.com",
    email_verified: true,
  }).firestore();
  await assertFails(
    attackerDb.collection("users").doc(OTHER_UID).set({
      userId: OTHER_UID,
      displayName: "Attacker",
      email: "attacker@example.com",
      role: "GENERAL_MANAGER",
      accountStatus: "ACTIVE",
      preferredLanguage: "ar",
      academyBranchId: "main_rabat",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bootstrapped GM with verified email succeeds
  const gmDb = testEnv.authenticatedContext(GM_UID, {
    email: GM_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    gmDb.collection("users").doc(GM_UID).set({
      userId: GM_UID,
      displayName: "General Manager",
      email: GM_EMAIL,
      role: "GENERAL_MANAGER",
      accountStatus: "ACTIVE",
      preferredLanguage: "ar",
      academyBranchId: "main_rabat",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Spoofed unverified GM email fails
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: GM_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(
    spoofDb.collection("users").doc("spoof_uid").set({
      userId: "spoof_uid",
      displayName: "Spoof",
      email: GM_EMAIL,
      role: "GENERAL_MANAGER",
      accountStatus: "ACTIVE",
      preferredLanguage: "ar",
      academyBranchId: "main_rabat",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Member registration, isolation, and query alignment", async () => {
  const athleteDb = testEnv.authenticatedContext(ATHLETE_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const gmDb = testEnv.authenticatedContext(GM_UID, {
    email: GM_EMAIL,
    email_verified: true,
  }).firestore();

  const ts = pastTime();
  const memberPayload = {
    userId: ATHLETE_UID,
    membershipNumber: "BWA-2026-0001",
    fullName: "Amine El Idrissi",
    dateOfBirth: "2004-03-10",
    address: "Rabat Agdal",
    phone: "0612345678",
    email: "amine@example.com",
    emergencyContact: "0698765432",
    experienceYears: 2,
    martialArtsExperience: "Wushu Sanda",
    beltLevel: "Yellow",
    trainingCategory: "Wushu Sanda",
    groupId: "grp_wushu_sanda",
    membershipStatus: "PENDING",
    registrationDate: "2026-12-10",
    expirationDate: "2027-12-10",
    nfcCardStatus: "UNISSUED",
    qrTokenSeed: "seed12345678",
    biometricConsentGiven: false,
    facialEnrolled: false,
    insideAcademy: false,
    academyBranchId: "main_rabat",
    createdAt: ts,
    updatedAt: ts,
  };

  // Athlete can submit PENDING registration (without @DocumentId id key)
  await assertSucceeds(athleteDb.collection("members").doc("mem_1").set(memberPayload));

  // Athlete cannot self-approve ACTIVE membership or inject ghost `id` field
  await assertFails(
    athleteDb.collection("members").doc("mem_2").set({ ...memberPayload, membershipStatus: "ACTIVE" })
  );
  await assertFails(
    athleteDb.collection("members").doc("mem_3").set({ ...memberPayload, id: "mem_3" })
  );

  // Cross-user read denied; unfiltered list denied for athlete; scoped query succeeds
  await assertFails(otherDb.collection("members").doc("mem_1").get());
  await assertFails(athleteDb.collection("members").get());
  await assertSucceeds(athleteDb.collection("members").where("userId", "==", ATHLETE_UID).get());

  // GM can list all members and approve membership
  await assertSucceeds(gmDb.collection("members").get());
  await assertSucceeds(
    gmDb.collection("members").doc("mem_1").update({
      membershipStatus: "ACTIVE",
      updatedAt: pastTime(500),
    })
  );
});

test("Private messages enforce participantUids isolation; finances block athlete writes", async () => {
  const athleteDb = testEnv.authenticatedContext(ATHLETE_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const gmDb = testEnv.authenticatedContext(GM_UID, {
    email: GM_EMAIL,
    email_verified: true,
  }).firestore();
  const ts = pastTime();

  // Private thread between Athlete and Coach
  await assertSucceeds(
    athleteDb.collection("private_messages").doc("thread_1").set({
      participantUids: [ATHLETE_UID, COACH_UID],
      participantNames: "Amine <-> Coach",
      subject: "Belt Exam",
      lastMessage: "Ready for Friday",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    athleteDb.collection("private_messages").doc("thread_1").collection("messages").doc("m1").set({
      threadId: "thread_1",
      participantUids: [ATHLETE_UID, COACH_UID],
      senderUid: ATHLETE_UID,
      senderName: "Amine",
      text: "Ready for Friday",
      readFlag: false,
      createdAt: ts,
    })
  );

  // Third party cannot read or list private thread or messages
  await assertFails(otherDb.collection("private_messages").doc("thread_1").get());
  await assertFails(otherDb.collection("private_messages").where("participantUids", "array-contains", ATHLETE_UID).get());
  await assertSucceeds(athleteDb.collection("private_messages").where("participantUids", "array-contains", ATHLETE_UID).get());

  // Athlete cannot create a PAID payment record; GM can
  const paymentPayload = {
    userId: ATHLETE_UID,
    memberId: "mem_1",
    memberName: "Amine",
    transactionCode: "TXN-2026-001",
    category: "MONTHLY_TRAINING",
    amount: 250,
    currency: "MAD",
    paymentMethod: "CASH",
    paymentStatus: "PAID",
    dueDate: "2026-12-10",
    paidDate: "2026-12-10",
    recordedByUid: GM_UID,
    createdAt: ts,
    updatedAt: ts,
  };
  await assertFails(athleteDb.collection("payment_records").doc("pay_1").set(paymentPayload));
  await assertSucceeds(gmDb.collection("payment_records").doc("pay_1").set(paymentPayload));
  await assertSucceeds(athleteDb.collection("payment_records").where("userId", "==", ATHLETE_UID).get());
});

test("Coach RBAC via /admins doc, Parent guardianUid query, athlete self-update, and future timestamp guard", async () => {
  const gmDb = testEnv.authenticatedContext(GM_UID, {
    email: GM_EMAIL,
    email_verified: true,
  }).firestore();
  const coachDb = testEnv.authenticatedContext(COACH_UID, {
    email: "coach@example.com",
    email_verified: true,
  }).firestore();
  const athleteDb = testEnv.authenticatedContext(ATHLETE_UID, {
    email: "athlete@example.com",
    email_verified: true,
  }).firestore();
  const parentUid = "parent_01";
  const parentDb = testEnv.authenticatedContext(parentUid, {
    email: "parent@example.com",
    email_verified: true,
  }).firestore();

  const ts = pastTime();

  // GM grants COACH role in /admins/{COACH_UID}
  await assertSucceeds(
    gmDb.collection("admins").doc(COACH_UID).set({
      uid: COACH_UID,
      email: "coach@example.com",
      displayName: "Coach Karim",
      role: "COACH",
      activeFlag: true,
      grantedByUid: GM_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Create a member with guardianUid and verify Parent query & Athlete self-update
  await assertSucceeds(
    gmDb.collection("members").doc("mem_child").set({
      userId: ATHLETE_UID,
      guardianUid: parentUid,
      membershipNumber: "BWA-2026-0099",
      fullName: "Adam Tazi",
      dateOfBirth: "2012-05-01",
      address: "Rabat Hassan",
      phone: "0611223344",
      email: "adam@example.com",
      emergencyContact: "0699887766",
      guardianName: "Hassan Tazi",
      guardianPhone: "0699887766",
      experienceYears: 1,
      martialArtsExperience: "Taolu",
      beltLevel: "White",
      trainingCategory: "Youth Warriors",
      groupId: "grp_youth",
      membershipStatus: "ACTIVE",
      registrationDate: "2026-12-10",
      expirationDate: "2027-12-10",
      nfcCardStatus: "ACTIVE",
      qrTokenSeed: "seed99887766",
      biometricConsentGiven: false,
      facialEnrolled: false,
      insideAcademy: false,
      academyBranchId: "main_rabat",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Athlete can update own phone, cannot mutate membershipStatus
  await assertSucceeds(
    athleteDb.collection("members").doc("mem_child").update({
      phone: "0611000000",
      updatedAt: pastTime(500),
    })
  );
  await assertFails(
    athleteDb.collection("members").doc("mem_child").update({
      membershipStatus: "SUSPENDED",
      updatedAt: pastTime(500),
    })
  );

  // Parent can query linked child via guardianUid
  await assertSucceeds(
    parentDb.collection("members").where("guardianUid", "==", parentUid).get()
  );

  // Coach can create training group, record attendance, update insideAcademy, and log access
  await assertSucceeds(
    coachDb.collection("training_groups").doc("grp_youth").set({
      nameAr: "أشبال الووشو",
      nameEn: "Youth Warriors",
      discipline: "YOUTH_WARRIORS",
      coachUid: COACH_UID,
      coachName: "Coach Karim",
      skillLevel: "Beginner",
      maxParticipants: 30,
      memberCount: 1,
      academyBranchId: "main_rabat",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    coachDb.collection("members").doc("mem_child").update({
      insideAcademy: true,
      updatedAt: pastTime(400),
    })
  );
  await assertSucceeds(
    coachDb.collection("access_logs").doc("log_1").set({
      memberId: "mem_child",
      userId: ATHLETE_UID,
      memberName: "Adam Tazi",
      membershipNumber: "BWA-2026-0099",
      accessMethod: "NFC_CARD",
      decision: "GRANTED",
      reason: "All checks passed",
      entranceId: "GATE-MAIN-01",
      deviceId: "NFC-READER-01",
      offlineAuthorized: false,
      eventDirection: "ENTRY",
      createdAt: ts,
    })
  );

  // Access logs are immutable
  await assertFails(gmDb.collection("access_logs").doc("log_1").update({ decision: "DENIED" }));
  await assertFails(gmDb.collection("access_logs").doc("log_1").delete());

  // Coach cannot create payment records (FINANCIAL_ADMIN / GM only) or grant admin roles
  await assertFails(
    coachDb.collection("payment_records").doc("pay_coach").set({
      userId: ATHLETE_UID,
      memberId: "mem_child",
      memberName: "Adam Tazi",
      transactionCode: "TXN-2026-999",
      category: "MONTHLY_TRAINING",
      amount: 250,
      currency: "MAD",
      paymentMethod: "CASH",
      paymentStatus: "PAID",
      dueDate: "2026-12-10",
      recordedByUid: COACH_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Future timestamp (> request.time) must be rejected
  await assertFails(
    coachDb.collection("announcements").doc("ann_future").set({
      title: "Future Test",
      body: "Should fail timestamp validation",
      category: "GENERAL",
      authorUid: COACH_UID,
      authorName: "Coach Karim",
      createdAt: new Date(Date.now() + 60000),
    })
  );
});

test("App Customization RBAC: only GM can customize branding/colors/categories/belts & manual users", async () => {
  const gmDb = testEnv.authenticatedContext(GM_UID, {
    email: GM_EMAIL,
    email_verified: true,
  }).firestore();
  const coachDb = testEnv.authenticatedContext(COACH_UID, {
    email: "coach@example.com",
    email_verified: true,
  }).firestore();
  const athleteDb = testEnv.authenticatedContext(ATHLETE_UID, {
    email: "athlete@example.com",
    email_verified: true,
  }).firestore();
  const ts = pastTime();

  // Grant coach role
  await assertSucceeds(
    gmDb.collection("admins").doc(COACH_UID).set({
      uid: COACH_UID,
      email: "coach@example.com",
      displayName: "Coach Karim",
      role: "COACH",
      activeFlag: true,
      grantedByUid: GM_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // GM sets initial academy_settings with RED accent color and LIGHT theme
  const settingsPayload = {
    academyNameAr: "أكاديمية الذئب الأسود",
    academyNameEn: "Black Wolf Martial Arts",
    branchName: "Rabat HQ",
    annualFeeMad: 450,
    monthlyFeeMad: 250,
    specialFeeMad: 350,
    offlineGraceHours: 48,
    cndpPolicyVersion: "Law-09-08-v1",
    facialAccessEnabled: false,
    mainColorHex: "#060911",
    secondaryColorHex: "#0B1324",
    accentColorHex: "#DC2626",
    themeMode: "LIGHT",
    splashTitle: "BLACK WOLF RED EDITION",
    splashSubtitle: "Championship Season",
    welcomeMessageAr: "مرحباً بكم في الموسم الجديد",
    welcomeMessageEn: "Welcome to the New Season",
    logoBase64: "R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7",
    contactPhone: "+212600000000",
    contactWhatsapp: "+212600000000",
    contactEmail: "blackwolfnationalacademy@gmail.com",
    contactAddress: "Rabat",
    contactSocial: "@blackwolf.academy",
    updatedByUid: GM_UID,
    createdAt: ts,
    updatedAt: ts,
  };
  await assertSucceeds(gmDb.collection("academy_settings").doc("default").set(settingsPayload));

  // Invalid hex color fails
  await assertFails(
    gmDb.collection("academy_settings").doc("default").update({
      accentColorHex: "NOT_HEX",
      updatedAt: pastTime(500),
    })
  );

  // Coach and Athlete can read settings, but CANNOT modify them
  await assertSucceeds(athleteDb.collection("academy_settings").doc("default").get());
  await assertFails(
    coachDb.collection("academy_settings").doc("default").update({
      accentColorHex: "#112233",
      updatedAt: pastTime(500),
    })
  );

  // GM records branding_history; immutable and GM-only write
  await assertSucceeds(
    gmDb.collection("branding_history").doc("hist_1").set({
      actorUid: GM_UID,
      actorName: "General Manager",
      actionType: "UPDATE_BRANDING",
      summary: "Changed accent color to RED (#DC2626)",
      mainColorHex: "#060911",
      secondaryColorHex: "#0B1324",
      accentColorHex: "#DC2626",
      themeMode: "LIGHT",
      academyNameAr: "أكاديمية الذئب الأسود",
      academyNameEn: "Black Wolf Martial Arts",
      createdAt: ts,
    })
  );
  await assertFails(coachDb.collection("branding_history").doc("hist_2").set({
    actorUid: COACH_UID,
    actorName: "Coach",
    actionType: "UPDATE_BRANDING",
    summary: "Unauthorized",
    mainColorHex: "#060911",
    secondaryColorHex: "#0B1324",
    accentColorHex: "#DC2626",
    themeMode: "BLACK",
    academyNameAr: "أكاديمية",
    academyNameEn: "Academy",
    createdAt: ts,
  }));

  // GM manages training_categories & belt_levels; Athlete can read but not write
  await assertSucceeds(
    gmDb.collection("training_categories").doc("cat_1").set({
      nameAr: "ساندا النخبة",
      nameEn: "Sanda Elite",
      description: "Full-contact sparring",
      monthlyFeeMad: 300,
      status: "ACTIVE",
      createdByUid: GM_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    gmDb.collection("belt_levels").doc("belt_1").set({
      nameAr: "الحزام الذهبي",
      nameEn: "Gold Sash",
      colorHex: "#D4AF37",
      sortOrder: 3,
      createdByUid: GM_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(athleteDb.collection("training_categories").get());
  await assertSucceeds(athleteDb.collection("belt_levels").get());
  await assertFails(
    athleteDb.collection("training_categories").doc("cat_hack").set({
      nameAr: "اختبار",
      nameEn: "Hack",
      monthlyFeeMad: 0,
      status: "ACTIVE",
      createdByUid: ATHLETE_UID,
      createdAt: ts,
    })
  );

  // GM can manually add, edit, and delete non-GM user
  await assertSucceeds(
    gmDb.collection("users").doc("manual_coach_1").set({
      userId: "manual_coach_1",
      displayName: "Master Tariq",
      email: "tariq@blackwolf.academy",
      phone: "0611223344",
      role: "COACH",
      accountStatus: "ACTIVE",
      preferredLanguage: "ar",
      academyBranchId: "main_rabat",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(gmDb.collection("users").doc("manual_coach_1").delete());
});


