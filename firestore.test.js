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

  // Owner partial update to PLUS and medical profile succeeds; immutable createdAt tampering fails
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      planTier: "PLUS",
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

  // Tampering count by +10 fails
  await assertFails(
    bobDb.collection("barrios").doc(BARRIO_ID).update({
      registeredCount: 12,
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
  const now = new Date(Date.now() - 2000);
  const alertId = "alert_001";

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

  // Filtered queries (barrio & municipality) match Kotlin client
  await assertSucceeds(
    bobDb.collection("alerts").where("barrioId", "==", BARRIO_ID).get()
  );
  await assertSucceeds(
    bobDb.collection("alerts").where("municipality", "==", "Moreno").get()
  );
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

  // Only report creator can delete report
  await assertFails(bobDb.collection("reports").doc("rep_1").delete());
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
      amountArs: 5000,
      status: "TRIAL_ACTIVE",
      createdAt: now,
    })
  );
});
