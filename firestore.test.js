const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_la_reja";
const BOB_UID = "bob_moreno";
const BARRIO_ID = "moreno_la_reja";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated requests are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("barrios").doc(BARRIO_ID).get());
  await assertFails(
    unauthDb.collection("alerts").where("barrioId", "==", BARRIO_ID).get()
  );
  await assertFails(
    unauthDb.collection("reports").where("barrioId", "==", BARRIO_ID).get()
  );
});

test("User profile PII is isolated to owner and validates schema", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Juan Pérez",
      phone: "1155551234",
      municipality: "Moreno",
      barrioId: BARRIO_ID,
      barrioName: "La Reja",
      address: "Mitre 1420",
      latitude: -34.6365,
      longitude: -58.8267,
      planTier: "FREE",
      inviteCode: "RA-ALIC12",
      invitedNeighborsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user read & write must fail (PII isolation)
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ planTier: "PLUS" })
  );

  // Owner CANNOT self-upgrade planTier to PLUS directly (anti-scam protection)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      planTier: "PLUS",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Owner partial update to medical profile succeeds; immutable createdAt tampering fails
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      medicalConditions: "Hipertensión, Diabetes",
      medications: "Enalapril 10mg, Metformina",
      medicalNotes: "Grupo 0+",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Owner can edit profile fields including municipality and barrio (e.g., Bicentenario)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fullName: "Juan Carlos Pérez",
      phone: "1166669999",
      municipality: "Moreno",
      barrioId: "moreno_bicentenario",
      barrioName: "Bicentenario",
      address: "Calle Principal 450",
      latitude: -34.6148,
      longitude: -58.8095,
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Barrio registered neighbor counter allows non-existent get and +1 increment only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Reading a barrio before it exists must succeed (not fail with PERMISSION_DENIED)
  await assertSucceeds(aliceDb.collection("barrios").doc(BARRIO_ID).get());

  await assertSucceeds(
    aliceDb.collection("barrios").doc(BARRIO_ID).set({
      barrioId: BARRIO_ID,
      name: "La Reja",
      municipality: "Moreno",
      centerLat: -34.6365,
      centerLng: -58.8267,
      registeredCount: 1,
      updatedAt: now,
    })
  );

  // Increment by +1 succeeds
  await assertSucceeds(
    bobDb.collection("barrios").doc(BARRIO_ID).update({
      registeredCount: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Creating a barrio with inflated registeredCount fails for non-admin
  await assertFails(
    bobDb.collection("barrios").doc("moreno_inflado").set({
      barrioId: "moreno_inflado",
      name: "Barrio Fake",
      municipality: "Moreno",
      centerLat: -34.6365,
      centerLng: -58.8267,
      registeredCount: 500,
      updatedAt: now,
    })
  );

  // Tampering count by +10 or decrementing fails
  await assertFails(
    bobDb.collection("barrios").doc(BARRIO_ID).update({
      registeredCount: 12,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("barrios").doc(BARRIO_ID).update({
      registeredCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Self-healing membership records (non-PII) enforce owner-only writes and allow counting
  await assertSucceeds(
    aliceDb.collection("barrio_members").doc(ALICE_UID).set({
      userId: ALICE_UID,
      barrioId: BARRIO_ID,
      municipality: "Moreno",
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("barrio_members").doc(BOB_UID).set({
      userId: BOB_UID,
      barrioId: BARRIO_ID,
      municipality: "Moreno",
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("barrio_members").doc(ALICE_UID).set({
      userId: ALICE_UID,
      barrioId: BARRIO_ID,
      municipality: "Moreno",
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("barrio_members").where("barrioId", "==", BARRIO_ID).get()
  );
  await assertSucceeds(
    aliceDb.collection("barrio_members").where("municipality", "==", "Moreno").get()
  );
});

test("Panic alert lifecycle, 911 neighbor coordination, terminal lock, and 120-char chat", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_moron").firestore();
  const now = new Date(Date.now() - 2000);
  const alertId = "alert_001";

  // Seed user profiles: Alice (Moreno La Reja), Bob (Moreno Centro), Charlie (Morón)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Juan Pérez",
      phone: "1155551234",
      municipality: "Moreno",
      barrioId: BARRIO_ID,
      barrioName: "La Reja",
      address: "Mitre 1420",
      latitude: -34.6365,
      longitude: -58.8267,
      planTier: "FREE",
      inviteCode: "482917",
      invitedNeighborsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      fullName: "Carlos Gómez",
      phone: "1155555678",
      municipality: "Moreno",
      barrioId: "moreno_centro",
      barrioName: "Moreno Centro",
      address: "Rivadavia 300",
      latitude: -34.6345,
      longitude: -58.8211,
      planTier: "FREE",
      inviteCode: "RA-BOB34",
      invitedNeighborsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    charlieDb.collection("users").doc("charlie_moron").set({
      userId: "charlie_moron",
      fullName: "Vecino Morón",
      phone: "1155559999",
      municipality: "Morón",
      barrioId: "moron_centro",
      barrioName: "Morón Centro",
      address: "Belgrano 100",
      latitude: -34.651,
      longitude: -58.622,
      planTier: "FREE",
      inviteCode: "739201",
      invitedNeighborsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Create alert with medical profile snapshot (mirrors RedActivaRepository.triggerPanicAlert)
  await assertSucceeds(
    aliceDb.collection("alerts").doc(alertId).set({
      userId: ALICE_UID,
      senderName: "Juan Pérez",
      senderAddress: "Mitre 1420",
      barrioId: BARRIO_ID,
      barrioName: "La Reja",
      municipality: "Moreno",
      emergencyType: "SECURITY",
      latitude: -34.6365,
      longitude: -58.8267,
      status: "ACTIVE",
      responderCount: 0,
      silentMode: false,
      medicalConditions: "Hipertensión",
      medications: "Enalapril 10mg",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Same-municipality neighbor Bob (Moreno Centro <-> La Reja) CAN read Moreno alerts
  await assertSucceeds(
    bobDb.collection("alerts").where("municipality", "==", "Moreno").get()
  );
  await assertSucceeds(bobDb.collection("alerts").doc(alertId).get());

  // Cross-municipality neighbor Charlie (Morón) CANNOT read/list Moreno alerts
  await assertFails(
    charlieDb.collection("alerts").where("municipality", "==", "Moreno").get()
  );
  await assertFails(charlieDb.collection("alerts").doc(alertId).get());

  await assertSucceeds(
    bobDb.collection("barrios").where("municipality", "==", "Moreno").get()
  );
  await assertSucceeds(
    bobDb.collection("reports").where("municipality", "==", "Moreno").get()
  );

  // Neighbor Bob marks called 911
  await assertSucceeds(
    bobDb.collection("alerts").doc(alertId).update({
      callerUid: BOB_UID,
      callerName: "Carlos Gómez",
      responderCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Neighbor cannot resolve Alice's alert
  await assertFails(
    bobDb.collection("alerts").doc(alertId).update({
      status: "RESOLVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Operational chat <= 120 chars succeeds; > 120 chars fails
  await assertSucceeds(
    bobDb
      .collection("alerts")
      .doc(alertId)
      .collection("messages")
      .doc("msg_1")
      .set({
        userId: BOB_UID,
        authorName: "Carlos Gómez",
        text: "Ya llamé al 911 con la dirección.",
        quickAction: true,
        barrioId: BARRIO_ID,
        createdAt: new Date(Date.now() - 500),
      })
  );

  await assertFails(
    bobDb
      .collection("alerts")
      .doc(alertId)
      .collection("messages")
      .doc("msg_2")
      .set({
        userId: BOB_UID,
        authorName: "Carlos Gómez",
        text: "x".repeat(121),
        quickAction: false,
        barrioId: BARRIO_ID,
        createdAt: new Date(Date.now() - 500),
      })
  );

  // Filtered messages query succeeds
  await assertSucceeds(
    aliceDb
      .collection("alerts")
      .doc(alertId)
      .collection("messages")
      .where("barrioId", "==", BARRIO_ID)
      .get()
  );

  // Neighbor cannot delete Alice's alert; creator Alice can delete it
  await assertFails(bobDb.collection("alerts").doc(alertId).delete());

  // Alice resolves alert; terminal state blocks further neighbor mutations
  await assertSucceeds(
    aliceDb.collection("alerts").doc(alertId).update({
      status: "RESOLVED",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    bobDb.collection("alerts").doc(alertId).update({
      callerUid: BOB_UID,
      callerName: "Carlos Gómez",
      responderCount: 2,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Creator Alice can delete her alert
  await assertSucceeds(aliceDb.collection("alerts").doc(alertId).delete());
});

test("Neighborhood general chat enforces auth, barrio scoping, and author delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(
    unauthDb
      .collection("barrios")
      .doc(BARRIO_ID)
      .collection("chat_messages")
      .doc("chat_1")
      .set({
        userId: ALICE_UID,
        authorName: "Juan",
        text: "Hola",
        barrioId: BARRIO_ID,
        createdAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("barrios")
      .doc(BARRIO_ID)
      .collection("chat_messages")
      .doc("chat_1")
      .set({
        userId: ALICE_UID,
        authorName: "Juan Pérez",
        text: "Todo tranquilo en la cuadra",
        barrioId: BARRIO_ID,
        createdAt: now,
      })
  );

  await assertSucceeds(
    bobDb
      .collection("barrios")
      .doc(BARRIO_ID)
      .collection("chat_messages")
      .where("barrioId", "==", BARRIO_ID)
      .get()
  );

  await assertFails(
    bobDb
      .collection("barrios")
      .doc(BARRIO_ID)
      .collection("chat_messages")
      .doc("chat_1")
      .delete()
  );

  await assertSucceeds(
    aliceDb
      .collection("barrios")
      .doc(BARRIO_ID)
      .collection("chat_messages")
      .doc("chat_1")
      .delete()
  );
});

test("Reports, Walk sessions, Camera inquiries, and Plus requests enforce ownership and bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_1").set({
      userId: ALICE_UID,
      authorName: "Juan Pérez",
      barrioId: BARRIO_ID,
      barrioName: "La Reja",
      municipality: "Moreno",
      category: "OUTAGE",
      locationLabel: "Belgrano y Ruta 7",
      description: "Luminaria apagada en toda la cuadra.",
      latitude: -34.636,
      longitude: -58.826,
      confirmCount: 1,
      confirmedByUids: [ALICE_UID],
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("reports").doc("rep_1").update({
      confirmCount: 2,
      confirmedByUids: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Neighbor Bob cannot mark Alice's report as RESOLVED or delete it
  await assertFails(
    bobDb.collection("reports").doc("rep_1").update({
      status: "RESOLVED",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    bobDb.collection("reports").doc("rep_1").update({
      confirmCount: 3,
      confirmedByUids: [ALICE_UID, BOB_UID],
      status: "RESOLVED",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(bobDb.collection("reports").doc("rep_1").delete());

  // Report creator can resolve and delete report
  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_1").update({
      status: "RESOLVED",
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertSucceeds(aliceDb.collection("reports").doc("rep_1").delete());

  // Walk session with transport & live location tracking strictly owner-isolated
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("walk_sessions")
      .doc("walk_1")
      .set({
        userId: ALICE_UID,
        destinationLabel: "Casa Mitre 1420",
        durationMinutes: 25,
        status: "ACTIVE",
        notifyTargetName: "María Pérez",
        transportType: "COLECTIVO",
        transportLine: "501",
        currentLocationLabel: "Av. Storni y Ruta 7",
        currentLat: -34.6371,
        currentLng: -58.8285,
        liveLocationActive: true,
        locationUpdatedAt: now,
        createdAt: now,
        updatedAt: now,
      })
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("walk_sessions")
      .doc("walk_1")
      .update({
        currentLat: -34.6368,
        currentLng: -58.8272,
        currentLocationLabel: "Mitre al 1200",
        liveLocationActive: true,
        locationUpdatedAt: new Date(Date.now() - 200),
        updatedAt: new Date(Date.now() - 200),
      })
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("walk_sessions")
      .get()
  );

  // Camera inquiry & Plus request owner-isolated
  await assertSucceeds(
    aliceDb.collection("camera_inquiries").doc("cam_1").set({
      userId: ALICE_UID,
      fullName: "Juan Pérez",
      phone: "1155551234",
      municipality: "Moreno",
      barrioName: "La Reja",
      propertyType: "CASA",
      notes: "2 cámaras para el frente",
      status: "PENDING",
      createdAt: now,
    })
  );
  await assertFails(
    bobDb.collection("camera_inquiries").where("userId", "==", ALICE_UID).get()
  );

  await assertSucceeds(
    aliceDb.collection("plus_requests").doc("plus_1").set({
      userId: ALICE_UID,
      fullName: "Juan Pérez",
      barrioId: BARRIO_ID,
      transferReference: "MP-998877",
      amountArs: 1900,
      status: "PENDING",
      createdAt: now,
    })
  );
});

test("Family codes, mutual links, and authorized-only live locations enforce strict isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_intruso").firestore();
  const now = new Date(Date.now() - 2000);

  // Alice and Bob publish non-PII family codes
  await assertSucceeds(
    aliceDb.collection("family_codes").doc("RA-ALIC12").set({
      code: "RA-ALIC12",
      userId: ALICE_UID,
      displayName: "Juan Pérez",
      barrioName: "La Reja",
      municipality: "Moreno",
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("family_codes").doc("RA-BOB34").set({
      code: "RA-BOB34",
      userId: BOB_UID,
      displayName: "María Pérez",
      barrioName: "La Reja",
      municipality: "Moreno",
      updatedAt: now,
    })
  );

  // New 6-digit numeric code works alongside legacy RA-XXXX codes
  await assertSucceeds(
    charlieDb.collection("family_codes").doc("482917").set({
      code: "482917",
      userId: "charlie_intruso",
      displayName: "Charlie Vecino",
      barrioName: "La Reja",
      municipality: "Moreno",
      updatedAt: now,
    })
  );

  // Lookup by code (get) succeeds for both legacy and 6-digit; bulk listing fails
  await assertSucceeds(bobDb.collection("family_codes").doc("RA-ALIC12").get());
  await assertSucceeds(aliceDb.collection("family_codes").doc("482917").get());
  await assertFails(charlieDb.collection("family_codes").get());

  // Mutual link created by Alice -> Bob (PENDING), only Bob can accept
  const linkId = [ALICE_UID, BOB_UID].sort().join("_");
  await assertSucceeds(
    aliceDb.collection("family_links").doc(linkId).set({
      linkId,
      memberUids: [ALICE_UID, BOB_UID],
      requesterUid: ALICE_UID,
      requesterName: "Juan Pérez",
      targetUid: BOB_UID,
      targetName: "María Pérez",
      relationLabel: "Pareja",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Requester Alice cannot self-approve to ACTIVE
  await assertFails(
    aliceDb.collection("family_links").doc(linkId).update({
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Target Bob accepts
  await assertSucceeds(
    bobDb.collection("family_links").doc(linkId).update({
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Unrelated Charlie cannot read Alice-Bob link
  await assertFails(charlieDb.collection("family_links").doc(linkId).get());

  // Alice queries her links
  await assertSucceeds(
    aliceDb.collection("family_links").where("memberUids", "array-contains", ALICE_UID).get()
  );

  // Bob publishes live location authorizing ONLY Alice
  await assertSucceeds(
    bobDb.collection("family_locations").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "María Pérez",
      latitude: -34.6371,
      longitude: -58.8285,
      locationLabel: "Estación La Reja",
      transportLabel: "Tren Sarmiento",
      destinationLabel: "Casa Mitre 1420",
      walkStatus: "ACTIVE",
      walkSessionId: "walk_session_abc123",
      walkEventAtMs: Date.now() - 1000,
      liveLocationActive: true,
      authorizedViewerUids: [ALICE_UID],
      updatedAt: now,
    })
  );

  // Linked Alice can read & subscribe; unauthorized Charlie gets PERMISSION_DENIED
  await assertSucceeds(
    aliceDb.collection("family_locations").where("authorizedViewerUids", "array-contains", ALICE_UID).get()
  );
  await assertSucceeds(aliceDb.collection("family_locations").doc(BOB_UID).get());
  await assertFails(charlieDb.collection("family_locations").doc(BOB_UID).get());
  await assertFails(charlieDb.collection("family_locations").get());
});

test("Municipality-scoped chat allows active municipality neighbors and author delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const muniId = "caba_chat";
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("municipality_chats").doc(muniId).collection("chat_messages").doc("m1").set({
      userId: ALICE_UID,
      authorName: "Juan Pérez",
      barrioName: "Palermo",
      municipality: "CABA",
      muniId,
      text: "Corte total en Av. Santa Fe y Scalabrini Ortiz",
      createdAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("municipality_chats").doc(muniId).collection("chat_messages").where("muniId", "==", muniId).get()
  );

  await assertFails(
    bobDb.collection("municipality_chats").doc(muniId).collection("chat_messages").doc("m1").delete()
  );

  await assertSucceeds(
    aliceDb.collection("municipality_chats").doc(muniId).collection("chat_messages").doc("m1").delete()
  );
});

test("Report comments allow neighbor replies with optional photo and author-only delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1500);

  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_comment_test").set({
      userId: ALICE_UID,
      authorName: "Juan Pérez",
      barrioId: BARRIO_ID,
      barrioName: "La Reja",
      municipality: "Moreno",
      category: "HAZARD",
      locationLabel: "Belgrano y Ruta 7",
      description: "Cable caído sobre la vereda.",
      latitude: -34.636,
      longitude: -58.826,
      confirmCount: 1,
      confirmedByUids: [ALICE_UID],
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb
      .collection("reports")
      .doc("rep_comment_test")
      .collection("comments")
      .doc("c1")
      .set({
        userId: BOB_UID,
        authorName: "María Pérez",
        barrioId: BARRIO_ID,
        text: "Siguen sin arreglarlo, ya pasé recién con precaución.",
        photoData: "ZmFrZV9waG90b19iYXNlNjQ=",
        createdAt: new Date(Date.now() - 500),
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("reports")
      .doc("rep_comment_test")
      .collection("comments")
      .where("barrioId", "==", BARRIO_ID)
      .get()
  );

  // Alice cannot delete Bob's comment; Bob can delete his own
  await assertFails(
    aliceDb
      .collection("reports")
      .doc("rep_comment_test")
      .collection("comments")
      .doc("c1")
      .delete()
  );
  await assertSucceeds(
    bobDb
      .collection("reports")
      .doc("rep_comment_test")
      .collection("comments")
      .doc("c1")
      .delete()
  );
});

test("Live device presence, targeted family location sharing/request, and quick chat isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_intruso").firestore();
  const now = new Date(Date.now() - 1500);

  // Presence heartbeat with isOnline
  await assertSucceeds(
    aliceDb.collection("barrio_members").doc(ALICE_UID).set({
      userId: ALICE_UID,
      barrioId: BARRIO_ID,
      municipality: "Moreno",
      isOnline: true,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("barrio_members").doc(ALICE_UID).update({
      isOnline: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Create and activate link
  const linkId = [ALICE_UID, BOB_UID].sort().join("_");
  await assertSucceeds(
    aliceDb.collection("family_links").doc(linkId).set({
      linkId,
      memberUids: [ALICE_UID, BOB_UID],
      requesterUid: ALICE_UID,
      requesterName: "Juan Pérez",
      targetUid: BOB_UID,
      targetName: "María Pérez",
      relationLabel: "Pareja",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Pending link cannot mutate live sharing/quick chat yet
  await assertFails(
    aliceDb.collection("family_links").doc(linkId).update({
      sharingLiveFromUids: [ALICE_UID],
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Accept link
  await assertSucceeds(
    bobDb.collection("family_links").doc(linkId).update({
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 700),
    })
  );

  // Alice requests Bob's live geolocation & Bob accepts and shares
  await assertSucceeds(
    aliceDb.collection("family_links").doc(linkId).update({
      locationRequestFromUid: ALICE_UID,
      locationRequestFromName: "Juan Pérez",
      locationRequestId: "req_1",
      locationRequestAtMs: Date.now() - 600,
      updatedAt: new Date(Date.now() - 600),
    })
  );
  await assertSucceeds(
    bobDb.collection("family_links").doc(linkId).update({
      sharingLiveFromUids: [BOB_UID],
      locationRequestFromUid: "",
      locationRequestId: "",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Preset quick messages work for Alice and Bob, fail for intruder Charlie
  const qmRef = bobDb.collection("family_links").doc(linkId).collection("quick_messages").doc("qm_1");
  await assertSucceeds(
    qmRef.set({
      userId: BOB_UID,
      senderName: "María Pérez",
      memberUids: [ALICE_UID, BOB_UID],
      text: "Ya llegué a casa",
      messageType: "ARRIVED_SAFE",
      sessionEpoch: 1,
      createdAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    aliceDb
      .collection("family_links")
      .doc(linkId)
      .collection("quick_messages")
      .where("memberUids", "array-contains", ALICE_UID)
      .get()
  );
  await assertFails(
    charlieDb
      .collection("family_links")
      .doc(linkId)
      .collection("quick_messages")
      .doc("qm_1")
      .get()
  );
  await assertFails(
    charlieDb
      .collection("family_links")
      .doc(linkId)
      .collection("quick_messages")
      .where("memberUids", "array-contains", ALICE_UID)
      .get()
  );
  await assertFails(
    charlieDb
      .collection("family_links")
      .doc(linkId)
      .collection("quick_messages")
      .get()
  );
  await assertFails(
    charlieDb
      .collection("family_links")
      .doc(linkId)
      .collection("quick_messages")
      .doc("qm_2")
      .set({
        userId: "charlie_intruso",
        senderName: "Intruso",
        memberUids: [ALICE_UID, BOB_UID],
        text: "Hola",
        messageType: "PRESET",
        sessionEpoch: 1,
        createdAt: new Date(Date.now() - 300),
      })
  );

  // Alice taps OK to reset quick chat epoch
  await assertSucceeds(
    aliceDb.collection("family_links").doc(linkId).update({
      quickChatEpoch: 2,
      quickChatAwaitingOkUid: "",
      quickChatArrivalId: "",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Bob shares live geo metadata (locationShare*) and triggers targeted zoneEventNotifyUid notification
  await assertSucceeds(
    bobDb.collection("family_links").doc(linkId).update({
      sharingLiveFromUids: [BOB_UID],
      locationShareFromUid: BOB_UID,
      locationShareFromName: "María Pérez",
      locationShareId: "locshare_1",
      locationShareAtMs: Date.now() - 100,
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertSucceeds(
    bobDb.collection("family_locations").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "María Pérez",
      latitude: -34.636,
      longitude: -58.826,
      locationLabel: "Colegio",
      transportLabel: "Caminando",
      destinationLabel: "Casa",
      walkStatus: "IDLE",
      zoneEventText: "Salió de la zona habitual 'Colegio' (180 m)",
      zoneEventAtMs: Date.now() - 90,
      zoneEventId: "rzn_zone1_1",
      zoneEventNotifyUid: ALICE_UID,
      liveLocationActive: true,
      authorizedViewerUids: [ALICE_UID],
      updatedAt: new Date(Date.now() - 90),
    })
  );

  // Alice creates a per-relative Habitual Zone for Bob inside /family_links/{linkId}/habitual_zones/{zoneId}
  const rzoneRef = aliceDb
    .collection("family_links")
    .doc(linkId)
    .collection("habitual_zones")
    .doc("rzone_1");
  await assertSucceeds(
    rzoneRef.set({
      zoneId: "rzone_1",
      linkId,
      memberUids: [ALICE_UID, BOB_UID],
      createdByUid: ALICE_UID,
      createdByName: "Juan Pérez",
      targetUid: BOB_UID,
      targetName: "María Pérez",
      name: "Colegio",
      addressLabel: "Belgrano 450, Moreno",
      latitude: -34.636,
      longitude: -58.826,
      radiusMeters: 180,
      enabled: true,
      createdAt: new Date(Date.now() - 80),
      updatedAt: new Date(Date.now() - 80),
    })
  );

  // Bob (target relative) can read and delete it, but cannot toggle Alice's configured zone; Alice can toggle it
  await assertSucceeds(
    bobDb
      .collection("family_links")
      .doc(linkId)
      .collection("habitual_zones")
      .where("memberUids", "array-contains", BOB_UID)
      .get()
  );
  await assertFails(
    bobDb
      .collection("family_links")
      .doc(linkId)
      .collection("habitual_zones")
      .doc("rzone_1")
      .update({ enabled: false, updatedAt: new Date(Date.now() - 60) })
  );
  await assertSucceeds(
    rzoneRef.update({ enabled: false, updatedAt: new Date(Date.now() - 50) })
  );

  // Intruder Charlie cannot read, list, create, or delete relative habitual zones
  await assertFails(
    charlieDb
      .collection("family_links")
      .doc(linkId)
      .collection("habitual_zones")
      .doc("rzone_1")
      .get()
  );
  await assertFails(
    charlieDb
      .collection("family_links")
      .doc(linkId)
      .collection("habitual_zones")
      .where("memberUids", "array-contains", ALICE_UID)
      .get()
  );
  await assertFails(
    charlieDb
      .collection("family_links")
      .doc(linkId)
      .collection("habitual_zones")
      .doc("rzone_1")
      .delete()
  );

  // Target Bob can delete the zone cleanly
  await assertSucceeds(
    bobDb
      .collection("family_links")
      .doc(linkId)
      .collection("habitual_zones")
      .doc("rzone_1")
      .delete()
  );
});

test("Anti-scam subscriptions, admin approval, one-time codes, global sponsors, and config", async () => {
  const adminUid = "admin_larejacam";
  const adminDb = testEnv.authenticatedContext(adminUid, {
    email: "larejacam@gmail.com",
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();

  const t1 = new Date(Date.now() - 5000);
  // Creating profile directly as PLUS fails for regular user
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Alice Vecina",
      phone: "1155551111",
      municipality: "Moreno",
      barrioId: BARRIO_ID,
      barrioName: "La Reja",
      address: "Mitre 100",
      latitude: -34.63,
      longitude: -58.82,
      planTier: "PLUS",
      inviteCode: "RA-ALICE1",
      invitedNeighborsCount: 0,
      createdAt: t1,
      updatedAt: t1,
    })
  );

  // Creating FREE profiles succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Alice Vecina",
      phone: "1155551111",
      municipality: "Moreno",
      barrioId: BARRIO_ID,
      barrioName: "La Reja",
      address: "Mitre 100",
      latitude: -34.63,
      longitude: -58.82,
      planTier: "FREE",
      inviteCode: "RA-ALICE1",
      invitedNeighborsCount: 0,
      createdAt: t1,
      updatedAt: t1,
    })
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      fullName: "Bob Vecino",
      phone: "1155552222",
      municipality: "Morón",
      barrioId: "moron_centro",
      barrioName: "Morón Centro",
      address: "Belgrano 200",
      latitude: -34.65,
      longitude: -58.62,
      planTier: "FREE",
      inviteCode: "RA-BOB001",
      invitedNeighborsCount: 0,
      createdAt: t1,
      updatedAt: t1,
    })
  );

  // Regular user cannot create APPROVED plus_request
  await assertFails(
    aliceDb.collection("plus_requests").doc("req_bad").set({
      userId: ALICE_UID,
      fullName: "Alice Vecina",
      barrioId: BARRIO_ID,
      transferReference: "MP-12345678",
      amountArs: 1900,
      status: "APPROVED",
      createdAt: t1,
    })
  );

  // Regular user submits PENDING request, Admin approves & activates PLUS
  await assertSucceeds(
    aliceDb.collection("plus_requests").doc("req_ok_1").set({
      userId: ALICE_UID,
      fullName: "Alice Vecina",
      userEmail: "alice@example.com",
      barrioId: BARRIO_ID,
      transferReference: "9876543210",
      amountArs: 1900,
      status: "PENDING",
      createdAt: t1,
    })
  );
  await assertFails(
    aliceDb.collection("plus_requests").doc("req_ok_1").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  await assertSucceeds(
    adminDb.collection("plus_requests").doc("req_ok_1").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      planTier: "PLUS",
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  // Admin creates single-use activation code; Bob redeems it atomically; second use fails
  await assertFails(
    bobDb.collection("activation_codes").doc("RA-PLUS-HACK01").set({
      code: "RA-PLUS-HACK01",
      createdByUid: BOB_UID,
      planTier: "PLUS",
      used: false,
      createdAt: t1,
    })
  );
  await assertSucceeds(
    adminDb.collection("activation_codes").doc("RA-PLUS-998877").set({
      code: "RA-PLUS-998877",
      createdByUid: adminUid,
      planTier: "PLUS",
      used: false,
      note: "Pago MP #551122",
      createdAt: t1,
    })
  );

  // Redeeming without planExpiresAtMs (permanent PLUS bypass) MUST FAIL
  const noExpiryBatch = bobDb.batch();
  noExpiryBatch.update(bobDb.collection("activation_codes").doc("RA-PLUS-998877"), {
    used: true,
    usedByUid: BOB_UID,
    usedAt: new Date(Date.now() - 1000),
  });
  noExpiryBatch.update(bobDb.collection("users").doc(BOB_UID), {
    planTier: "PLUS",
    redeemedCode: "RA-PLUS-998877",
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertFails(noExpiryBatch.commit());

  // Redeeming with planExpiresAtMs > 31 days MUST FAIL
  const tooLongBatch = bobDb.batch();
  tooLongBatch.update(bobDb.collection("activation_codes").doc("RA-PLUS-998877"), {
    used: true,
    usedByUid: BOB_UID,
    usedAt: new Date(Date.now() - 1000),
  });
  tooLongBatch.update(bobDb.collection("users").doc(BOB_UID), {
    planTier: "PLUS",
    planExpiresAtMs: Date.now() + 40 * 24 * 60 * 60 * 1000,
    planSource: "CODE",
    redeemedCode: "RA-PLUS-998877",
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertFails(tooLongBatch.commit());

  // Valid redemption with 30-day planExpiresAtMs succeeds
  const batch = bobDb.batch();
  batch.update(bobDb.collection("activation_codes").doc("RA-PLUS-998877"), {
    used: true,
    usedByUid: BOB_UID,
    usedAt: new Date(Date.now() - 1000),
  });
  batch.update(bobDb.collection("users").doc(BOB_UID), {
    planTier: "PLUS",
    planExpiresAtMs: Date.now() + 30 * 24 * 60 * 60 * 1000,
    planSource: "CODE",
    redeemedCode: "RA-PLUS-998877",
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(batch.commit());

  // Reusing same code fails for Alice
  const reuseBatch = aliceDb.batch();
  reuseBatch.update(aliceDb.collection("activation_codes").doc("RA-PLUS-998877"), {
    used: true,
    usedByUid: ALICE_UID,
    usedAt: new Date(Date.now() - 500),
  });
  reuseBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    planTier: "PLUS",
    redeemedCode: "RA-PLUS-998877",
    updatedAt: new Date(Date.now() - 500),
  });
  await assertFails(reuseBatch.commit());

  // Global Comercios Amigos: non-admin cannot create active:true; pending succeeds; admin activates; Bob reads globally
  await assertFails(
    aliceDb.collection("neighborhood_sponsors").doc("spon_hack").set({
      sponsorId: "spon_hack",
      ownerUid: ALICE_UID,
      businessName: "Kiosco Fake",
      categoryLabel: "Kiosco",
      phone: "1144445555",
      paymentMethod: "MERCADO_PAGO",
      mpOperationId: "99887766",
      active: true,
      status: "ACTIVE",
      createdAt: t1,
      updatedAt: t1,
    })
  );
  await assertSucceeds(
    aliceDb.collection("neighborhood_sponsors").doc("spon_1").set({
      sponsorId: "spon_1",
      ownerUid: ALICE_UID,
      businessName: "Farmacia La Reja",
      categoryLabel: "Farmacia 24hs",
      description: "Envíos sin cargo",
      phone: "1144445555",
      municipality: "Moreno",
      paymentMethod: "MERCADO_PAGO",
      mpOperationId: "99887766",
      active: false,
      status: "PENDING",
      createdAt: t1,
      updatedAt: t1,
    })
  );
  await assertSucceeds(
    adminDb.collection("neighborhood_sponsors").doc("spon_1").update({
      active: true,
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    bobDb.collection("neighborhood_sponsors").where("active", "==", true).get()
  );

  // app_config/monetization: admin writes, users can read
  await assertFails(
    aliceDb.collection("app_config").doc("monetization").set({
      startIoAppId: "123456",
      mpAlias: "red-activa",
      updatedAt: t1,
    })
  );
  await assertSucceeds(
    adminDb.collection("app_config").doc("monetization").set({
      startIoAppId: "20999888",
      mpAlias: "red-activa",
      paymentVerifyUrl: "",
      sponsorMonthlyArs: 5000,
      plusMonthlyArs: 1900,
      updatedAt: t1,
    })
  );
  await assertSucceeds(
    bobDb.collection("app_config").doc("monetization").get()
  );

  // Admin can list and update camera_inquiries; regular user Bob cannot
  await assertSucceeds(
    aliceDb.collection("camera_inquiries").doc("cam_admin_test").set({
      userId: ALICE_UID,
      fullName: "Alice Vecina",
      phone: "1155551111",
      municipality: "Moreno",
      barrioName: "La Reja",
      propertyType: "CASA",
      notes: "Consulta de prueba",
      status: "PENDING",
      createdAt: t1,
    })
  );
  await assertFails(bobDb.collection("camera_inquiries").get());
  await assertSucceeds(adminDb.collection("camera_inquiries").get());
  await assertSucceeds(
    adminDb.collection("camera_inquiries").doc("cam_admin_test").update({
      status: "ANSWERED",
    })
  );
});

test("v0.1.2: Admin deletion, app update config, and En Camino two-person meetup fields", async () => {
  const adminDb = testEnv.authenticatedContext("admin_larejacam", {
    email: "larejacam@gmail.com",
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const t = new Date(Date.now() - 2000);

  // Admin writes latestVersionCode/Name/updateUrl into app_config/monetization
  await assertSucceeds(
    adminDb.collection("app_config").doc("monetization").set({
      startIoAppId: "211492551",
      mpAlias: "red-activa",
      paymentVerifyUrl: "",
      sponsorMonthlyArs: 5000,
      plusMonthlyArs: 1900,
      latestVersionCode: 15,
      latestVersionName: "0.1.5",
      updateUrl: "https://github.com/jugoccp-a11y/Red-alerta/releases",
      updatedAt: t,
    })
  );
  await assertSucceeds(aliceDb.collection("app_config").doc("monetization").get());

  // Walk session EN_CAMINO mode with targetRelativeUid & targetLat/targetLng
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("walk_sessions")
      .doc("meetup_1")
      .set({
        userId: ALICE_UID,
        destinationLabel: "Encuentro con María Pérez",
        durationMinutes: 20,
        status: "ACTIVE",
        notifyTargetName: "María Pérez",
        transportType: "CAMINANDO",
        transportLine: "",
        currentLocationLabel: "Mitre 1420",
        currentLat: -34.6365,
        currentLng: -58.8267,
        liveLocationActive: true,
        targetRelativeUid: BOB_UID,
        sessionMode: "EN_CAMINO",
        targetLat: -34.6382,
        targetLng: -58.8291,
        locationUpdatedAt: t,
        createdAt: t,
        updatedAt: t,
      })
  );

  // FamilyLiveLocation with meetupMode & meetupTarget coords
  await assertSucceeds(
    aliceDb.collection("family_locations").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Juan Pérez",
      latitude: -34.6365,
      longitude: -58.8267,
      locationLabel: "Mitre 1420",
      transportLabel: "Caminando",
      destinationLabel: "Encuentro con María Pérez",
      walkStatus: "ACTIVE",
      walkSessionId: "meetup_1",
      walkEventAtMs: Date.now() - 1000,
      liveLocationActive: true,
      authorizedViewerUids: [BOB_UID],
      meetupMode: true,
      meetupTargetUid: BOB_UID,
      meetupTargetLat: -34.6382,
      meetupTargetLng: -58.8291,
      updatedAt: t,
    })
  );

  // Create Alice user, member, and family code, then verify only admin (not Bob) can delete them
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Alice Vecina",
      phone: "1155551111",
      municipality: "Moreno",
      barrioId: BARRIO_ID,
      barrioName: "La Reja",
      address: "Mitre 100",
      latitude: -34.63,
      longitude: -58.82,
      planTier: "FREE",
      inviteCode: "RA-ALICE1",
      invitedNeighborsCount: 0,
      createdAt: t,
      updatedAt: t,
    })
  );
  await assertSucceeds(
    aliceDb.collection("barrio_members").doc(ALICE_UID).set({
      userId: ALICE_UID,
      barrioId: BARRIO_ID,
      municipality: "Moreno",
      isOnline: true,
      updatedAt: t,
    })
  );
  await assertSucceeds(
    aliceDb.collection("family_codes").doc("RA-ALICE1").set({
      code: "RA-ALICE1",
      userId: ALICE_UID,
      displayName: "Alice Vecina",
      barrioName: "La Reja",
      municipality: "Moreno",
      updatedAt: t,
    })
  );
  await assertSucceeds(
    aliceDb.collection("neighborhood_sponsors").doc("spon_del").set({
      sponsorId: "spon_del",
      ownerUid: ALICE_UID,
      businessName: "Kiosco Test",
      categoryLabel: "Kiosco",
      phone: "1144445555",
      paymentMethod: "MERCADO_PAGO",
      mpOperationId: "998877",
      active: false,
      status: "PENDING",
      createdAt: t,
      updatedAt: t,
    })
  );

  // Bob cannot delete Alice's records or sponsor
  await assertFails(bobDb.collection("users").doc(ALICE_UID).delete());
  await assertFails(bobDb.collection("barrio_members").doc(ALICE_UID).delete());
  await assertFails(bobDb.collection("family_codes").doc("RA-ALICE1").delete());
  await assertFails(bobDb.collection("family_locations").doc(ALICE_UID).delete());
  await assertFails(bobDb.collection("neighborhood_sponsors").doc("spon_del").delete());

  // Admin can permanently delete sponsor and user's records
  await assertSucceeds(adminDb.collection("neighborhood_sponsors").doc("spon_del").delete());
  await assertSucceeds(adminDb.collection("users").doc(ALICE_UID).delete());
  await assertSucceeds(adminDb.collection("barrio_members").doc(ALICE_UID).delete());
  await assertSucceeds(adminDb.collection("family_codes").doc("RA-ALICE1").delete());
  await assertSucceeds(adminDb.collection("family_locations").doc(ALICE_UID).delete());
});
