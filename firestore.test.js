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
    name: "Liquid Prism",
    folder: "Liquid Glass",
    seedHex: "#2EB8FF",
    secondaryHex: "#6C7DF7",
    tertiaryHex: "#22D3B6",
    harmonyMode: "VIBRANT",
    darkModeOption: "DARK",
    amoledBlack: false,
    contrastLevel: 0.55,
    fontPairingId: "OUTFIT_PURE",
    fontScale: 1.0,
    iconPackStyle: "LIQUID_GLASS",
    iconShape: "SQUIRCLE",
    osDesignStyle: "REALME_LIQUID_GLASS",
    liquidGlassEnabled: true,
    wallpaperId: "wall_aurora",
    wallpaperEffect: "LIQUID_GLASS_CAUSTICS",
    effectIntensity: 0.65,
    effectSpeed: 0.6,
    wallpaperDim: 0.12,
    fingerprintAnimId: "fp_001",
    fingerprintSoundEnabled: true,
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
    preferredDeviceBrand: "realme",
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

test("Owner can create, list, update, and delete themes and photo URIs are blocked", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = db.doc(`users/${ALICE_UID}/themes/vt_001`);

  await assertSucceeds(ref.set(validThemePayload(ALICE_UID)));
  await assertSucceeds(
    db.collection(`users/${ALICE_UID}/themes`).orderBy("updatedAt", "desc").get()
  );

  await assertSucceeds(
    ref.update({
      name: "Dune Sci-Fi",
      folder: "Sci-Fi",
      seedHex: "#E07A5F",
      amoledBlack: true,
      osDesignStyle: "MOTOROLA_HELLO_UI",
      wallpaperEffect: "STARDUST_PARALLAX",
      fingerprintAnimId: "fp_042",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/themes/vt_nokia`).set(
      validThemePayload(ALICE_UID, {
        name: "Nokia Pure Nordic",
        osDesignStyle: "NOKIA_PURE_NORDIC",
        fontPairingId: "SYSTEM_DEFAULT",
        seedHex: "#0091EA",
      })
    )
  );

  // Reject storing local user photo URI in Firestore
  await assertFails(
    ref.update({
      customWallpaperUri: "content://media/picker/0/com.android.providers.media.photopicker/media/123",
      updatedAt: new Date(Date.now() - 400),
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
