const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_rafi";
const ADMIN_EMAIL = "abushyedrafi99@gmail.com";
const ALICE_UID = "alice_player";
const BOB_UID = "bob_player";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 2000) {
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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("matches").where("published", "==", true).get());
  await assertFails(unauthDb.collection("standings").where("published", "==", true).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("deposit_requests").where("userId", "==", ALICE_UID).get());
  await assertFails(unauthDb.collection("support_tickets").where("userId", "==", ALICE_UID).get());
});

test("User account onboarding & wallet security: zero starting balance, profile update allowed, no self-minting", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const created = pastDate(5000);

  // Cannot create profile with non-zero walletBalance
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      accountCompleted: false,
      walletBalance: 500,
      totalDeposited: 500,
      totalSpent: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid profile creation with 0 balance
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      accountCompleted: false,
      walletBalance: 0,
      totalDeposited: 0,
      totalSpent: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Alice completes her player account onboarding with email and mobile number
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Pro",
      email: "alice.bd@example.com",
      ffIgn: "ALICE_BD",
      ffUid: "123456789",
      phone: "01711223344",
      accountCompleted: true,
      updatedAt: pastDate(2000),
    })
  );

  // Cannot self-increase walletBalance
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      walletBalance: 1000,
      totalDeposited: 1000,
      updatedAt: pastDate(1000),
    })
  );

  // Updating profile email to ADMIN_EMAIL does NOT grant admin privileges
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      email: ADMIN_EMAIL,
      updatedAt: pastDate(900),
    })
  );
  await assertFails(aliceDb.collection("users").get());

  // Unverified spoofed admin email cannot read other users
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(spoofedAdminDb.collection("users").doc(ALICE_UID).get());
});

test("bKash/Nagad deposit request & Admin approval transaction flow", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      accountCompleted: true,
      walletBalance: 0,
      totalDeposited: 0,
      totalSpent: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("deposit_requests").doc("dep_1").set({
      userId: ALICE_UID,
      userName: "Alice",
      method: "BKASH",
      senderNumber: "01711223344",
      trxId: "BKH82A91X",
      amount: 200,
      status: "PENDING",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("deposit_requests").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("deposit_requests").get());
  await assertFails(bobDb.collection("deposit_requests").doc("dep_1").get());

  await assertSucceeds(
    adminDb.collection("deposit_requests").doc("dep_1").update({
      status: "APPROVED",
      adminNote: "Verified",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      walletBalance: 200,
      totalDeposited: 200,
      updatedAt: pastDate(1000),
    })
  );
});

test("Custom match creation, wallet-paid team registration, PII isolation, Room ID protection, and automatic standings", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const t0 = pastDate(20000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      accountCompleted: true,
      walletBalance: 200,
      totalDeposited: 200,
      totalSpent: 0,
      createdAt: t0,
      updatedAt: t0,
    });
  });

  // Admin creates custom match mode + rulesNote
  await assertSucceeds(
    adminDb.collection("matches").doc("match_1").set({
      createdBy: ADMIN_UID,
      title: "1v1 কাস্টম চ্যালেঞ্জ",
      mode: "1v1 Custom",
      mapName: "Nextera",
      rulesNote: "নো গ্রেনেড, অনলি হেডশট",
      entryFee: 50,
      prizePool: 500,
      perKillPrize: 10,
      winPoints: 12,
      killPoints: 1,
      maxSlots: 12,
      registeredCount: 0,
      scheduledTime: "রাত ৯:০০ টা",
      status: "UPCOMING",
      published: true,
      createdAt: t0,
      updatedAt: t0,
    })
  );

  await assertSucceeds(
    adminDb.collection("matches").doc("match_1").collection("room").doc("credentials").set({
      roomId: "44556677",
      roomPassword: "FF99",
      updatedAt: t0,
    })
  );

  await assertFails(bobDb.collection("matches").doc("match_1").collection("room").doc("credentials").get());

  const t1 = pastDate(5000);
  const batch = aliceDb.batch();
  batch.update(aliceDb.collection("users").doc(ALICE_UID), {
    walletBalance: 150,
    totalSpent: 50,
    updatedAt: t1,
  });
  batch.set(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_join_1"), {
    userId: ALICE_UID,
    type: "MATCH_ENTRY",
    method: "WALLET",
    amount: 50,
    title: "1v1 কাস্টম চ্যালেঞ্জ",
    referenceId: "match_1",
    createdAt: t1,
  });
  batch.set(aliceDb.collection("matches").doc("match_1").collection("registrations").doc(ALICE_UID), {
    matchId: "match_1",
    userId: ALICE_UID,
    teamName: "Team Tiger BD",
    playerNames: ["TigerSakib"],
    paidAmount: 50,
    kills: 0,
    placement: 0,
    matchPoints: 0,
    createdAt: t1,
    updatedAt: t1,
  });
  batch.set(
    aliceDb.collection("matches").doc("match_1").collection("registrations").doc(ALICE_UID).collection("private").doc("contact"),
    {
      userId: ALICE_UID,
      matchId: "match_1",
      contactNumber: "01712345678",
      createdAt: t1,
    }
  );
  batch.update(aliceDb.collection("matches").doc("match_1"), {
    registeredCount: 1,
    updatedAt: t1,
  });
  batch.set(aliceDb.collection("app_config").doc("owner_wallet"), {
    walletBalance: 50,
    totalCollected: 50,
    totalWithdrawn: 0,
    lastMatchId: "match_1",
    createdAt: t1,
    updatedAt: t1,
  });
  batch.set(aliceDb.collection("app_config").doc("owner_wallet").collection("transactions").doc("otx_join_1"), {
    type: "ENTRY_FEE_COLLECTED",
    method: "WALLET",
    amount: 50,
    title: "Team Tiger BD — 1v1 কাস্টম চ্যালেঞ্জ",
    matchId: "match_1",
    payerUserId: ALICE_UID,
    createdAt: t1,
  });
  await assertSucceeds(batch.commit());

  await assertSucceeds(aliceDb.collection("matches").doc("match_1").collection("room").doc("credentials").get());
  await assertFails(
    bobDb.collection("matches").doc("match_1").collection("registrations").doc(ALICE_UID).collection("private").doc("contact").get()
  );
});

test("Live Support ticket & message isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const t0 = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("support_tickets").doc("ticket_1").set({
      userId: ALICE_UID,
      userName: "Alice",
      subject: "বিকাশ পেমেন্ট সমস্যা",
      status: "OPEN",
      lastMessage: "টাকা পাঠিয়েছি কিন্তু অ্যাড হয়নি",
      unreadByAdmin: true,
      createdAt: t0,
      updatedAt: t0,
    })
  );

  await assertFails(bobDb.collection("support_tickets").doc("ticket_1").get());
});

test("AppSettings, Anti-Emulator mobileOnly lock, CheatReport moderation, and Ban enforcement", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const t0 = pastDate(15000);

  // Non-admin cannot write app_config/settings
  await assertFails(
    aliceDb.collection("app_config").doc("settings").set({
      bkashNumber: "01700000000",
      nagadNumber: "01800000000",
      announcementText: "Hacked notice",
      antiCheatLockEnabled: false,
      updatedAt: t0,
    })
  );

  // Admin writes app_config/settings with antiCheatLockEnabled = true
  await assertSucceeds(
    adminDb.collection("app_config").doc("settings").set({
      bkashNumber: "01711000111",
      nagadNumber: "01811000222",
      announcementText: "স্বাগতম RTY TOUR BD-তে!",
      antiCheatLockEnabled: true,
      updatedAt: t0,
    })
  );
  await assertSucceeds(aliceDb.collection("app_config").doc("settings").get());

  // Alice profile is EMULATOR, Bob profile is CLEAN
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Emu",
      email: "alice@example.com",
      accountCompleted: true,
      deviceHash: "DEV-EMU111",
      securityStatus: "EMULATOR",
      cheatStrikes: 0,
      banned: false,
      walletBalance: 0,
      totalDeposited: 0,
      totalSpent: 0,
      createdAt: t0,
      updatedAt: t0,
    })
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob Mobile",
      email: "bob@example.com",
      accountCompleted: true,
      deviceHash: "DEV-MOB222",
      securityStatus: "CLEAN",
      cheatStrikes: 0,
      banned: false,
      walletBalance: 0,
      totalDeposited: 0,
      totalSpent: 0,
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // Create Mobile-Only free match
  await assertSucceeds(
    adminDb.collection("matches").doc("mob_match").set({
      createdBy: ADMIN_UID,
      title: "Mobile Only Clash",
      mode: "SQUAD",
      mapName: "Bermuda",
      mobileOnly: true,
      entryFee: 0,
      prizePool: 500,
      perKillPrize: 10,
      winPoints: 12,
      killPoints: 1,
      maxSlots: 12,
      registeredCount: 0,
      scheduledTime: "Tonight 9 PM",
      status: "UPCOMING",
      published: true,
      createdAt: t0,
      updatedAt: t0,
    })
  );
  await assertSucceeds(
    adminDb.collection("matches").doc("mob_match").collection("room").doc("credentials").set({
      roomId: "99887766",
      roomPassword: "CLEAN",
      updatedAt: t0,
    })
  );

  // Alice (EMULATOR) is blocked from registering in mobileOnly match
  const t1 = pastDate(5000);
  const emuBatch = aliceDb.batch();
  emuBatch.set(aliceDb.collection("matches").doc("mob_match").collection("registrations").doc(ALICE_UID), {
    matchId: "mob_match",
    userId: ALICE_UID,
    teamName: "Emu Squad",
    playerNames: ["EmuPlayer"],
    paidAmount: 0,
    kills: 0,
    placement: 0,
    matchPoints: 0,
    createdAt: t1,
    updatedAt: t1,
  });
  emuBatch.update(aliceDb.collection("matches").doc("mob_match"), {
    registeredCount: 1,
    updatedAt: t1,
  });
  await assertFails(emuBatch.commit());

  // Bob (CLEAN) succeeds in registering
  const cleanBatch = bobDb.batch();
  cleanBatch.set(bobDb.collection("matches").doc("mob_match").collection("registrations").doc(BOB_UID), {
    matchId: "mob_match",
    userId: BOB_UID,
    teamName: "Mobile Kings",
    playerNames: ["BobKing"],
    paidAmount: 0,
    kills: 0,
    placement: 0,
    matchPoints: 0,
    createdAt: t1,
    updatedAt: t1,
  });
  cleanBatch.update(bobDb.collection("matches").doc("mob_match"), {
    registeredCount: 1,
    updatedAt: t1,
  });
  await assertSucceeds(cleanBatch.commit());

  // Bob can view Room ID & submit cheat report
  await assertSucceeds(bobDb.collection("matches").doc("mob_match").collection("room").doc("credentials").get());
  await assertSucceeds(
    bobDb.collection("cheat_reports").doc("rep_1").set({
      reporterId: BOB_UID,
      reporterName: "Bob Mobile",
      matchId: "mob_match",
      matchTitle: "Mobile Only Clash",
      suspectUserId: ALICE_UID,
      suspectName: "Alice Emu",
      suspectUid: "11223344",
      cheatType: "PANEL_AIMBOT",
      description: "Suspicious headshot panel usage",
      status: "PENDING",
      createdAt: t1,
      updatedAt: t1,
    })
  );

  // Alice cannot read Bob's cheat report
  await assertFails(aliceDb.collection("cheat_reports").doc("rep_1").get());

  // Admin bans Bob and marks report
  await assertSucceeds(
    adminDb.collection("users").doc(BOB_UID).update({
      banned: true,
      banReason: "Panel confirmed",
      cheatStrikes: 1,
      updatedAt: pastDate(1000),
    })
  );

  // Banned Bob can no longer read Room ID
  await assertFails(bobDb.collection("matches").doc("mob_match").collection("room").doc("credentials").get());
  // Bob cannot unban himself or delete his banned profile to evade ban
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).update({
      banned: false,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(bobDb.collection("users").doc(BOB_UID).delete());

  // Non-banned Alice can delete her own profile (Play Store Account Deletion policy), cannot delete Bob
  await assertFails(aliceDb.collection("users").doc(BOB_UID).delete());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).delete());

  // Non-super-admin cannot create legacy /admins or normal_admins slots
  await assertFails(
    bobDb.collection("normal_admins").doc("admin_1").set({
      slotId: "admin_1",
      slotNumber: 1,
      displayName: "Bob",
      email: "bob@example.com",
      passwordHash: "salt1234:abcd1234abcd1234",
      role: "NORMAL_ADMIN",
      active: true,
      createdBy: BOB_UID,
      createdAt: t0,
      updatedAt: t0,
    })
  );
  await assertFails(
    bobDb.collection("admins").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      promotedBy: BOB_UID,
      createdAt: t0,
    })
  );

  // Instant In-Match Anti-Head-Emulator & Anti-Panel ID Ban Watchdog:
  // Re-create Alice cleanly first
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      ffIgn: "ALICE_PRO",
      ffUid: "2233445566",
      accountCompleted: true,
      walletBalance: 0,
      totalDeposited: 0,
      totalSpent: 0,
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
  // Cannot self-ban with CLEAN status, and CANNOT unban self
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      banned: true,
      banReason: "Fake self ban",
      cheatStrikes: 1,
      securityStatus: "CLEAN",
      updatedAt: pastDate(200),
    })
  );
  // In-match anti-cheat watchdog atomically triggers permanent ID ban & auto-banned Garena evidence report when Head Emulator / Panel is detected
  const tBan = pastDate(100);
  const autoBanBatch = aliceDb.batch();
  autoBanBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    banned: true,
    banReason: "হেড ইমুলেটর / প্যানেল শনাক্ত হওয়ায় ম্যাচ থেকে ডাইরেক্ট আইডি ব্যান",
    cheatStrikes: 1,
    securityStatus: "TAMPERED",
    deviceHash: "DEV-HACK1234",
    updatedAt: tBan,
  });
  autoBanBatch.set(aliceDb.collection("cheat_reports").doc("auto_ban_1"), {
    reporterId: ALICE_UID,
    reporterName: "Anti-Cheat Watchdog",
    matchId: "mobile_only_match",
    matchTitle: "Mobile Clash",
    suspectUserId: ALICE_UID,
    suspectName: "ALICE_PRO",
    suspectUid: "2233445566",
    cheatType: "PANEL_AIMBOT",
    description: "অটোমেটিক ডিটেকশন: ইন-ম্যাচ প্যানেল/ইনজেক্টর (frida)",
    status: "BANNED",
    adminNote: "Auto-Banned In-Match • Ready for Garena FF Support Report",
    createdAt: tBan,
    updatedAt: tBan,
  });
  await assertSucceeds(autoBanBatch.commit());
  // Alice cannot unban herself after auto-ban
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      banned: false,
      banReason: "",
      updatedAt: pastDate(50),
    })
  );

  // selfRegistrationOpen = false blocks player self-registration until admin enables it
  await assertSucceeds(
    adminDb.collection("matches").doc("closed_reg_match").set({
      createdBy: ADMIN_UID,
      title: "Closed Reg Match",
      mode: "SOLO",
      mapName: "Bermuda",
      mobileOnly: false,
      selfRegistrationOpen: false,
      entryFee: 0,
      prizePool: 200,
      perKillPrize: 5,
      winPoints: 12,
      killPoints: 1,
      maxSlots: 12,
      registeredCount: 0,
      scheduledTime: "Tonight 10 PM",
      status: "UPCOMING",
      published: true,
      createdAt: t0,
      updatedAt: t0,
    })
  );
  const carolDb = testEnv.authenticatedContext("carol", {
    email: "carol@example.com",
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    carolDb.collection("users").doc("carol").set({
      userId: "carol",
      displayName: "Carol Solo",
      email: "carol@example.com",
      accountCompleted: true,
      securityStatus: "CLEAN",
      cheatStrikes: 0,
      banned: false,
      walletBalance: 0,
      totalDeposited: 0,
      totalSpent: 0,
      createdAt: t0,
      updatedAt: t0,
    })
  );
  const closedRegBatch = carolDb.batch();
  closedRegBatch.set(carolDb.collection("matches").doc("closed_reg_match").collection("registrations").doc("carol"), {
    matchId: "closed_reg_match",
    userId: "carol",
    teamName: "Carol Solo",
    playerNames: ["CarolSolo"],
    paidAmount: 0,
    kills: 0,
    placement: 0,
    matchPoints: 0,
    createdAt: t1,
    updatedAt: t1,
  });
  closedRegBatch.update(carolDb.collection("matches").doc("closed_reg_match"), {
    registeredCount: 1,
    updatedAt: t1,
  });
  await assertFails(closedRegBatch.commit());

  await assertSucceeds(
    adminDb.collection("matches").doc("closed_reg_match").update({
      selfRegistrationOpen: true,
      updatedAt: pastDate(100),
    })
  );
  const openRegBatch = carolDb.batch();
  openRegBatch.set(carolDb.collection("matches").doc("closed_reg_match").collection("registrations").doc("carol"), {
    matchId: "closed_reg_match",
    userId: "carol",
    teamName: "Carol Solo",
    playerNames: ["CarolSolo"],
    paidAmount: 0,
    kills: 0,
    placement: 0,
    matchPoints: 0,
    createdAt: t1,
    updatedAt: t1,
  });
  openRegBatch.update(carolDb.collection("matches").doc("closed_reg_match"), {
    registeredCount: 1,
    updatedAt: t1,
  });
  await assertSucceeds(openRegBatch.commit());
});

test("Password-protected Withdraw Requests, atomic wallet deduction & admin approval/refund", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const t0 = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      accountCompleted: true,
      walletBalance: 0,
      totalDeposited: 0,
      totalSpent: 0,
      totalWithdrawn: 0,
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // Admin approves a 500 BDT Add Money deposit for Alice
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      walletBalance: 500,
      totalDeposited: 500,
      updatedAt: pastDate(8000),
    })
  );

  // Without withdrawPassHash, Alice CANNOT submit a withdraw request
  await assertFails(
    aliceDb.collection("withdraw_requests").doc("w_fail").set({
      userId: ALICE_UID,
      userName: "Alice",
      method: "BKASH",
      receiverNumber: "01711223344",
      amount: 100,
      status: "PENDING",
      createdAt: pastDate(7000),
      updatedAt: pastDate(7000),
    })
  );

  // Alice sets her withdraw password hash
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      withdrawPassHash: "salt1234567890:abcdef1234567890abcdef1234567890",
      updatedAt: pastDate(6000),
    })
  );

  // Alice submits atomic withdraw of 200 BDT
  const t1 = pastDate(5000);
  const wBatch = aliceDb.batch();
  wBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    walletBalance: 300,
    totalWithdrawn: 200,
    updatedAt: t1,
  });
  wBatch.set(aliceDb.collection("withdraw_requests").doc("w_1"), {
    userId: ALICE_UID,
    userName: "Alice",
    method: "BKASH",
    receiverNumber: "01711223344",
    amount: 200,
    status: "PENDING",
    createdAt: t1,
    updatedAt: t1,
  });
  wBatch.set(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_w1"), {
    userId: ALICE_UID,
    type: "WITHDRAW",
    method: "BKASH",
    amount: 200,
    title: "bKash উইথড্র অনুরোধ (01711223344)",
    referenceId: "w_1",
    createdAt: t1,
  });
  await assertSucceeds(wBatch.commit());

  // Bob cannot read Alice's withdraw request; Alice cannot self-approve
  await assertFails(bobDb.collection("withdraw_requests").doc("w_1").get());
  await assertFails(
    aliceDb.collection("withdraw_requests").doc("w_1").update({
      status: "APPROVED",
      updatedAt: pastDate(3000),
    })
  );

  // Admin approves w_1
  await assertSucceeds(
    adminDb.collection("withdraw_requests").doc("w_1").update({
      status: "APPROVED",
      adminNote: "Paid via bKash",
      updatedAt: pastDate(2000),
    })
  );

  // Admin rejects w_2 and refunds 100 BDT back to Alice
  const t2 = pastDate(1500);
  const w2Batch = aliceDb.batch();
  w2Batch.update(aliceDb.collection("users").doc(ALICE_UID), {
    walletBalance: 200,
    totalWithdrawn: 300,
    updatedAt: t2,
  });
  w2Batch.set(aliceDb.collection("withdraw_requests").doc("w_2"), {
    userId: ALICE_UID,
    userName: "Alice",
    method: "NAGAD",
    receiverNumber: "01811223344",
    amount: 100,
    status: "PENDING",
    createdAt: t2,
    updatedAt: t2,
  });
  await assertSucceeds(w2Batch.commit());

  const rejectBatch = adminDb.batch();
  rejectBatch.update(adminDb.collection("withdraw_requests").doc("w_2"), {
    status: "REJECTED",
    adminNote: "Invalid Nagad number",
    updatedAt: pastDate(500),
  });
  rejectBatch.update(adminDb.collection("users").doc(ALICE_UID), {
    walletBalance: 300,
    totalWithdrawn: 200,
    updatedAt: pastDate(500),
  });
  rejectBatch.set(adminDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_ref2"), {
    userId: ALICE_UID,
    type: "WITHDRAW_REFUND",
    method: "NAGAD",
    amount: 100,
    title: "উইথড্র বাতিল - ব্যালেন্স ফেরত",
    referenceId: "w_2",
    createdAt: pastDate(500),
  });
  await assertSucceeds(rejectBatch.commit());
});

test("4-Position Admin System: 1 Super Admin + 3 Normal Admins (Admin 1-3) strictly scoped to Create & Delete Match + Activity Log", async () => {
  const superAdminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const admin1Db = testEnv.authenticatedContext(BOB_UID, { email: "admin1@example.com", email_verified: true }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const t0 = pastDate(15000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      accountCompleted: true,
      walletBalance: 0,
      totalDeposited: 0,
      totalSpent: 0,
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // Super Admin creates Normal Admin 1, 2, 3 slots; slot admin_4 MUST FAIL (max 3 Normal Admins)
  await assertSucceeds(
    superAdminDb.collection("normal_admins").doc("admin_1").set({
      slotId: "admin_1",
      slotNumber: 1,
      displayName: "Admin One",
      email: "admin1@example.com",
      passwordHash: "salt0001:9f86d081884c7d659a2feaa0c55ad015",
      role: "NORMAL_ADMIN",
      active: true,
      createdBy: ADMIN_UID,
      createdAt: t0,
      updatedAt: t0,
    })
  );
  await assertSucceeds(
    superAdminDb.collection("normal_admins").doc("admin_2").set({
      slotId: "admin_2",
      slotNumber: 2,
      displayName: "Admin Two",
      email: "admin2@example.com",
      passwordHash: "salt0002:9f86d081884c7d659a2feaa0c55ad015",
      role: "NORMAL_ADMIN",
      active: true,
      createdBy: ADMIN_UID,
      createdAt: t0,
      updatedAt: t0,
    })
  );
  await assertSucceeds(
    superAdminDb.collection("normal_admins").doc("admin_3").set({
      slotId: "admin_3",
      slotNumber: 3,
      displayName: "Admin Three",
      email: "admin3@example.com",
      passwordHash: "salt0003:9f86d081884c7d659a2feaa0c55ad015",
      role: "NORMAL_ADMIN",
      active: false,
      createdBy: ADMIN_UID,
      createdAt: t0,
      updatedAt: t0,
    })
  );
  await assertFails(
    superAdminDb.collection("normal_admins").doc("admin_4").set({
      slotId: "admin_4",
      slotNumber: 4,
      displayName: "Admin Four",
      email: "admin4@example.com",
      passwordHash: "salt0004:9f86d081884c7d659a2feaa0c55ad015",
      role: "NORMAL_ADMIN",
      active: true,
      createdBy: ADMIN_UID,
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // Admin 1 can read ONLY their own slot (not admin_2 or listing normal_admins)
  await assertSucceeds(admin1Db.collection("normal_admins").doc("admin_1").get());
  await assertFails(admin1Db.collection("normal_admins").doc("admin_2").get());
  await assertFails(admin1Db.collection("normal_admins").get());
  await assertFails(aliceDb.collection("normal_admins").doc("admin_1").get());

  // Admin 1 CAN create a match + atomic room credentials + log CREATE_MATCH activity
  const t1 = pastDate(8000);
  const createMatchBatch = admin1Db.batch();
  createMatchBatch.set(admin1Db.collection("matches").doc("na_match_1"), {
    createdBy: BOB_UID,
    title: "Normal Admin Night Clash",
    mode: "SQUAD",
    mapName: "Bermuda",
    mobileOnly: true,
    selfRegistrationOpen: true,
    entryFee: 30,
    prizePool: 300,
    perKillPrize: 0,
    winPoints: 12,
    killPoints: 1,
    maxSlots: 12,
    registeredCount: 0,
    scheduledTime: "2026-12-15 • 09:00 PM",
    matchDate: "2026-12-15",
    matchTime: "09:00 PM",
    status: "UPCOMING",
    published: true,
    createdAt: t1,
    updatedAt: t1,
  });
  createMatchBatch.set(admin1Db.collection("matches").doc("na_match_1").collection("room").doc("credentials"), {
    roomId: "99887766",
    roomPassword: "RTY22",
    updatedAt: t1,
  });
  await assertSucceeds(createMatchBatch.commit());

  await assertSucceeds(
    admin1Db.collection("admin_activity_logs").doc("log_na_create").set({
      actorUid: BOB_UID,
      actorName: "Admin One",
      actorEmail: "admin1@example.com",
      actorRole: "NORMAL_ADMIN",
      slotId: "admin_1",
      actionType: "CREATE_MATCH",
      targetId: "na_match_1",
      targetTitle: "Normal Admin Night Clash",
      details: "Bermuda • SQUAD • Entry ৳30",
      createdAt: t1,
    })
  );

  // Admin 1 CANNOT edit existing matches, publish/unpublish, cancel, change room later, or delete match with players
  await assertFails(
    admin1Db.collection("matches").doc("na_match_1").update({
      prizePool: 9999,
      updatedAt: pastDate(5000),
    })
  );
  await assertFails(
    admin1Db.collection("matches").doc("na_match_1").update({
      status: "LIVE",
      updatedAt: pastDate(5000),
    })
  );
  await assertFails(
    admin1Db.collection("matches").doc("na_match_1").update({
      published: false,
      updatedAt: pastDate(5000),
    })
  );
  await assertFails(
    admin1Db.collection("matches").doc("na_match_1").collection("room").doc("credentials").update({
      roomId: "0000",
      roomPassword: "HACK",
      updatedAt: pastDate(5000),
    })
  );

  // Admin 1 CANNOT touch offers, orders, users, bans, settings, other admins, or read activity logs
  await assertFails(
    admin1Db.collection("diamond_packages").doc("na_pkg_fail").set({
      name: "Illegal Offer",
      diamonds: 100,
      priceBdt: 50,
      category: "UID_TOPUP",
      active: true,
      sortOrder: 1,
      createdAt: t1,
      updatedAt: t1,
    })
  );
  await assertFails(admin1Db.collection("users").get());
  await assertFails(admin1Db.collection("users").doc(ALICE_UID).update({ banned: true, banReason: "No", updatedAt: pastDate(4000) }));
  await assertFails(admin1Db.collection("app_config").doc("settings").set({ bkashNumber: "01700000000", nagadNumber: "01800000000", announcementText: "No", antiCheatLockEnabled: true, updatedAt: pastDate(4000) }));
  await assertFails(admin1Db.collection("admin_activity_logs").get());
  await assertFails(
    admin1Db.collection("normal_admins").doc("admin_1").update({
      role: "SUPER_ADMIN",
      updatedAt: pastDate(4000),
    })
  );
  await assertFails(
    admin1Db.collection("admin_activity_logs").doc("log_illegal").set({
      actorUid: BOB_UID,
      actorName: "Admin One",
      actorEmail: "admin1@example.com",
      actorRole: "NORMAL_ADMIN",
      slotId: "admin_1",
      actionType: "BAN_PLAYER",
      targetTitle: "Alice",
      createdAt: t1,
    })
  );

  // Admin 1 CAN delete empty match + room credentials & log DELETE_MATCH
  const delBatch = admin1Db.batch();
  delBatch.delete(admin1Db.collection("matches").doc("na_match_1").collection("room").doc("credentials"));
  delBatch.delete(admin1Db.collection("matches").doc("na_match_1"));
  await assertSucceeds(delBatch.commit());
  await assertSucceeds(
    admin1Db.collection("admin_activity_logs").doc("log_na_delete").set({
      actorUid: BOB_UID,
      actorName: "Admin One",
      actorEmail: "admin1@example.com",
      actorRole: "NORMAL_ADMIN",
      slotId: "admin_1",
      actionType: "DELETE_MATCH",
      targetId: "na_match_1",
      targetTitle: "Normal Admin Night Clash",
      createdAt: pastDate(3000),
    })
  );

  // Super Admin disables Admin 1 access -> Admin 1 is immediately blocked from creating matches!
  await assertSucceeds(
    superAdminDb.collection("normal_admins").doc("admin_1").update({
      active: false,
      updatedAt: pastDate(2000),
    })
  );
  await assertFails(
    admin1Db.collection("matches").doc("na_match_blocked").set({
      createdBy: BOB_UID,
      title: "Blocked Match",
      mode: "SOLO",
      mapName: "Bermuda",
      entryFee: 0,
      prizePool: 100,
      perKillPrize: 0,
      winPoints: 12,
      killPoints: 1,
      maxSlots: 12,
      registeredCount: 0,
      scheduledTime: "10:00 PM",
      status: "UPCOMING",
      published: true,
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Super Admin CAN read all Admin Activity Logs
  await assertSucceeds(superAdminDb.collection("admin_activity_logs").get());
});

test("Referral system: code lookup, atomic bonus payout to referrer & new player, self-refer & double-claim blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const t0 = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      referralCode: "RTYALICE1",
      referralCount: 0,
      referralEarnings: 0,
      accountCompleted: true,
      walletBalance: 0,
      totalDeposited: 0,
      totalSpent: 0,
      createdAt: t0,
      updatedAt: t0,
    })
  );
  await assertSucceeds(
    aliceDb.collection("referral_codes").doc("RTYALICE1").set({
      code: "RTYALICE1",
      userId: ALICE_UID,
      displayName: "Alice",
      createdAt: t0,
    })
  );

  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      email: "bob@example.com",
      referralCode: "RTYBOB99",
      referralCount: 0,
      referralEarnings: 0,
      accountCompleted: true,
      walletBalance: 0,
      totalDeposited: 0,
      totalSpent: 0,
      createdAt: t0,
      updatedAt: t0,
    })
  );
  await assertSucceeds(
    bobDb.collection("referral_codes").doc("RTYBOB99").set({
      code: "RTYBOB99",
      userId: BOB_UID,
      displayName: "Bob",
      createdAt: t0,
    })
  );

  // Self-referral must fail
  await assertFails(
    bobDb.collection("referrals").doc(BOB_UID).set({
      referrerId: BOB_UID,
      referredUserId: BOB_UID,
      referredName: "Bob",
      code: "RTYBOB99",
      bonusAmount: 20,
      welcomeBonus: 10,
      createdAt: pastDate(5000),
    })
  );

  // Bob validly claims Alice's referral code (default bonus 20 to Alice, 10 welcome to Bob)
  const t1 = pastDate(3000);
  const batch = bobDb.batch();
  batch.set(bobDb.collection("referrals").doc(BOB_UID), {
    referrerId: ALICE_UID,
    referredUserId: BOB_UID,
    referredName: "Bob",
    code: "RTYALICE1",
    bonusAmount: 20,
    welcomeBonus: 10,
    createdAt: t1,
  });
  batch.update(bobDb.collection("users").doc(BOB_UID), {
    referredByUserId: ALICE_UID,
    referredByCode: "RTYALICE1",
    walletBalance: 10,
    updatedAt: t1,
  });
  batch.update(bobDb.collection("users").doc(ALICE_UID), {
    walletBalance: 20,
    referralCount: 1,
    referralEarnings: 20,
    updatedAt: t1,
  });
  batch.set(bobDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_ref_a"), {
    userId: ALICE_UID,
    type: "REFERRAL_BONUS",
    method: "REFERRAL",
    amount: 20,
    title: "রেফার বোনাস (Bob)",
    referenceId: BOB_UID,
    createdAt: t1,
  });
  batch.set(bobDb.collection("users").doc(BOB_UID).collection("transactions").doc("tx_ref_b"), {
    userId: BOB_UID,
    type: "REFERRAL_BONUS",
    method: "REFERRAL",
    amount: 10,
    title: "রেফার ওয়েলকাম বোনাস (RTYALICE1)",
    referenceId: ALICE_UID,
    createdAt: t1,
  });
  await assertSucceeds(batch.commit());

  // Bob cannot claim a referral code a second time
  await assertFails(
    bobDb.collection("referrals").doc(BOB_UID).set({
      referrerId: ALICE_UID,
      referredUserId: BOB_UID,
      referredName: "Bob",
      code: "RTYALICE1",
      bonusAmount: 20,
      welcomeBonus: 10,
      createdAt: pastDate(1000),
    })
  );
});

test("Owner Revenue Wallet: match entry fees auto-credit owner wallet, players cannot spoof/withdraw, Super Admin can transfer/cashout", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const t0 = pastDate(15000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      displayName: "Owner Rafi",
      email: ADMIN_EMAIL,
      accountCompleted: true,
      walletBalance: 0,
      totalDeposited: 0,
      totalSpent: 0,
      createdAt: t0,
      updatedAt: t0,
    });
    await ctx.firestore().collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      accountCompleted: true,
      walletBalance: 300,
      totalDeposited: 300,
      totalSpent: 0,
      createdAt: t0,
      updatedAt: t0,
    });
  });

  // Super Admin initializes empty Owner Wallet
  await assertSucceeds(
    adminDb.collection("app_config").doc("owner_wallet").set({
      walletBalance: 0,
      totalCollected: 0,
      totalWithdrawn: 0,
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // Admin publishes a paid match (100 BDT entry fee)
  await assertSucceeds(
    adminDb.collection("matches").doc("paid_m1").set({
      createdBy: ADMIN_UID,
      title: "VIP Paid Clash",
      mode: "SQUAD",
      mapName: "Bermuda",
      mobileOnly: false,
      selfRegistrationOpen: true,
      entryFee: 100,
      prizePool: 800,
      perKillPrize: 20,
      winPoints: 12,
      killPoints: 1,
      maxSlots: 12,
      registeredCount: 0,
      scheduledTime: "9:00 PM",
      status: "UPCOMING",
      published: true,
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // Alice pays 100 BDT entry fee -> goes atomically to Owner Wallet
  const t1 = pastDate(8000);
  const joinBatch = aliceDb.batch();
  joinBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    walletBalance: 200,
    totalSpent: 100,
    updatedAt: t1,
  });
  joinBatch.set(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_p1"), {
    userId: ALICE_UID,
    type: "MATCH_ENTRY",
    method: "WALLET",
    amount: 100,
    title: "VIP Paid Clash এন্ট্রি ফি",
    referenceId: "paid_m1",
    createdAt: t1,
  });
  joinBatch.set(aliceDb.collection("matches").doc("paid_m1").collection("registrations").doc(ALICE_UID), {
    matchId: "paid_m1",
    userId: ALICE_UID,
    teamName: "Alice Squad",
    playerNames: ["Alice"],
    paidAmount: 100,
    kills: 0,
    placement: 0,
    matchPoints: 0,
    createdAt: t1,
    updatedAt: t1,
  });
  joinBatch.update(aliceDb.collection("matches").doc("paid_m1"), {
    registeredCount: 1,
    updatedAt: t1,
  });
  joinBatch.update(aliceDb.collection("app_config").doc("owner_wallet"), {
    walletBalance: 100,
    totalCollected: 100,
    lastMatchId: "paid_m1",
    updatedAt: t1,
  });
  joinBatch.set(aliceDb.collection("app_config").doc("owner_wallet").collection("transactions").doc("otx_1"), {
    type: "ENTRY_FEE_COLLECTED",
    method: "WALLET",
    amount: 100,
    title: "Alice Squad — VIP Paid Clash",
    matchId: "paid_m1",
    payerUserId: ALICE_UID,
    createdAt: t1,
  });
  await assertSucceeds(joinBatch.commit());

  // Non-owner players cannot read owner wallet ledger or withdraw from owner wallet
  await assertFails(bobDb.collection("app_config").doc("owner_wallet").collection("transactions").get());
  await assertFails(
    bobDb.collection("app_config").doc("owner_wallet").update({
      walletBalance: 0,
      totalWithdrawn: 100,
      updatedAt: pastDate(4000),
    })
  );

  // Super Admin transfers 60 BDT to personal wallet
  const t2 = pastDate(2000);
  const transferBatch = adminDb.batch();
  transferBatch.update(adminDb.collection("app_config").doc("owner_wallet"), {
    walletBalance: 40,
    totalWithdrawn: 60,
    updatedAt: t2,
  });
  transferBatch.update(adminDb.collection("users").doc(ADMIN_UID), {
    walletBalance: 60,
    updatedAt: t2,
  });
  transferBatch.set(adminDb.collection("app_config").doc("owner_wallet").collection("transactions").doc("otx_tr1"), {
    type: "TRANSFER_TO_PERSONAL",
    method: "WALLET",
    amount: 60,
    title: "নিজের ব্যক্তিগত ওয়ালেটে ট্রান্সফার",
    createdAt: t2,
  });
  transferBatch.set(adminDb.collection("users").doc(ADMIN_UID).collection("transactions").doc("tx_own1"), {
    userId: ADMIN_UID,
    type: "OWNER_PAYOUT",
    method: "WALLET",
    amount: 60,
    title: "মালিকের আয় ওয়ালেট থেকে প্রাপ্তি",
    referenceId: "owner_wallet",
    createdAt: t2,
  });
  await assertSucceeds(transferBatch.commit());
});

test("Diamond Top-Up Store: catalog management, wallet & bKash orders, owner wallet inflow, and admin fulfillment/refund", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const t0 = pastDate(15000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      accountCompleted: true,
      walletBalance: 500,
      totalDeposited: 500,
      totalSpent: 0,
      createdAt: t0,
      updatedAt: t0,
    });
    await ctx.firestore().collection("app_config").doc("owner_wallet").set({
      walletBalance: 0,
      totalCollected: 0,
      totalWithdrawn: 0,
      createdAt: t0,
      updatedAt: t0,
    });
  });

  // Players cannot create diamond packages
  await assertFails(
    aliceDb.collection("diamond_packages").doc("pkg_hack").set({
      name: "Free 9999 Diamonds",
      diamonds: 9999,
      priceBdt: 10,
      category: "UID_TOPUP",
      active: true,
      sortOrder: 1,
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // Admin creates official 115 Diamonds package (85 BDT) & 240 Diamonds (170 BDT)
  await assertSucceeds(
    adminDb.collection("diamond_packages").doc("pkg_115").set({
      name: "115 Diamonds",
      diamonds: 115,
      priceBdt: 85,
      category: "UID_TOPUP",
      badgeText: "জনপ্রিয়",
      active: true,
      sortOrder: 1,
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // Player lists active packages cleanly
  await assertSucceeds(aliceDb.collection("diamond_packages").where("active", "==", true).get());

  // Player CANNOT spoof price or create a free WALLET order without paying
  await assertFails(
    aliceDb.collection("diamond_orders").doc("ord_spoof").set({
      userId: ALICE_UID,
      userName: "Alice",
      packageId: "pkg_115",
      packageName: "115 Diamonds",
      diamonds: 115,
      priceBdt: 85,
      ffUid: "2458193042",
      paymentMethod: "WALLET",
      status: "PENDING",
      refunded: false,
      createdAt: pastDate(9000),
      updatedAt: pastDate(9000),
    })
  );

  // Alice places a valid WALLET-paid 115 Diamond order -> atomically deducts wallet & credits owner_wallet
  const t1 = pastDate(7000);
  const walletOrderBatch = aliceDb.batch();
  walletOrderBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    walletBalance: 415,
    totalSpent: 85,
    updatedAt: t1,
  });
  walletOrderBatch.set(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_dia_1"), {
    userId: ALICE_UID,
    type: "DIAMOND_TOPUP",
    method: "WALLET",
    amount: 85,
    title: "115 Diamonds টপ-আপ অর্ডার (UID: 2458193042)",
    referenceId: "ord_wallet_1",
    createdAt: t1,
  });
  walletOrderBatch.set(aliceDb.collection("diamond_orders").doc("ord_wallet_1"), {
    userId: ALICE_UID,
    userName: "Alice",
    packageId: "pkg_115",
    packageName: "115 Diamonds",
    diamonds: 115,
    priceBdt: 85,
    ffUid: "2458193042",
    ffIgn: "AliceFF",
    paymentMethod: "WALLET",
    status: "PENDING",
    refunded: false,
    createdAt: t1,
    updatedAt: t1,
  });
  walletOrderBatch.update(aliceDb.collection("app_config").doc("owner_wallet"), {
    walletBalance: 85,
    totalCollected: 85,
    lastOrderId: "ord_wallet_1",
    updatedAt: t1,
  });
  walletOrderBatch.set(aliceDb.collection("app_config").doc("owner_wallet").collection("transactions").doc("otx_dia_1"), {
    type: "DIAMOND_ORDER_COLLECTED",
    method: "WALLET",
    amount: 85,
    title: "ডায়মন্ড অর্ডার: 115 Diamonds (UID: 2458193042)",
    orderId: "ord_wallet_1",
    payerUserId: ALICE_UID,
    createdAt: t1,
  });
  await assertSucceeds(walletOrderBatch.commit());

  // Alice places a direct bKash-paid order
  await assertSucceeds(
    aliceDb.collection("diamond_orders").doc("ord_bkash_1").set({
      userId: ALICE_UID,
      userName: "Alice",
      packageId: "pkg_115",
      packageName: "115 Diamonds",
      diamonds: 115,
      priceBdt: 85,
      ffUid: "2458193042",
      paymentMethod: "BKASH",
      senderNumber: "01711223344",
      trxId: "BKH9911AA",
      status: "PENDING",
      refunded: false,
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    })
  );

  // Bob cannot read Alice's orders (protects Alice UID & bKash number)
  await assertFails(bobDb.collection("diamond_orders").doc("ord_bkash_1").get());

  // Admin marks bKash order PROCESSING then COMPLETED
  await assertSucceeds(
    adminDb.collection("diamond_orders").doc("ord_bkash_1").update({
      status: "PROCESSING",
      adminNote: "টপ-আপ প্রসেস চলছে...",
      updatedAt: pastDate(3000),
    })
  );
  await assertSucceeds(
    adminDb.collection("diamond_orders").doc("ord_bkash_1").update({
      status: "COMPLETED",
      adminNote: "UniPin থেকে ১১৫ ডায়মন্ড পাঠানো হয়েছে",
      updatedAt: pastDate(2000),
    })
  );

  // Admin cancels WALLET order and refunds 85 BDT back to Alice
  const tRefund = pastDate(1000);
  const refundBatch = adminDb.batch();
  refundBatch.update(adminDb.collection("diamond_orders").doc("ord_wallet_1"), {
    status: "CANCELLED",
    adminNote: "ভুল UID দেওয়ায় অর্ডার বাতিল ও টাকা ফেরত",
    refunded: true,
    updatedAt: tRefund,
  });
  refundBatch.update(adminDb.collection("users").doc(ALICE_UID), {
    walletBalance: 500,
    updatedAt: tRefund,
  });
  refundBatch.set(adminDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_dia_ref_1"), {
    userId: ALICE_UID,
    type: "DIAMOND_REFUND",
    method: "WALLET",
    amount: 85,
    title: "ডায়মন্ড অর্ডার বাতিল — টাকা ফেরত",
    referenceId: "ord_wallet_1",
    createdAt: tRefund,
  });
  await assertSucceeds(refundBatch.commit());
});

test("Match Cancellation & Automatic Entry Fee Refund: players & officers blocked from cancelling, admin atomically refunds all players & updates owner wallet", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const t0 = pastDate(20000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      accountCompleted: true,
      walletBalance: 200,
      totalDeposited: 200,
      totalSpent: 0,
      totalWithdrawn: 0,
      createdAt: t0,
      updatedAt: t0,
    });
    await ctx.firestore().collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      email: "bob@example.com",
      accountCompleted: true,
      walletBalance: 150,
      totalDeposited: 150,
      totalSpent: 0,
      totalWithdrawn: 0,
      createdAt: t0,
      updatedAt: t0,
    });
    await ctx.firestore().collection("app_config").doc("owner_wallet").set({
      walletBalance: 0,
      totalCollected: 0,
      totalWithdrawn: 0,
      createdAt: t0,
      updatedAt: t0,
    });
    await ctx.firestore().collection("normal_admins").doc("admin_1").set({
      slotId: "admin_1",
      slotNumber: 1,
      displayName: "Normal Admin Bob",
      email: "bob@example.com",
      passwordHash: "salt0001:9f86d081884c7d659a2feaa0c55ad015",
      role: "NORMAL_ADMIN",
      active: true,
      createdBy: ADMIN_UID,
      createdAt: t0,
      updatedAt: t0,
    });
  });

  await assertSucceeds(
    adminDb.collection("matches").doc("cancel_m1").set({
      createdBy: ADMIN_UID,
      title: "Midnight Paid Squad",
      mode: "SQUAD",
      mapName: "Bermuda",
      mobileOnly: false,
      selfRegistrationOpen: true,
      entryFee: 100,
      prizePool: 800,
      perKillPrize: 10,
      winPoints: 12,
      killPoints: 1,
      maxSlots: 12,
      registeredCount: 0,
      scheduledTime: "11:30 PM",
      status: "UPCOMING",
      published: true,
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // Alice joins (100 BDT)
  const t1 = pastDate(10000);
  const b1 = aliceDb.batch();
  b1.update(aliceDb.collection("users").doc(ALICE_UID), { walletBalance: 100, totalSpent: 100, updatedAt: t1 });
  b1.set(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_m1_a"), {
    userId: ALICE_UID, type: "MATCH_ENTRY", method: "WALLET", amount: 100, title: "Midnight Paid Squad এন্ট্রি ফি", referenceId: "cancel_m1", createdAt: t1,
  });
  b1.set(aliceDb.collection("matches").doc("cancel_m1").collection("registrations").doc(ALICE_UID), {
    matchId: "cancel_m1", userId: ALICE_UID, teamName: "Alice Team", playerNames: ["Alice"], paidAmount: 100, kills: 0, placement: 0, matchPoints: 0, createdAt: t1, updatedAt: t1,
  });
  b1.update(aliceDb.collection("matches").doc("cancel_m1"), { registeredCount: 1, updatedAt: t1 });
  b1.update(aliceDb.collection("app_config").doc("owner_wallet"), { walletBalance: 100, totalCollected: 100, lastMatchId: "cancel_m1", updatedAt: t1 });
  b1.set(aliceDb.collection("app_config").doc("owner_wallet").collection("transactions").doc("otx_m1_a"), {
    type: "ENTRY_FEE_COLLECTED", method: "WALLET", amount: 100, title: "Alice Team — Midnight Paid Squad", matchId: "cancel_m1", payerUserId: ALICE_UID, createdAt: t1,
  });
  await assertSucceeds(b1.commit());

  // Bob joins (100 BDT)
  const t2 = pastDate(8000);
  const b2 = bobDb.batch();
  b2.update(bobDb.collection("users").doc(BOB_UID), { walletBalance: 50, totalSpent: 100, updatedAt: t2 });
  b2.set(bobDb.collection("users").doc(BOB_UID).collection("transactions").doc("tx_m1_b"), {
    userId: BOB_UID, type: "MATCH_ENTRY", method: "WALLET", amount: 100, title: "Midnight Paid Squad এন্ট্রি ফি", referenceId: "cancel_m1", createdAt: t2,
  });
  b2.set(bobDb.collection("matches").doc("cancel_m1").collection("registrations").doc(BOB_UID), {
    matchId: "cancel_m1", userId: BOB_UID, teamName: "Bob Team", playerNames: ["Bob"], paidAmount: 100, kills: 0, placement: 0, matchPoints: 0, createdAt: t2, updatedAt: t2,
  });
  b2.update(bobDb.collection("matches").doc("cancel_m1"), { registeredCount: 2, updatedAt: t2 });
  b2.update(bobDb.collection("app_config").doc("owner_wallet"), { walletBalance: 200, totalCollected: 200, lastMatchId: "cancel_m1", updatedAt: t2 });
  b2.set(bobDb.collection("app_config").doc("owner_wallet").collection("transactions").doc("otx_m1_b"), {
    type: "ENTRY_FEE_COLLECTED", method: "WALLET", amount: 100, title: "Bob Team — Midnight Paid Squad", matchId: "cancel_m1", payerUserId: BOB_UID, createdAt: t2,
  });
  await assertSucceeds(b2.commit());

  // Player (Alice) & Officer (Bob) CANNOT cancel match or forge MATCH_REFUND transactions
  await assertFails(
    aliceDb.collection("matches").doc("cancel_m1").update({
      status: "CANCELLED",
      selfRegistrationOpen: false,
      updatedAt: pastDate(6000),
    })
  );
  await assertFails(
    bobDb.collection("matches").doc("cancel_m1").update({
      status: "CANCELLED",
      updatedAt: pastDate(6000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_fake_refund").set({
      userId: ALICE_UID,
      type: "MATCH_REFUND",
      method: "WALLET",
      amount: 100,
      title: "Fake match refund",
      referenceId: "cancel_m1",
      createdAt: pastDate(6000),
    })
  );

  // Admin atomically cancels match & auto-refunds Alice (100) + Bob (100) & deducts 200 from owner_wallet
  const tCancel = pastDate(3000);
  const cancelBatch = adminDb.batch();
  cancelBatch.update(adminDb.collection("users").doc(ALICE_UID), {
    walletBalance: 200,
    totalSpent: 0,
    updatedAt: tCancel,
  });
  cancelBatch.set(adminDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_m1_ref_a"), {
    userId: ALICE_UID,
    type: "MATCH_REFUND",
    method: "WALLET",
    amount: 100,
    title: "ম্যাচ বাতিল — Midnight Paid Squad এন্ট্রি ফি ফেরত",
    referenceId: "cancel_m1",
    createdAt: tCancel,
  });
  cancelBatch.update(adminDb.collection("matches").doc("cancel_m1").collection("registrations").doc(ALICE_UID), {
    refunded: true,
    updatedAt: tCancel,
  });

  cancelBatch.update(adminDb.collection("users").doc(BOB_UID), {
    walletBalance: 150,
    totalSpent: 0,
    updatedAt: tCancel,
  });
  cancelBatch.set(adminDb.collection("users").doc(BOB_UID).collection("transactions").doc("tx_m1_ref_b"), {
    userId: BOB_UID,
    type: "MATCH_REFUND",
    method: "WALLET",
    amount: 100,
    title: "ম্যাচ বাতিল — Midnight Paid Squad এন্ট্রি ফি ফেরত",
    referenceId: "cancel_m1",
    createdAt: tCancel,
  });
  cancelBatch.update(adminDb.collection("matches").doc("cancel_m1").collection("registrations").doc(BOB_UID), {
    refunded: true,
    updatedAt: tCancel,
  });

  cancelBatch.update(adminDb.collection("app_config").doc("owner_wallet"), {
    walletBalance: 0,
    lastMatchId: "cancel_m1",
    updatedAt: tCancel,
  });
  cancelBatch.set(adminDb.collection("app_config").doc("owner_wallet").collection("transactions").doc("otx_m1_ref"), {
    type: "MATCH_CANCEL_REFUND",
    method: "WALLET",
    amount: 200,
    title: "ম্যাচ বাতিল ফি রিফান্ড: Midnight Paid Squad (2 টি দল)",
    matchId: "cancel_m1",
    createdAt: tCancel,
  });

  cancelBatch.update(adminDb.collection("matches").doc("cancel_m1"), {
    status: "CANCELLED",
    selfRegistrationOpen: false,
    cancelReason: "পর্যাপ্ত প্লেয়ার না থাকায় বাতিল",
    updatedAt: tCancel,
  });
  await assertSucceeds(cancelBatch.commit());

  // Already-cancelled match cannot be modified/re-cancelled by admin
  await assertFails(
    adminDb.collection("matches").doc("cancel_m1").update({
      status: "UPCOMING",
      updatedAt: pastDate(1000),
    })
  );
});

test("Admin Panel: draft & published match lifecycle, match deletion, top-up offer w/ image & dates, APPROVED/REJECTED orders", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const t0 = pastDate(15000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      accountCompleted: true,
      walletBalance: 300,
      totalDeposited: 300,
      totalSpent: 0,
      createdAt: t0,
      updatedAt: t0,
    });
    await ctx.firestore().collection("app_config").doc("owner_wallet").set({
      walletBalance: 0,
      totalCollected: 0,
      totalWithdrawn: 0,
      createdAt: t0,
      updatedAt: t0,
    });
  });

  // 1. Admin creates a draft match (published = false) with separate matchDate & matchTime
  await assertSucceeds(
    adminDb.collection("matches").doc("draft_m1").set({
      createdBy: ADMIN_UID,
      title: "Pro Scrims Draft",
      mode: "SQUAD",
      mapName: "Purgatory",
      mobileOnly: true,
      selfRegistrationOpen: true,
      entryFee: 50,
      prizePool: 500,
      perKillPrize: 10,
      winPoints: 12,
      killPoints: 1,
      maxSlots: 12,
      registeredCount: 0,
      scheduledTime: "2026-12-15 • 09:00 PM",
      matchDate: "2026-12-15",
      matchTime: "09:00 PM",
      status: "UPCOMING",
      published: false,
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // Regular user cannot read draft match directly or list unpublished matches
  await assertFails(aliceDb.collection("matches").doc("draft_m1").get());
  await assertFails(aliceDb.collection("matches").get());
  // Admin CAN list all matches including drafts
  await assertSucceeds(adminDb.collection("matches").get());

  // Admin publishes the match -> user can now read & list published matches
  await assertSucceeds(
    adminDb.collection("matches").doc("draft_m1").update({
      published: true,
      updatedAt: pastDate(10000),
    })
  );
  await assertSucceeds(aliceDb.collection("matches").where("published", "==", true).get());

  // Player cannot delete match; Admin CAN delete match when registeredCount == 0
  await assertFails(aliceDb.collection("matches").doc("draft_m1").delete());
  await assertSucceeds(adminDb.collection("matches").doc("draft_m1").delete());

  // 2. Admin creates an Offer with gameName, bonusDiamonds, imageBase64, startDate, endDate
  await assertSucceeds(
    adminDb.collection("diamond_packages").doc("offer_pro_1").set({
      name: "Weekly Special 240+30",
      gameName: "Free Fire",
      diamonds: 240,
      bonusDiamonds: 30,
      priceBdt: 175,
      category: "UID_TOPUP",
      badgeText: "HOT OFFER",
      imageBase64: "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==",
      startDate: "2026-12-10",
      endDate: "2026-12-20",
      active: true,
      sortOrder: 1,
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // Alice places bKash order and Admin marks APPROVED; Alice places WALLET order and Admin marks REJECTED w/ refund
  await assertSucceeds(
    aliceDb.collection("diamond_orders").doc("ord_app_1").set({
      userId: ALICE_UID,
      userName: "Alice",
      packageId: "offer_pro_1",
      packageName: "Weekly Special 240+30",
      diamonds: 240,
      priceBdt: 175,
      ffUid: "1122334455",
      paymentMethod: "BKASH",
      senderNumber: "01711112222",
      trxId: "TRXAPPROVED1",
      status: "PENDING",
      refunded: false,
      createdAt: pastDate(6000),
      updatedAt: pastDate(6000),
    })
  );
  await assertSucceeds(
    adminDb.collection("diamond_orders").doc("ord_app_1").update({
      status: "APPROVED",
      adminNote: "Verified & delivered",
      updatedAt: pastDate(4000),
    })
  );

  const tOrder2 = pastDate(3000);
  const bWallet = aliceDb.batch();
  bWallet.update(aliceDb.collection("users").doc(ALICE_UID), {
    walletBalance: 125,
    totalSpent: 175,
    updatedAt: tOrder2,
  });
  bWallet.set(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_dia_rej"), {
    userId: ALICE_UID,
    type: "DIAMOND_TOPUP",
    method: "WALLET",
    amount: 175,
    title: "Weekly Special 240+30 (UID: 1122334455)",
    referenceId: "ord_rej_1",
    createdAt: tOrder2,
  });
  bWallet.set(aliceDb.collection("diamond_orders").doc("ord_rej_1"), {
    userId: ALICE_UID,
    userName: "Alice",
    packageId: "offer_pro_1",
    packageName: "Weekly Special 240+30",
    diamonds: 240,
    priceBdt: 175,
    ffUid: "1122334455",
    paymentMethod: "WALLET",
    status: "PENDING",
    refunded: false,
    createdAt: tOrder2,
    updatedAt: tOrder2,
  });
  bWallet.update(aliceDb.collection("app_config").doc("owner_wallet"), {
    walletBalance: 175,
    totalCollected: 175,
    lastOrderId: "ord_rej_1",
    updatedAt: tOrder2,
  });
  bWallet.set(aliceDb.collection("app_config").doc("owner_wallet").collection("transactions").doc("otx_dia_rej"), {
    type: "DIAMOND_ORDER_COLLECTED",
    method: "WALLET",
    amount: 175,
    title: "ডায়মন্ড অর্ডার: Weekly Special 240+30",
    orderId: "ord_rej_1",
    payerUserId: ALICE_UID,
    createdAt: tOrder2,
  });
  await assertSucceeds(bWallet.commit());

  // Non-admin CANNOT approve or reject orders
  await assertFails(
    aliceDb.collection("diamond_orders").doc("ord_rej_1").update({
      status: "APPROVED",
      updatedAt: pastDate(2000),
    })
  );

  // Admin rejects WALLET order and atomically refunds Alice
  const tReject = pastDate(1000);
  const rejectBatch = adminDb.batch();
  rejectBatch.update(adminDb.collection("diamond_orders").doc("ord_rej_1"), {
    status: "REJECTED",
    adminNote: "Invalid UID",
    refunded: true,
    updatedAt: tReject,
  });
  rejectBatch.update(adminDb.collection("users").doc(ALICE_UID), {
    walletBalance: 300,
    updatedAt: tReject,
  });
  rejectBatch.set(adminDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_dia_rej_ref"), {
    userId: ALICE_UID,
    type: "DIAMOND_REFUND",
    method: "WALLET",
    amount: 175,
    title: "অর্ডার বাতিল — টাকা ফেরত",
    referenceId: "ord_rej_1",
    createdAt: tReject,
  });
  await assertSucceeds(rejectBatch.commit());
});

test("Strict Admin Access Control: legacy /admins locked; Super Admin exclusively manages Admin 1-3 & role cannot self-escalate", async () => {
  const superAdminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const aliceUnverifiedDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: false }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const t0 = pastDate(6000);

  // Ordinary users cannot read/write normal_admins or legacy admins or list users
  await assertFails(aliceDb.collection("admins").get());
  await assertFails(aliceDb.collection("normal_admins").get());
  await assertFails(aliceDb.collection("users").get());
  await assertFails(
    superAdminDb.collection("admins").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      role: "ADMIN",
      promotedBy: ADMIN_UID,
      createdAt: t0,
    })
  );

  // Super Admin assigns Alice to Normal Admin Slot 2
  await assertSucceeds(
    superAdminDb.collection("normal_admins").doc("admin_2").set({
      slotId: "admin_2",
      slotNumber: 2,
      displayName: "Alice Slot 2",
      email: "alice@example.com",
      passwordHash: "salt0002:9f86d081884c7d659a2feaa0c55ad015",
      role: "NORMAL_ADMIN",
      active: true,
      createdBy: ADMIN_UID,
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // Unverified email is still blocked even if email matches admin_2
  await assertFails(aliceUnverifiedDb.collection("normal_admins").doc("admin_2").get());

  // Verified Alice CANNOT read users, modify slot 2, escalate to SUPER_ADMIN, or manage Bob
  await assertFails(aliceDb.collection("users").get());
  await assertFails(aliceDb.collection("normal_admins").get());
  await assertFails(
    aliceDb.collection("normal_admins").doc("admin_3").set({
      slotId: "admin_3",
      slotNumber: 3,
      displayName: "Bob",
      email: "bob@example.com",
      passwordHash: "salt0003:9f86d081884c7d659a2feaa0c55ad015",
      role: "NORMAL_ADMIN",
      active: true,
      createdBy: ALICE_UID,
      createdAt: pastDate(3000),
      updatedAt: pastDate(3000),
    })
  );

  // Super Admin deletes Alice's slot -> Alice immediately loses slot read & match create permission
  await assertSucceeds(superAdminDb.collection("normal_admins").doc("admin_2").delete());
  await assertFails(aliceDb.collection("normal_admins").doc("admin_2").get());
});

test("Super Admin Ownership Transfer: only active Super Admin can transfer role in their place, stepping down immediately", async () => {
  const rafiDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      accountCompleted: true,
      banned: false,
      walletBalance: 0,
      totalDeposited: 0,
      totalSpent: 0,
      createdAt: pastDate(20000),
      updatedAt: pastDate(20000),
    });
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      email: "bob@example.com",
      accountCompleted: true,
      banned: true,
      walletBalance: 0,
      totalDeposited: 0,
      totalSpent: 0,
      createdAt: pastDate(20000),
      updatedAt: pastDate(20000),
    });
    await db.collection("normal_admins").doc("admin_1").set({
      slotId: "admin_1",
      slotNumber: 1,
      displayName: "Alice",
      email: "alice@example.com",
      passwordHash: "salt0001:9f86d081884c7d659a2feaa0c55ad015",
      role: "NORMAL_ADMIN",
      active: true,
      createdBy: ADMIN_UID,
      createdAt: pastDate(15000),
      updatedAt: pastDate(15000),
    });
  });

  // Normal Admin Alice cannot seize Super Admin ownership
  await assertFails(
    aliceDb.collection("app_config").doc("super_admin").set({
      superAdminUid: ALICE_UID,
      superAdminEmail: "alice@example.com",
      superAdminName: "Alice",
      transferredByUid: ALICE_UID,
      transferredByEmail: "alice@example.com",
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    })
  );

  // Super Admin cannot transfer to a banned user (Bob) or self
  await assertFails(
    rafiDb.collection("app_config").doc("super_admin").set({
      superAdminUid: BOB_UID,
      superAdminEmail: "bob@example.com",
      superAdminName: "Bob",
      transferredByUid: ADMIN_UID,
      transferredByEmail: ADMIN_EMAIL,
      createdAt: pastDate(4500),
      updatedAt: pastDate(4500),
    })
  );
  await assertFails(
    rafiDb.collection("app_config").doc("super_admin").set({
      superAdminUid: ADMIN_UID,
      superAdminEmail: ADMIN_EMAIL,
      superAdminName: "Rafi",
      transferredByUid: ADMIN_UID,
      transferredByEmail: ADMIN_EMAIL,
      createdAt: pastDate(4500),
      updatedAt: pastDate(4500),
    })
  );

  // Rafi transfers Super Admin to Alice in a single batch and completely steps down
  const tTransfer1 = pastDate(4000);
  const transferBatch = rafiDb.batch();
  transferBatch.set(rafiDb.collection("app_config").doc("super_admin"), {
    superAdminUid: ALICE_UID,
    superAdminEmail: "alice@example.com",
    superAdminName: "Alice",
    transferredByUid: ADMIN_UID,
    transferredByEmail: ADMIN_EMAIL,
    createdAt: tTransfer1,
    updatedAt: tTransfer1,
  });
  transferBatch.delete(rafiDb.collection("normal_admins").doc("admin_1"));
  await assertSucceeds(transferBatch.commit());

  // Rafi is NO LONGER Super Admin; cannot manage normal_admins, users, or delete super_admin doc
  await assertFails(rafiDb.collection("normal_admins").get());
  await assertFails(rafiDb.collection("users").get());
  await assertFails(rafiDb.collection("app_config").doc("super_admin").delete());
  await assertFails(
    rafiDb.collection("app_config").doc("super_admin").update({
      superAdminUid: ADMIN_UID,
      superAdminEmail: ADMIN_EMAIL,
      superAdminName: "Rafi",
      transferredByUid: ADMIN_UID,
      transferredByEmail: ADMIN_EMAIL,
      updatedAt: pastDate(3000),
    })
  );

  // Alice IS NOW the active Super Admin: can manage normal_admins, unban Bob, and transfer onward to Bob
  await assertSucceeds(aliceDb.collection("normal_admins").get());
  await assertSucceeds(aliceDb.collection("users").doc(BOB_UID).update({
    banned: false,
    banReason: "",
    updatedAt: pastDate(2500),
  }));

  const tTransfer2 = pastDate(1500);
  const onwardBatch = aliceDb.batch();
  onwardBatch.update(aliceDb.collection("app_config").doc("super_admin"), {
    superAdminUid: BOB_UID,
    superAdminEmail: "bob@example.com",
    superAdminName: "Bob",
    transferredByUid: ALICE_UID,
    transferredByEmail: "alice@example.com",
    updatedAt: tTransfer2,
  });
  await assertSucceeds(onwardBatch.commit());

  // Bob is now Super Admin; Alice cannot read users or normal_admins anymore
  await assertSucceeds(bobDb.collection("normal_admins").get());
  await assertFails(aliceDb.collection("normal_admins").get());
  await assertFails(bobDb.collection("app_config").doc("super_admin").delete());
});

test("1-Registration-Per-Device Lock & Cross-Device Login: allows existing account login on another device, blocks 2nd registration on same device", async () => {
  const superAdminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const carolDb = testEnv.authenticatedContext("carol", { email: "carol@example.com", email_verified: true }).firestore();
  const t0 = pastDate(8000);

  // Super Admin sets settings with Telegram channel URL
  await assertSucceeds(
    superAdminDb.collection("app_config").doc("settings").set({
      bkashNumber: "01711000111",
      nagadNumber: "01811000222",
      announcementText: "স্বাগতম",
      antiCheatLockEnabled: true,
      referralBonusAmount: 20,
      telegramChannelUrl: "https://t.me/rtytourbd_official",
      updatedAt: t0,
    })
  );

  // Alice creates initial incomplete profile on DEV-UNIQUE01, then completes registration atomically locking DEV-UNIQUE01
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      accountCompleted: false,
      deviceHash: "DEV-UNIQUE01",
      securityStatus: "CLEAN",
      walletBalance: 0,
      totalDeposited: 0,
      totalSpent: 0,
      createdAt: t0,
      updatedAt: t0,
    })
  );
  const aliceRegBatch = aliceDb.batch();
  aliceRegBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    displayName: "Alice",
    email: "alice@example.com",
    ffIgn: "RTY_Alice",
    ffUid: "1122334455",
    phone: "01711000111",
    accountCompleted: true,
    deviceHash: "DEV-UNIQUE01",
    registeredDeviceHash: "DEV-UNIQUE01",
    updatedAt: pastDate(7500),
  });
  aliceRegBatch.set(aliceDb.collection("device_locks").doc("DEV-UNIQUE01"), {
    deviceHash: "DEV-UNIQUE01",
    boundUserId: ALICE_UID,
    boundEmail: "alice@example.com",
    boundName: "Alice",
    locked: true,
    createdAt: pastDate(7500),
    updatedAt: pastDate(7500),
  });
  await assertSucceeds(aliceRegBatch.commit());

  // Bob registers on his own device DEV-BOB002
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      email: "bob@example.com",
      accountCompleted: false,
      deviceHash: "DEV-BOB002",
      securityStatus: "CLEAN",
      walletBalance: 0,
      totalDeposited: 0,
      totalSpent: 0,
      createdAt: pastDate(7000),
      updatedAt: pastDate(7000),
    })
  );
  const bobRegBatch = bobDb.batch();
  bobRegBatch.update(bobDb.collection("users").doc(BOB_UID), {
    displayName: "Bob",
    email: "bob@example.com",
    ffIgn: "RTY_Bob",
    ffUid: "2233445566",
    phone: "01811000222",
    accountCompleted: true,
    deviceHash: "DEV-BOB002",
    registeredDeviceHash: "DEV-BOB002",
    updatedAt: pastDate(6500),
  });
  bobRegBatch.set(bobDb.collection("device_locks").doc("DEV-BOB002"), {
    deviceHash: "DEV-BOB002",
    boundUserId: BOB_UID,
    boundEmail: "bob@example.com",
    boundName: "Bob",
    locked: true,
    createdAt: pastDate(6500),
    updatedAt: pastDate(6500),
  });
  await assertSucceeds(bobRegBatch.commit());

  // Cross-device login: Alice (already registered on DEV-UNIQUE01) CAN log in on Bob's device DEV-BOB002!
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      deviceHash: "DEV-BOB002",
      securityStatus: "CLEAN",
      updatedAt: pastDate(5000),
    })
  );
  // Alice CANNOT overwrite Bob's device_locks/DEV-BOB002
  await assertFails(
    aliceDb.collection("device_locks").doc("DEV-BOB002").set({
      deviceHash: "DEV-BOB002",
      boundUserId: ALICE_UID,
      boundEmail: "alice@example.com",
      boundName: "Alice",
      locked: true,
      createdAt: pastDate(4500),
      updatedAt: pastDate(4500),
    })
  );

  // Carol (brand new uncompleted user) CANNOT register a 2nd account on Alice's device DEV-UNIQUE01!
  await assertSucceeds(
    carolDb.collection("users").doc("carol").set({
      userId: "carol",
      displayName: "Carol",
      email: "carol@example.com",
      accountCompleted: false,
      deviceHash: "DEV-UNIQUE01",
      securityStatus: "CLEAN",
      walletBalance: 0,
      totalDeposited: 0,
      totalSpent: 0,
      createdAt: pastDate(4000),
      updatedAt: pastDate(4000),
    })
  );
  await assertFails(
    carolDb.collection("users").doc("carol").update({
      accountCompleted: true,
      deviceHash: "DEV-UNIQUE01",
      registeredDeviceHash: "DEV-UNIQUE01",
      ffIgn: "RTY_Carol",
      ffUid: "3344556677",
      phone: "01911000333",
      updatedAt: pastDate(3500),
    })
  );
  await assertFails(
    carolDb.collection("device_locks").doc("DEV-UNIQUE01").set({
      deviceHash: "DEV-UNIQUE01",
      boundUserId: "carol",
      boundEmail: "carol@example.com",
      boundName: "Carol",
      locked: true,
      createdAt: pastDate(3500),
      updatedAt: pastDate(3500),
    })
  );
  await assertFails(carolDb.collection("device_locks").get());
  await assertSucceeds(carolDb.collection("device_locks").doc("DEV-UNIQUE01").get());

  // Alice CANNOT self-delete her own device lock to register a 2nd time on DEV-UNIQUE01
  await assertFails(aliceDb.collection("device_locks").doc("DEV-UNIQUE01").delete());

  // Only Super Admin can unbind/delete a device lock
  await assertSucceeds(superAdminDb.collection("device_locks").doc("DEV-UNIQUE01").delete());
});
