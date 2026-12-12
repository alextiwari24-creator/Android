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

function validDevicePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    name: "Pixel 9 Pro Cloud",
    modelPreset: "PIXEL_9_PRO",
    apiLevel: 35,
    androidVersion: "15",
    screenWidth: 1080,
    screenHeight: 2400,
    ramGb: 8,
    storageGb: 128,
    mode: "LOCAL_SANDBOX",
    remoteUrl: "",
    wallpaperStyle: "AURORA",
    darkMode: true,
    lastState: "STOPPED",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validMacroPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    title: "Android Build Props",
    command: "getprop ro.build.version.release",
    category: "SYSTEM",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validNotePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    title: "ADB Debug Checklist",
    content: "Check surfaceflinger and wm density.",
    deviceName: "Pixel 9 Pro Cloud",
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write devices, macros, or notes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/devices`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/devices`).doc("dev_1").set(validDevicePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/macros`).doc("mac_1").set(validMacroPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/notes`).doc("note_1").set(validNotePayload(ALICE_UID))
  );
});

test("Owner can list empty subcollections and create, update, delete valid VirtualDevice", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Empty collection list succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("devices").get());

  // Valid create (no @DocumentId 'id' key)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("devices").doc("dev_1").set(validDevicePayload(ALICE_UID))
  );

  // Valid partial update preserving createdAt and userId
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("devices").doc("dev_1").update({
      lastState: "RUNNING",
      darkMode: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field / @DocumentId 'id' field on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("devices").doc("dev_2").set(
      validDevicePayload(ALICE_UID, { id: "dev_2" })
    )
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("devices").doc("dev_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("devices").doc("dev_3").set(
      validDevicePayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) })
    )
  );

  // Reject invalid enum or bounds
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("devices").doc("dev_4").set(
      validDevicePayload(ALICE_UID, { apiLevel: 99 })
    )
  );

  // Valid delete
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("devices").doc("dev_1").delete()
  );
});

test("Owner can create, update, and delete valid ShellMacro and EmulatorNote", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("macros").doc("mac_1").set(validMacroPayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("macros").doc("mac_1").update({
      command: "uname -a",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").set(validNotePayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").update({
      content: "Updated diagnostic note",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user access to devices, macros, and notes is denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const bobDb = ctx.firestore();
    await bobDb.collection("users").doc(BOB_UID).collection("devices").doc("bob_dev").set(validDevicePayload(BOB_UID));
    await bobDb.collection("users").doc(BOB_UID).collection("macros").doc("bob_mac").set(validMacroPayload(BOB_UID));
    await bobDb.collection("users").doc(BOB_UID).collection("notes").doc("bob_note").set(validNotePayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("devices").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("devices").doc("bob_dev").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("devices").doc("bob_dev").update({
      name: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("macros").doc("bob_mac").delete());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("notes").doc("bob_note").get());
});
