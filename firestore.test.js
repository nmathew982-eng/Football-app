const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_organiser";
const BOB_UID = "bob_fan";
const CAROL_UID = "carol_volunteer";
const VENUE_UID = "venue_owner";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const pastTs = (offsetMs = 5000) => new Date(Date.now() - offsetMs);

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

test("Unauthenticated users are denied access to profiles, events, and RSVPs", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("events").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauth.collection("events").doc("ev1").collection("rsvps").doc("r1").get());
});

test("User profile PII is strictly isolated to owner and blocks ADMIN self-escalation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastTs();

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Aarav Nair",
      phone: "+919820112233",
      city: "Mumbai",
      supportedTeam: "Arsenal",
      role: "ORGANISER",
      consentAccepted: true,
      matchesAttended: 12,
      clubsJoined: 2,
      streakCount: 4,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user read & write denied
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").doc(ALICE_UID).update({ displayName: "Hijack", updatedAt: pastTs(1000) }));

  // Cannot self-assign ADMIN role
  await assertFails(alice.collection("users").doc(ALICE_UID).update({ role: "ADMIN", updatedAt: pastTs(1000) }));

  // Cannot inject future timestamp
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      displayName: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Screening events enforce aligned list queries and reject ID field pollution", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastTs();

  await assertSucceeds(
    alice.collection("events").doc("ev_derby").set({
      ownerId: ALICE_UID,
      clubId: "club_1",
      clubName: "Bandra Gooners",
      city: "Mumbai",
      supportedTeam: "Arsenal",
      matchTitle: "Arsenal vs Spurs",
      homeTeam: "Arsenal",
      awayTeam: "Spurs",
      homeScore: 0,
      awayScore: 0,
      kickoffLabel: "Sun, 27 Dec · 19:30",
      doorsOpenLabel: "Sun, 27 Dec · 18:30",
      rsvpDeadlineLabel: "Sun, 27 Dec · 17:00",
      venueName: "Pitchside Taproom",
      mapLink: "https://maps.google.com/?q=Bandra",
      capacity: 60,
      minHeadcount: 30,
      feeInr: 450,
      inclusions: "1 craft beverage + matchday quiz",
      refundPolicy: "Full refund if cancelled before doors open",
      state: "OPEN",
      visibility: "PUBLIC",
      potmOpen: false,
      kickoffLocked: false,
      seatsTaken: 28,
      totalCollected: 12600,
      totalCheckedIn: 0,
      staffUids: [ALICE_UID, CAROL_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject document body with `id` key (@DocumentId parity)
  await assertFails(
    alice.collection("events").doc("ev_bad").set({
      id: "ev_bad",
      ownerId: ALICE_UID,
      clubId: "club_1",
      clubName: "Bandra Gooners",
      city: "Mumbai",
      supportedTeam: "Arsenal",
      matchTitle: "Bad Event",
      homeTeam: "Arsenal",
      awayTeam: "Spurs",
      kickoffLabel: "Sun",
      doorsOpenLabel: "Sun",
      venueName: "Taproom",
      capacity: 40,
      minHeadcount: 20,
      feeInr: 300,
      state: "OPEN",
      visibility: "PUBLIC",
      potmOpen: false,
      kickoffLocked: false,
      seatsTaken: 0,
      totalCollected: 0,
      totalCheckedIn: 0,
      staffUids: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Public query succeeds; unfiltered query fails
  await assertSucceeds(bob.collection("events").where("visibility", "==", "PUBLIC").get());
  await assertFails(bob.collection("events").get());
});

test("RSVP phone/payment PII is isolated to attendee, organiser, and assigned staff", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const carol = testEnv.authenticatedContext(CAROL_UID).firestore();
  const stranger = testEnv.authenticatedContext("stranger_999").firestore();
  const now = pastTs();

  await assertSucceeds(
    bob.collection("events").doc("ev_derby").collection("rsvps").doc("rsvp_bob").set({
      userId: BOB_UID,
      eventId: "ev_derby",
      eventOwnerId: ALICE_UID,
      staffUids: [ALICE_UID, CAROL_UID],
      userName: "Rohan Mehta",
      userPhone: "+919811223344",
      seatCount: 3,
      checkedInCount: 0,
      paymentMethod: "UPI_MANUAL",
      paymentStatus: "PENDING",
      amountPaid: 1350,
      receiptCode: "MR-8842",
      passCode: "PASS-DERBY-301",
      walkInFlag: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Fan reads own RSVP
  await assertSucceeds(bob.collection("events").doc("ev_derby").collection("rsvps").where("userId", "==", BOB_UID).get());
  // Organiser reads event RSVPs
  await assertSucceeds(alice.collection("events").doc("ev_derby").collection("rsvps").where("eventOwnerId", "==", ALICE_UID).get());
  // Volunteer staff checks in guest
  await assertSucceeds(
    carol.collection("events").doc("ev_derby").collection("rsvps").doc("rsvp_bob").update({
      checkedInCount: 2,
      updatedAt: pastTs(1000),
    })
  );

  // Stranger cannot read or list RSVPs
  await assertFails(stranger.collection("events").doc("ev_derby").collection("rsvps").doc("rsvp_bob").get());
  await assertFails(stranger.collection("events").doc("ev_derby").collection("rsvps").get());

  // Cannot check in more seats than RSVP seatCount
  await assertFails(
    carol.collection("events").doc("ev_derby").collection("rsvps").doc("rsvp_bob").update({
      checkedInCount: 4,
      updatedAt: pastTs(500),
    })
  );
});

test("Booking requests visible only to clubOwner and venueOwner", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const venue = testEnv.authenticatedContext(VENUE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastTs();

  await assertSucceeds(
    alice.collection("booking_requests").doc("bk_1").set({
      clubOwnerId: ALICE_UID,
      venueOwnerId: VENUE_UID,
      clubId: "club_1",
      clubName: "Bandra Gooners",
      venueId: "venue_1",
      venueName: "Pitchside Taproom",
      eventDateLabel: "Sun, 27 Dec",
      expectedHeadcount: 55,
      note: "Need 4K projector + lapel mic",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(venue.collection("booking_requests").doc("bk_1").update({ status: "ACCEPTED", updatedAt: pastTs(1000) }));
  await assertFails(bob.collection("booking_requests").doc("bk_1").get());
});
