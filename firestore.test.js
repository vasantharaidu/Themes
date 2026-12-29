const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validThemePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    name: "Terracotta Dawn",
    seedHex: "#D96B43",
    secondaryHex: "#9A7455",
    tertiaryHex: "#4E7F7C",
    harmonyMode: "TONAL_SPOT",
    darkModeOption: "DARK",
    amoledBlack: false,
    contrastLevel: 0.5,
    fontPairingId: "SYNE_JAKARTA",
    fontScale: 1.0,
    iconPackStyle: "TINTED_GLASS",
    iconShape: "SQUIRCLE",
    wallpaperId: "wall_terracotta",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validPrefsPayload(uid, overrides = {}) {
  return {
    userId: uid,
    activeThemeId: "vt_theme_1",
    preferredDarkMode: "DARK",
    amoledEnabled: true,
    preferredDeviceBrand: "pixel",
    fontScale: 1.0,
    autoExtractOnPick: true,
    updatedAt: new Date(Date.now() - 1000),
    ...overrides,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write themes or preferences", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection(`users/${ALICE_UID}/themes`).get());
  await assertFails(
    db.doc(`users/${ALICE_UID}/themes/theme_1`).set(validThemePayload(ALICE_UID))
  );
  await assertFails(
    db.doc(`users/${ALICE_UID}/preferences/settings`).set(validPrefsPayload(ALICE_UID))
  );
});

test("Owner can create, list, update, and delete themes with exact Kotlin payloads", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = db.doc(`users/${ALICE_UID}/themes/vt_001`);

  await assertSucceeds(ref.set(validThemePayload(ALICE_UID)));
  await assertSucceeds(
    db.collection(`users/${ALICE_UID}/themes`).orderBy("updatedAt", "desc").get()
  );

  await assertSucceeds(
    ref.update({
      name: "Midnight Terracotta",
      seedHex: "#E07A5F",
      amoledBlack: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field injection
  await assertFails(
    ref.update({ isAdmin: true, updatedAt: new Date(Date.now() - 300) })
  );

  // Reject immutable createdAt modification
  await assertFails(
    ref.update({ createdAt: new Date(Date.now() - 100), updatedAt: new Date(Date.now() - 100) })
  );

  // Reject invalid hex color
  await assertFails(
    ref.update({ seedHex: "not-a-hex", updatedAt: new Date(Date.now() - 100) })
  );

  await assertSucceeds(ref.delete());
});

test("Cross-user access is strictly blocked", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(`users/${BOB_UID}/themes/bob_theme`).set(validThemePayload(BOB_UID));
    await ctx.firestore().doc(`users/${BOB_UID}/preferences/settings`).set(validPrefsPayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection(`users/${BOB_UID}/themes`).get());
  await assertFails(aliceDb.doc(`users/${BOB_UID}/themes/bob_theme`).get());
  await assertFails(
    aliceDb.doc(`users/${BOB_UID}/themes/bob_theme`).update({ name: "Hijacked" })
  );
  await assertFails(aliceDb.doc(`users/${BOB_UID}/preferences/settings`).get());
});

test("Preferences document enforces ownership, schema, and timestamp bounds", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = db.doc(`users/${ALICE_UID}/preferences/settings`);

  await assertSucceeds(ref.set(validPrefsPayload(ALICE_UID)));
  await assertSucceeds(ref.get());
  await assertFails(
    ref.set(validPrefsPayload(ALICE_UID, { updatedAt: new Date(Date.now() + 60000) }))
  );
  await assertFails(db.doc(`users/${ALICE_UID}/preferences/other`).set(validPrefsPayload(ALICE_UID)));
});
