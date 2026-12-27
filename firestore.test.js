const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "photographer_alice";
const BOB_UID = "photographer_bob";
const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

function validProfilePayload(uid, overrides = {}) {
  const now = pastDate();
  return {
    userId: uid,
    studioName: "Estudio Luma",
    tagline: "Fotografía Editorial & Bodas",
    contactEmail: "hola@estudioluma.com",
    instagramHandle: "@estudioluma",
    websiteUrl: "https://estudioluma.com",
    defaultPresentationStyle: "MINIMALISTA",
    themePreference: "LIGHT",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validSessionPayload(uid, overrides = {}) {
  const now = pastDate();
  return {
    userId: uid,
    title: "Villa Travertino",
    clientName: "Sofía & Mateo",
    category: "BODAS",
    presentationStyle: "MINIMALISTA",
    shareCode: "sofia-mateo-2026",
    sessionDate: "27 Dic 2026",
    description: "Selección editorial capturada al atardecer.",
    coverImageUrl: "preset:hero_editorial",
    sets: ["Destacados", "Ceremonia", "Retratos", "Detalles"],
    photoCount: 4,
    favoriteCount: 2,
    published: true,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validPhotoPayload(uid, sessionId, overrides = {}) {
  const now = pastDate();
  return {
    userId: uid,
    sessionId,
    title: "Arcos Dorados 01",
    setName: "Destacados",
    caption: "Luz cálida de las 18:10",
    imageUrl: "preset:hero_editorial",
    aspectRatio: "16:9",
    cameraMeta: "50mm · f/1.4 · 1/1250s · ISO 100",
    sortOrder: 0,
    clientFavorite: true,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot access profile, sessions, or photos", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection(`users/${ALICE_UID}/profile`).doc("info").get());
  await assertFails(db.collection(`users/${ALICE_UID}/sessions`).get());
  await assertFails(
    db.collection(`users/${ALICE_UID}/sessions`).doc("s1").set(validSessionPayload(ALICE_UID))
  );
  await assertFails(db.collection(`users/${ALICE_UID}/sessions/s1/photos`).get());
});

test("Owner can create, read, and partially update photographer profile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection(`users/${ALICE_UID}/profile`).doc("info");

  await assertSucceeds(profileRef.set(validProfilePayload(ALICE_UID)));
  await assertSucceeds(profileRef.get());
  await assertSucceeds(
    profileRef.update({
      defaultPresentationStyle: "FUTURISTA",
      themePreference: "DARK",
      updatedAt: pastDate(1000),
    })
  );

  // Reject wrong docId
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/profile`).doc("other").set(validProfilePayload(ALICE_UID))
  );

  // Reject immutable createdAt modification
  await assertFails(
    profileRef.update({
      createdAt: pastDate(200),
      updatedAt: pastDate(200),
    })
  );

  // Reject ghost field
  await assertFails(
    profileRef.update({
      studioName: "Hack",
      isAdmin: true,
      updatedAt: pastDate(200),
    })
  );
});

test("Owner can manage sessions and cross-user access is denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const sessionRef = aliceDb.collection(`users/${ALICE_UID}/sessions`).doc("sess_1");

  await assertSucceeds(sessionRef.set(validSessionPayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/sessions`).get());

  // Partial update matching Kotlin repository
  await assertSucceeds(
    sessionRef.update({
      presentationStyle: "CINEMATOGRAFICO",
      favoriteCount: 3,
      published: false,
      updatedAt: pastDate(500),
    })
  );

  // Cross-user read/write/delete denied
  await assertFails(bobDb.collection(`users/${ALICE_UID}/sessions`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/sessions`).doc("sess_1").get());
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/sessions`).doc("sess_1").update({
      title: "Hijacked",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(bobDb.collection(`users/${ALICE_UID}/sessions`).doc("sess_1").delete());

  // Reject invalid presentation style
  await assertFails(
    sessionRef.update({
      presentationStyle: "INVALID_STYLE",
      updatedAt: pastDate(500),
    })
  );

  // Reject @DocumentId "id" key in body
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/sessions`).doc("sess_2").set(
      validSessionPayload(ALICE_UID, { id: "sess_2" })
    )
  );
});

test("Owner can add/update/delete photos only under existing session", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Orphan photo without parent session fails
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/sessions/missing_sess/photos`).doc("p1").set(
      validPhotoPayload(ALICE_UID, "missing_sess")
    )
  );

  // Create parent session first
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/sessions`).doc("sess_1").set(validSessionPayload(ALICE_UID))
  );

  const photoRef = aliceDb.collection(`users/${ALICE_UID}/sessions/sess_1/photos`).doc("p1");
  await assertSucceeds(photoRef.set(validPhotoPayload(ALICE_UID, "sess_1")));
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/sessions/sess_1/photos`).get());

  // Favorite toggle partial update
  await assertSucceeds(
    photoRef.update({
      clientFavorite: false,
      updatedAt: pastDate(500),
    })
  );

  // Reject cross-user photo read/write
  await assertFails(bobDb.collection(`users/${ALICE_UID}/sessions/sess_1/photos`).get());
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/sessions/sess_1/photos`).doc("p1").update({
      clientFavorite: true,
      updatedAt: pastDate(500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/sessions/sess_1/photos`).doc("p2").set(
      validPhotoPayload(ALICE_UID, "sess_1", {
        updatedAt: new Date(Date.now() + 60000),
      })
    )
  );

  await assertSucceeds(photoRef.delete());
});
