const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_alice";
const COACH_UID = "coach_bob";
const SOCIAL_UID = "social_carol";
const OUTSIDER_UID = "outsider_eve";
const CLUB_ID = "club_atletico_01";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const OWNER_PERMS = {
  manage_squad: true,
  manage_calendar: true,
  manage_callups: true,
  manage_communications: true,
  manage_sponsors: true,
  manage_social: true,
  manage_finances: true,
  view_stats: true,
  view_audit: true,
  manage_members: true,
};

const COACH_PERMS = {
  manage_squad: true,
  manage_calendar: true,
  manage_callups: true,
  manage_communications: false,
  manage_sponsors: false,
  manage_social: false,
  manage_finances: false,
  view_stats: true,
  view_audit: false,
  manage_members: false,
};

const SOCIAL_PERMS = {
  manage_squad: false,
  manage_calendar: false,
  manage_callups: false,
  manage_communications: true,
  manage_sponsors: true,
  manage_social: true,
  manage_finances: false,
  view_stats: false,
  view_audit: false,
  manage_members: false,
};

function nowMinus(ms = 1000) {
  return new Date(Date.now() - ms);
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

async function seedClubWithOwner() {
  const ownerDb = testEnv
    .authenticatedContext(OWNER_UID, {
      email: "owner@club.it",
      email_verified: true,
    })
    .firestore();
  const ts = nowMinus(5000);
  const batch = ownerDb.batch();

  batch.set(ownerDb.collection("clubs").doc(CLUB_ID), {
    ownerId: OWNER_UID,
    name: "ASD Atletico Milano",
    city: "Milano",
    stadium: "Campo Arena",
    seasonName: "2026/2027",
    accentColorId: "emerald",
    memberUids: [OWNER_UID],
    createdAt: ts,
    updatedAt: ts,
  });

  batch.set(
    ownerDb.collection("clubs").doc(CLUB_ID).collection("members").doc(OWNER_UID),
    {
      userId: OWNER_UID,
      clubId: CLUB_ID,
      displayName: "Alice Rossi",
      email: "owner@club.it",
      role: "OWNER",
      permissions: OWNER_PERMS,
      memberUids: [OWNER_UID],
      createdAt: ts,
      updatedAt: ts,
    }
  );

  batch.set(
    ownerDb
      .collection("users")
      .doc(OWNER_UID)
      .collection("memberships")
      .doc(CLUB_ID),
    {
      clubId: CLUB_ID,
      clubName: "ASD Atletico Milano",
      role: "OWNER",
      joinedAt: ts,
      updatedAt: ts,
    }
  );

  batch.set(
    ownerDb.collection("clubs").doc(CLUB_ID).collection("audit_logs").doc("log_init"),
    {
      clubId: CLUB_ID,
      actorUid: OWNER_UID,
      actorName: "Alice Rossi",
      actorRole: "OWNER",
      action: "CREATE_CLUB",
      targetType: "CLUB",
      summary: "Creata società ASD Atletico Milano",
      memberUids: [OWNER_UID],
      createdAt: ts,
    }
  );

  await assertSucceeds(batch.commit());
  return ownerDb;
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("clubs").get());
  await assertFails(unauth.collection("invites").doc("CODE1234").get());
  await assertFails(
    unauth.collection("users").doc(OWNER_UID).set({
      userId: OWNER_UID,
      displayName: "Anon",
      email: "a@b.it",
      createdAt: nowMinus(),
      updatedAt: nowMinus(),
    })
  );
});

test("User PII and memberships are strictly isolated to the owning user", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  const ts = nowMinus(2000);

  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).set({
      userId: OWNER_UID,
      displayName: "Alice Rossi",
      email: "owner@club.it",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(outsiderDb.collection("users").doc(OWNER_UID).get());
  await assertFails(
    outsiderDb.collection("users").doc(OWNER_UID).collection("memberships").get()
  );
});

test("Invite flow: Owner creates email-locked & link invites; Coach accepts atomically; Email spoofing fails", async () => {
  const ownerDb = await seedClubWithOwner();
  const ts = nowMinus(3000);

  // Create email-locked invite for Coach
  await assertSucceeds(
    ownerDb.collection("invites").doc("COACH123").set({
      clubId: CLUB_ID,
      clubName: "ASD Atletico Milano",
      invitedEmail: "bob@club.it",
      role: "COACH",
      permissions: COACH_PERMS,
      invitedByUid: OWNER_UID,
      invitedByName: "Alice Rossi",
      status: "PENDING",
      memberUids: [OWNER_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Unverified email spoof fails
  const spoofDb = testEnv
    .authenticatedContext(OUTSIDER_UID, {
      email: "bob@club.it",
      email_verified: false,
    })
    .firestore();
  await assertFails(spoofDb.collection("invites").doc("COACH123").get());

  // Wrong email fails
  const wrongEmailDb = testEnv
    .authenticatedContext(OUTSIDER_UID, {
      email: "eve@club.it",
      email_verified: true,
    })
    .firestore();
  await assertFails(wrongEmailDb.collection("invites").doc("COACH123").get());

  // Verified Coach reads & accepts invite atomically (and cannot escalate to OWNER!)
  const coachDb = testEnv
    .authenticatedContext(COACH_UID, {
      email: "bob@club.it",
      email_verified: true,
    })
    .firestore();
  await assertSucceeds(coachDb.collection("invites").doc("COACH123").get());

  // Role escalation attempt must fail
  const badBatch = coachDb.batch();
  badBatch.update(coachDb.collection("invites").doc("COACH123"), {
    status: "ACCEPTED",
    acceptedByUid: COACH_UID,
    updatedAt: nowMinus(500),
  });
  badBatch.set(
    coachDb.collection("clubs").doc(CLUB_ID).collection("members").doc(COACH_UID),
    {
      userId: COACH_UID,
      clubId: CLUB_ID,
      displayName: "Bob Bianchi",
      email: "bob@club.it",
      role: "OWNER",
      permissions: OWNER_PERMS,
      inviteCode: "COACH123",
      memberUids: [OWNER_UID, COACH_UID],
      createdAt: nowMinus(500),
      updatedAt: nowMinus(500),
    }
  );
  await assertFails(badBatch.commit());

  // Valid acceptance batch succeeds
  const acceptBatch = coachDb.batch();
  acceptBatch.update(coachDb.collection("invites").doc("COACH123"), {
    status: "ACCEPTED",
    acceptedByUid: COACH_UID,
    updatedAt: nowMinus(400),
  });
  acceptBatch.set(
    coachDb.collection("clubs").doc(CLUB_ID).collection("members").doc(COACH_UID),
    {
      userId: COACH_UID,
      clubId: CLUB_ID,
      displayName: "Bob Bianchi",
      email: "bob@club.it",
      role: "COACH",
      permissions: COACH_PERMS,
      inviteCode: "COACH123",
      memberUids: [OWNER_UID, COACH_UID],
      createdAt: nowMinus(400),
      updatedAt: nowMinus(400),
    }
  );
  acceptBatch.update(coachDb.collection("clubs").doc(CLUB_ID), {
    memberUids: [OWNER_UID, COACH_UID],
    updatedAt: nowMinus(400),
  });
  acceptBatch.set(
    coachDb
      .collection("users")
      .doc(COACH_UID)
      .collection("memberships")
      .doc(CLUB_ID),
    {
      clubId: CLUB_ID,
      clubName: "ASD Atletico Milano",
      role: "COACH",
      joinedAt: nowMinus(400),
      updatedAt: nowMinus(400),
    }
  );
  acceptBatch.set(
    coachDb.collection("clubs").doc(CLUB_ID).collection("audit_logs").doc("log_join"),
    {
      clubId: CLUB_ID,
      actorUid: COACH_UID,
      actorName: "Bob Bianchi",
      actorRole: "COACH",
      action: "JOIN_CLUB",
      targetType: "MEMBER",
      summary: "Bob Bianchi si è unito come Allenatore",
      memberUids: [OWNER_UID, COACH_UID],
      createdAt: nowMinus(400),
    }
  );
  await assertSucceeds(acceptBatch.commit());
});

test("RBAC enforcement: Coach manages squad/events; Social Manager cannot edit squad but manages social & notices", async () => {
  const ownerDb = await seedClubWithOwner();
  const ts = nowMinus(4000);

  // Seed Coach and Social Manager via admin/rules disabled or invite
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("clubs").doc(CLUB_ID).update({
      memberUids: [OWNER_UID, COACH_UID, SOCIAL_UID],
    });
    await db.collection("clubs").doc(CLUB_ID).collection("members").doc(COACH_UID).set({
      userId: COACH_UID,
      clubId: CLUB_ID,
      displayName: "Coach Bob",
      email: "bob@club.it",
      role: "COACH",
      permissions: COACH_PERMS,
      memberUids: [OWNER_UID, COACH_UID, SOCIAL_UID],
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("clubs").doc(CLUB_ID).collection("members").doc(SOCIAL_UID).set({
      userId: SOCIAL_UID,
      clubId: CLUB_ID,
      displayName: "Social Carol",
      email: "carol@club.it",
      role: "SOCIAL_MANAGER",
      permissions: SOCIAL_PERMS,
      memberUids: [OWNER_UID, COACH_UID, SOCIAL_UID],
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const coachDb = testEnv.authenticatedContext(COACH_UID).firestore();
  const socialDb = testEnv.authenticatedContext(SOCIAL_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();

  // Coach can add a player
  await assertSucceeds(
    coachDb.collection("clubs").doc(CLUB_ID).collection("players").doc("p_10").set({
      clubId: CLUB_ID,
      firstName: "Marco",
      lastName: "Verdi",
      jerseyNumber: 10,
      position: "FWD",
      birthDate: "12/04/1998",
      appearances: 12,
      goals: 8,
      assists: 4,
      yellowCards: 1,
      redCards: 0,
      notes: "Capitano",
      memberUids: [OWNER_UID, COACH_UID, SOCIAL_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Social Manager CANNOT add or modify players
  await assertFails(
    socialDb.collection("clubs").doc(CLUB_ID).collection("players").doc("p_11").set({
      clubId: CLUB_ID,
      firstName: "Fake",
      lastName: "Player",
      jerseyNumber: 9,
      position: "FWD",
      birthDate: "",
      appearances: 0,
      goals: 0,
      assists: 0,
      yellowCards: 0,
      redCards: 0,
      notes: "",
      memberUids: [OWNER_UID, COACH_UID, SOCIAL_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Social Manager CAN create social posts & notices
  await assertSucceeds(
    socialDb.collection("clubs").doc(CLUB_ID).collection("social_posts").doc("post_1").set({
      clubId: CLUB_ID,
      title: "Matchday Graphics",
      caption: "Oggi tutti allo stadio!",
      platform: "INSTAGRAM",
      status: "APPROVED",
      scheduledAtMillis: Date.now() + 86400000,
      assignedToUid: SOCIAL_UID,
      assignedToName: "Social Carol",
      notes: "Formato 4:5",
      memberUids: [OWNER_UID, COACH_UID, SOCIAL_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    socialDb.collection("clubs").doc(CLUB_ID).collection("communications").doc("comm_1").set({
      clubId: CLUB_ID,
      title: "Allenamento spostato",
      body: "Sessione alle 19:30",
      category: "TRAINING",
      pinned: true,
      targetRoles: [],
      authorUid: SOCIAL_UID,
      authorName: "Social Carol",
      readByUids: [SOCIAL_UID],
      memberUids: [OWNER_UID, COACH_UID, SOCIAL_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Coach can mark communication as read (even without manage_communications)
  await assertSucceeds(
    coachDb.collection("clubs").doc(CLUB_ID).collection("communications").doc("comm_1").update({
      readByUids: [SOCIAL_UID, COACH_UID],
      updatedAt: nowMinus(200),
    })
  );

  // Coach CANNOT delete communication
  await assertFails(
    coachDb.collection("clubs").doc(CLUB_ID).collection("communications").doc("comm_1").delete()
  );

  // Filtered list query succeeds for member; outsider unfiltered and filtered queries fail
  await assertSucceeds(
    coachDb
      .collection("clubs")
      .doc(CLUB_ID)
      .collection("players")
      .where("memberUids", "array-contains", COACH_UID)
      .get()
  );
  await assertFails(
    outsiderDb.collection("clubs").doc(CLUB_ID).collection("players").get()
  );
  await assertFails(
    outsiderDb
      .collection("clubs")
      .doc(CLUB_ID)
      .collection("players")
      .where("memberUids", "array-contains", COACH_UID)
      .get()
  );
  await assertFails(
    outsiderDb.collection("clubs").doc(CLUB_ID).collection("players").doc("p_10").get()
  );

  // Coach cannot invite or modify club members
  await assertFails(
    coachDb.collection("clubs").doc(CLUB_ID).collection("members").doc(SOCIAL_UID).delete()
  );

  // Shadow update & ghost field rejected
  await assertFails(
    ownerDb.collection("clubs").doc(CLUB_ID).collection("players").doc("p_10").update({
      goals: 9,
      ghostField: true,
      updatedAt: nowMinus(100),
    })
  );
});

test("Pro modules RBAC: Tactics, Finances (manage_finances), Inventory, and extended Player/Event fields", async () => {
  const ownerDb = await seedClubWithOwner();
  const ts = nowMinus(4000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("clubs").doc(CLUB_ID).update({
      memberUids: [OWNER_UID, COACH_UID, SOCIAL_UID],
    });
    await db.collection("clubs").doc(CLUB_ID).collection("members").doc(COACH_UID).set({
      userId: COACH_UID,
      clubId: CLUB_ID,
      displayName: "Coach Bob",
      email: "bob@club.it",
      role: "COACH",
      permissions: COACH_PERMS,
      memberUids: [OWNER_UID, COACH_UID, SOCIAL_UID],
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("clubs").doc(CLUB_ID).collection("members").doc(SOCIAL_UID).set({
      userId: SOCIAL_UID,
      clubId: CLUB_ID,
      displayName: "Social Carol",
      email: "carol@club.it",
      role: "SOCIAL_MANAGER",
      permissions: SOCIAL_PERMS,
      memberUids: [OWNER_UID, COACH_UID, SOCIAL_UID],
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const coachDb = testEnv.authenticatedContext(COACH_UID).firestore();
  const socialDb = testEnv.authenticatedContext(SOCIAL_UID).firestore();

  // Coach can create extended player with fitnessStatus & rating
  await assertSucceeds(
    coachDb.collection("clubs").doc(CLUB_ID).collection("players").doc("p_fit").set({
      clubId: CLUB_ID,
      firstName: "Luca",
      lastName: "Neri",
      jerseyNumber: 8,
      position: "MID",
      birthDate: "05/06/1999",
      appearances: 5,
      goals: 2,
      assists: 3,
      yellowCards: 0,
      redCards: 0,
      notes: "Regista",
      fitnessStatus: "DOUBTFUL",
      injuryNote: "Affaticamento polpaccio",
      expectedReturn: "20/05",
      preferredFoot: "Sinistro",
      rating: 82,
      memberUids: [OWNER_UID, COACH_UID, SOCIAL_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Coach can create and update TacticBoard
  await assertSucceeds(
    coachDb.collection("clubs").doc(CLUB_ID).collection("tactics").doc("tac_1").set({
      clubId: CLUB_ID,
      title: "4-3-3 Pressing Alto",
      formation: "4-3-3",
      slots: [{ slotIndex: 0, roleLabel: "POR", xRatio: 0.5, yRatio: 0.9, playerId: "p_fit", playerName: "Luca Neri", jerseyNumber: 8 }],
      strokesJson: "[]",
      notes: "Coprire fascia destra",
      memberUids: [OWNER_UID, COACH_UID, SOCIAL_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Social Manager cannot create TacticBoard
  await assertFails(
    socialDb.collection("clubs").doc(CLUB_ID).collection("tactics").doc("tac_2").set({
      clubId: CLUB_ID,
      title: "Fake",
      formation: "4-4-2",
      slots: [],
      strokesJson: "[]",
      notes: "",
      memberUids: [OWNER_UID, COACH_UID, SOCIAL_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner (has manage_finances) can write Finances; Coach (lacks manage_finances) CANNOT
  await assertSucceeds(
    ownerDb.collection("clubs").doc(CLUB_ID).collection("finances").doc("fin_1").set({
      clubId: CLUB_ID,
      title: "Quota Iscrizione Luca Neri",
      type: "PLAYER_FEE",
      category: "Quote",
      amountCents: 25000,
      status: "PAID",
      dateMillis: Date.now(),
      playerId: "p_fit",
      playerName: "Luca Neri",
      notes: "Bonifico ricevuto",
      memberUids: [OWNER_UID, COACH_UID, SOCIAL_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    coachDb.collection("clubs").doc(CLUB_ID).collection("finances").doc("fin_2").set({
      clubId: CLUB_ID,
      title: "Spesa non autorizzata",
      type: "EXPENSE",
      category: "Altro",
      amountCents: 1000,
      status: "PAID",
      dateMillis: Date.now(),
      playerId: "",
      playerName: "",
      notes: "",
      memberUids: [OWNER_UID, COACH_UID, SOCIAL_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Coach (has manage_squad) can manage Inventory; Social Manager CANNOT
  await assertSucceeds(
    coachDb.collection("clubs").doc(CLUB_ID).collection("inventory").doc("kit_1").set({
      clubId: CLUB_ID,
      name: "Palloni Gara Matchday",
      category: "BALLS",
      quantity: 18,
      sizesSummary: "Taglia 5",
      conditionNote: "Ottimo stato",
      memberUids: [OWNER_UID, COACH_UID, SOCIAL_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    socialDb.collection("clubs").doc(CLUB_ID).collection("inventory").doc("kit_2").set({
      clubId: CLUB_ID,
      name: "Divise",
      category: "JERSEY",
      quantity: 10,
      sizesSummary: "L",
      conditionNote: "",
      memberUids: [OWNER_UID, COACH_UID, SOCIAL_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

