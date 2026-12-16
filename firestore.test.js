const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";
const CHARLIE_UID = "charlie_uid_003";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const pastDate = (offsetMs = 2000) => new Date(Date.now() - offsetMs);
const futureDate = () => new Date(Date.now() + 60_000);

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

// -----------------------------------------------------------------------------
// 1. /users/{userId} — Strict Self-Only Privacy Isolation
// -----------------------------------------------------------------------------

test("Unauthenticated users cannot access any KANGEN collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("invites").doc("KGN48X").get());
  await assertFails(unauthDb.collection("couples").get());
});

test("User profile: owner creates/updates own profile; cross-user read and list fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice Pratama",
      nickname: "Alice",
      cityLabel: "Jakarta",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Cross-user get and collection list MUST fail
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());

  // Partial update preserving createdAt + solo Time Together milestones succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      nickname: "Alya",
      partnerDraftName: "Raka",
      soloSharingEnabled: true,
      relationshipStartEpochMs: 1704067200000,
      nextMeetEpochMs: 1800000000000,
      nextMeetLabel: "Ketemu di Jogja",
      updatedAt: pastDate(1000),
    })
  );

  // Personal notes subcollection (before pairing): owner create/list/delete succeeds, cross-user fails
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("personalNotes").doc("pnote_1").set({
      senderUid: ALICE_UID,
      senderName: "Alya",
      noteType: "love_note",
      body: "Siap-siap ketemu minggu depan!",
      moodTag: "Semangat",
      createdAt: pastDate(900),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("personalNotes").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("personalNotes").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("personalNotes").doc("pnote_1").delete()
  );

  // Tampered future timestamp or ghost field fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      nickname: "Future",
      updatedAt: futureDate(),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
});

// -----------------------------------------------------------------------------
// 2. /invites/{inviteCode} — Two-Way Consent Pairing Flow & Atomic Approval
// -----------------------------------------------------------------------------

test("Pairing flow: open invite -> partner request -> atomic creator approval succeeds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = pastDate(5000);

  // Seed user docs
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      nickname: "Alice",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice creates invite
  await assertSucceeds(
    aliceDb.collection("invites").doc("KGN74M").set({
      creatorUid: ALICE_UID,
      creatorName: "Alice",
      status: "open",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Self-pairing MUST fail
  await assertFails(
    aliceDb.collection("invites").doc("KGN74M").update({
      partnerUid: ALICE_UID,
      partnerName: "Alice",
      status: "awaiting_approval",
      updatedAt: pastDate(2000),
    })
  );

  // Unfiltered list on invites MUST fail
  await assertFails(charlieDb.collection("invites").get());

  // Bob looks up exact open code and submits pairing request
  await assertSucceeds(bobDb.collection("invites").doc("KGN74M").get());
  await assertSucceeds(
    bobDb.collection("invites").doc("KGN74M").update({
      partnerUid: BOB_UID,
      partnerName: "Bob",
      status: "awaiting_approval",
      updatedAt: pastDate(2000),
    })
  );

  // Bob's filtered query for his own pending invites succeeds
  await assertSucceeds(
    bobDb.collection("invites").where("partnerUid", "==", BOB_UID).get()
  );

  // Charlie cannot read awaiting_approval invite between Alice & Bob
  await assertFails(charlieDb.collection("invites").doc("KGN74M").get());

  // Non-atomic approval without creating couple MUST fail (existsAfter guard)
  await assertFails(
    aliceDb.collection("invites").doc("KGN74M").update({
      status: "accepted",
      coupleId: "couple_missing",
      updatedAt: pastDate(1000),
    })
  );

  // Atomic batch approval creates couple + both paused presence stubs + accepts invite
  const coupleId = "couple_ab_001";
  const now = pastDate(1000);
  const batch = aliceDb.batch();
  const coupleRef = aliceDb.collection("couples").doc(coupleId);
  batch.set(coupleRef, {
    memberUids: [ALICE_UID, BOB_UID],
    memberNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
    status: "active",
    createdAt: now,
    updatedAt: now,
  });
  batch.set(coupleRef.collection("presence").doc(ALICE_UID), {
    uid: ALICE_UID,
    memberUids: [ALICE_UID, BOB_UID],
    displayName: "Alice",
    sharingEnabled: false,
    createdAt: now,
    updatedAt: now,
  });
  batch.set(coupleRef.collection("presence").doc(BOB_UID), {
    uid: BOB_UID,
    memberUids: [ALICE_UID, BOB_UID],
    displayName: "Bob",
    sharingEnabled: false,
    createdAt: now,
    updatedAt: now,
  });
  batch.update(aliceDb.collection("invites").doc("KGN74M"), {
    status: "accepted",
    coupleId: coupleId,
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());

  // Terminal state lock: accepted invite cannot be mutated again
  await assertFails(
    aliceDb.collection("invites").doc("KGN74M").update({
      status: "cancelled",
      updatedAt: pastDate(500),
    })
  );
});

// -----------------------------------------------------------------------------
// 3. /couples/{coupleId}/presence & Privacy-by-Architecture Coordinate Guard
// -----------------------------------------------------------------------------

test("Presence: coordinates forbidden when sharingEnabled is false; partner cannot spoof", async () => {
  const coupleId = "couple_live_01";
  const ts = pastDate(10000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("couples").doc(coupleId).set({
      memberUids: [ALICE_UID, BOB_UID],
      memberNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      status: "active",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("couples").doc(coupleId).collection("presence").doc(ALICE_UID).set({
      uid: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      displayName: "Alice",
      sharingEnabled: false,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  // Privacy invariant: writing coordinates while sharingEnabled == false MUST FAIL
  await assertFails(
    aliceDb.collection("couples").doc(coupleId).collection("presence").doc(ALICE_UID).update({
      sharingEnabled: false,
      latitude: -6.2088,
      longitude: 106.8456,
      accuracyMeters: 15.0,
      updatedAt: pastDate(2000),
    })
  );

  // Enabling sharing with valid coordinates succeeds
  await assertSucceeds(
    aliceDb.collection("couples").doc(coupleId).collection("presence").doc(ALICE_UID).update({
      sharingEnabled: true,
      latitude: -6.2088,
      longitude: 106.8456,
      accuracyMeters: 12.5,
      locationUpdatedAt: pastDate(1500),
      updatedAt: pastDate(1500),
    })
  );

  // Partner Bob can observe presence with aligned memberUids filter
  await assertSucceeds(
    bobDb.collection("couples").doc(coupleId).collection("presence")
      .where("memberUids", "array-contains", BOB_UID).get()
  );

  // Partner Bob CANNOT overwrite Alice's presence
  await assertFails(
    bobDb.collection("couples").doc(coupleId).collection("presence").doc(ALICE_UID).update({
      sharingEnabled: false,
      updatedAt: pastDate(1000),
    })
  );

  // Outsider Charlie CANNOT read couple or presence
  await assertFails(charlieDb.collection("couples").doc(coupleId).get());
  await assertFails(
    charlieDb.collection("couples").doc(coupleId).collection("presence").doc(ALICE_UID).get()
  );
  await assertFails(charlieDb.collection("couples").get());
});

// -----------------------------------------------------------------------------
// 4. /couples/{coupleId}/notes & Time Together / Disconnect Terminal Guard
// -----------------------------------------------------------------------------

test("Notes & Time Together: members exchange Love Notes / I'm Safe; disconnect locks couple", async () => {
  const coupleId = "couple_notes_01";
  const ts = pastDate(10000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("couples").doc(coupleId).set({
      memberUids: [ALICE_UID, BOB_UID],
      memberNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      status: "active",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  // Alice sends Love Note (no @DocumentId id key!)
  await assertSucceeds(
    aliceDb.collection("couples").doc(coupleId).collection("notes").doc("note_1").set({
      memberUids: [ALICE_UID, BOB_UID],
      senderUid: ALICE_UID,
      senderName: "Alice",
      noteType: "love_note",
      body: "Jangan lupa makan malam ya, aku kangen.",
      moodTag: "Rindu",
      readByPartner: false,
      createdAt: pastDate(2000),
    })
  );

  // Bob queries couple notes with aligned filter & marks read
  await assertSucceeds(
    bobDb.collection("couples").doc(coupleId).collection("notes")
      .where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("couples").doc(coupleId).collection("notes").doc("note_1").update({
      readByPartner: true,
    })
  );

  // Bob cannot edit Alice's note body or delete Alice's note
  await assertFails(
    bobDb.collection("couples").doc(coupleId).collection("notes").doc("note_1").update({
      body: "Edited by Bob",
    })
  );
  await assertFails(
    bobDb.collection("couples").doc(coupleId).collection("notes").doc("note_1").delete()
  );

  // Outsider Charlie cannot read or write notes
  await assertFails(
    charlieDb.collection("couples").doc(coupleId).collection("notes").doc("note_1").get()
  );

  // Update Time Together milestones
  await assertSucceeds(
    aliceDb.collection("couples").doc(coupleId).update({
      relationshipStartEpochMs: 1704067200000,
      nextMeetEpochMs: 1800000000000,
      nextMeetLabel: "Ketemu di Bandung",
      updatedAt: pastDate(1000),
    })
  );

  // Disconnect couple (terminal)
  await assertSucceeds(
    bobDb.collection("couples").doc(coupleId).update({
      status: "disconnected",
      updatedAt: pastDate(500),
    })
  );

  // After disconnect, neither partner can reactivate or post new notes
  await assertFails(
    aliceDb.collection("couples").doc(coupleId).update({
      status: "active",
      updatedAt: pastDate(200),
    })
  );
  await assertFails(
    aliceDb.collection("couples").doc(coupleId).collection("notes").doc("note_2").set({
      memberUids: [ALICE_UID, BOB_UID],
      senderUid: ALICE_UID,
      senderName: "Alice",
      noteType: "safe_checkin",
      body: "Sudah sampai.",
      readByPartner: false,
      createdAt: pastDate(100),
    })
  );
});

// -----------------------------------------------------------------------------
// 5. Our Places, Arrival Zones, Live Status & Poke Isolation
// -----------------------------------------------------------------------------

test("Our Places & Arrival Zones: solo and couple places enforce ownership and membership", async () => {
  const coupleId = "couple_places_01";
  const ts = pastDate(10000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("couples").doc(coupleId).set({
      memberUids: [ALICE_UID, BOB_UID],
      memberNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      status: "active",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("couples").doc(coupleId).collection("presence").doc(ALICE_UID).set({
      uid: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      displayName: "Alice",
      sharingEnabled: false,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  // Solo personalPlace create/update/list/delete succeeds for owner, fails for outsider
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("personalPlaces").doc("place_solo_1").set({
      createdByUid: ALICE_UID,
      createdByName: "Alice",
      title: "Kopi Pertama Kita",
      category: "first_met",
      note: "Hujan sore pertama kali ngobrol",
      latitude: -6.9175,
      longitude: 107.6191,
      radiusMeters: 250.0,
      arrivalAlertEnabled: false,
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("personalPlaces").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("personalPlaces").doc("place_solo_1").update({
      arrivalAlertEnabled: true,
      updatedAt: pastDate(1000),
    })
  );

  // Couple shared Arrival Zone create/list/toggle succeeds for members, fails for outsider
  await assertSucceeds(
    aliceDb.collection("couples").doc(coupleId).collection("places").doc("zone_home").set({
      memberUids: [ALICE_UID, BOB_UID],
      createdByUid: ALICE_UID,
      createdByName: "Alice",
      title: "Rumah Bandung",
      category: "arrival_zone",
      note: "Kabari otomatis saat sampai rumah",
      latitude: -6.9147,
      longitude: 107.6098,
      radiusMeters: 300.0,
      arrivalAlertEnabled: true,
      createdAt: pastDate(1500),
      updatedAt: pastDate(1500),
    })
  );
  await assertSucceeds(
    bobDb.collection("couples").doc(coupleId).collection("places")
      .where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("couples").doc(coupleId).collection("places").doc("zone_home").update({
      arrivalAlertEnabled: false,
      updatedAt: pastDate(900),
    })
  );
  await assertFails(
    charlieDb.collection("couples").doc(coupleId).collection("places").doc("zone_home").get()
  );

  // Presence live status, timezone, and poke update succeeds for self
  await assertSucceeds(
    aliceDb.collection("couples").doc(coupleId).collection("presence").doc(ALICE_UID).update({
      statusText: "Lagi kangen",
      timeZoneId: "Asia/Jakarta",
      lastPokeText: "Kangen nih!",
      lastPokeAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
});

// -----------------------------------------------------------------------------
// 6. Polaroid Photos, Note Reactions/Pins, Bucket List & Daily Question Guards
// -----------------------------------------------------------------------------

test("Notes reactions/pins, Bucket List, and Daily Question enforce zero-trust isolation", async () => {
  const coupleId = "couple_extra_01";
  const ts = pastDate(10000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("couples").doc(coupleId).set({
      memberUids: [ALICE_UID, BOB_UID],
      memberNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      status: "active",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  // 1. Couple note with Polaroid photo + pin + reactions
  await assertSucceeds(
    aliceDb.collection("couples").doc(coupleId).collection("notes").doc("photo_note_1").set({
      memberUids: [ALICE_UID, BOB_UID],
      senderUid: ALICE_UID,
      senderName: "Alice",
      noteType: "love_note",
      body: "Senja di kota hari ini.",
      photoData: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
      pinned: false,
      reactions: {},
      readByPartner: false,
      createdAt: pastDate(2000),
    })
  );
  await assertSucceeds(
    bobDb.collection("couples").doc(coupleId).collection("notes").doc("photo_note_1").update({
      pinned: true,
      reactions: { [BOB_UID]: "heart" },
    })
  );
  await assertFails(
    charlieDb.collection("couples").doc(coupleId).collection("notes").doc("photo_note_1").update({
      pinned: false,
    })
  );

  // 2. Bucket List (solo & couple)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bucketItems").doc("b_solo_1").set({
      createdByUid: ALICE_UID,
      createdByName: "Alice",
      title: "Makan ramen bareng",
      category: "makan",
      completed: false,
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("bucketItems").get()
  );

  await assertSucceeds(
    aliceDb.collection("couples").doc(coupleId).collection("bucketItems").doc("b_couple_1").set({
      memberUids: [ALICE_UID, BOB_UID],
      createdByUid: ALICE_UID,
      createdByName: "Alice",
      title: "Roadtrip ke Lembang",
      category: "wisata",
      completed: false,
      createdAt: pastDate(1500),
      updatedAt: pastDate(1500),
    })
  );
  await assertSucceeds(
    bobDb.collection("couples").doc(coupleId).collection("bucketItems").doc("b_couple_1").update({
      completed: true,
      updatedAt: pastDate(900),
    })
  );
  await assertFails(
    charlieDb.collection("couples").doc(coupleId).collection("bucketItems").doc("b_couple_1").get()
  );

  // 3. Daily Question: Alice answers, Bob adds his answer, Bob CANNOT overwrite Alice's answer
  const dayKey = "2026-12-14";
  await assertSucceeds(
    aliceDb.collection("couples").doc(coupleId).collection("dailyQuestions").doc(dayKey).set({
      memberUids: [ALICE_UID, BOB_UID],
      dayKey,
      promptText: "Hal kecil apa yang bikin kamu senyum hari ini?",
      answers: { [ALICE_UID]: "Kopi hangat pagi tadi sambil lihat foto kita." },
      createdAt: pastDate(1500),
      updatedAt: pastDate(1500),
    })
  );
  await assertSucceeds(
    bobDb.collection("couples").doc(coupleId).collection("dailyQuestions").doc(dayKey).update({
      answers: {
        [ALICE_UID]: "Kopi hangat pagi tadi sambil lihat foto kita.",
        [BOB_UID]: "Suara kamu pas telepon tadi siang.",
      },
      updatedAt: pastDate(800),
    })
  );
  // Bob trying to tamper with Alice's answer MUST FAIL
  await assertFails(
    bobDb.collection("couples").doc(coupleId).collection("dailyQuestions").doc(dayKey).update({
      answers: {
        [ALICE_UID]: "Tampered by Bob",
        [BOB_UID]: "Suara kamu pas telepon tadi siang.",
      },
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    charlieDb.collection("couples").doc(coupleId).collection("dailyQuestions").doc(dayKey).get()
  );
});


