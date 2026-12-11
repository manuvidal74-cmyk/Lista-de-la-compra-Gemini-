const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_google_uid_123";
const BOB_UID = "bob_google_uid_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write stores or items", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("stores").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("items").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("stores").doc("store_1").set({
      userId: ALICE_UID,
      name: "Mercadona",
      category: "SUPERMARKET",
      colorKey: "EMERALD",
      note: "",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can create, update, list, and delete stores and shopping items", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // Create store (no id field)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("stores").doc("store_1").set({
      userId: ALICE_UID,
      name: "Mercadona",
      category: "SUPERMARKET",
      colorKey: "EMERALD",
      note: "Compra semanal",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Update store (mutable fields only)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("stores").doc("store_1").update({
      name: "Mercadona Centro",
      category: "SUPERMARKET",
      colorKey: "TEAL",
      note: "Pasillo 3",
      updatedAt: updated,
    })
  );

  // Create item linked to existing store
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("items").doc("item_1").set({
      userId: ALICE_UID,
      storeId: "store_1",
      name: "Leche entera",
      quantity: "6 L",
      aisle: "Lácteos",
      note: "Sin lactosa",
      checked: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Toggle checked state
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("items").doc("item_1").update({
      checked: true,
      updatedAt: updated,
    })
  );

  // Edit item details
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("items").doc("item_1").update({
      name: "Leche semidesnatada",
      quantity: "4 L",
      aisle: "Lácteos",
      note: "",
      checked: false,
      updatedAt: updated,
    })
  );

  // List queries matching Repository
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("stores").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("items").get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("items").where("storeId", "==", "store_1").get()
  );

  // Delete item and store
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("items").doc("item_1").delete());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("stores").doc("store_1").delete());
});

test("Cross-user access, orphaned items, shadow fields, and immutable mutations fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("stores").doc("store_1").set({
      userId: ALICE_UID,
      name: "Lidl",
      category: "SUPERMARKET",
      colorKey: "COBALT",
      note: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Bob cannot read or write Alice's stores or items
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("stores").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("stores").doc("store_1").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("stores").doc("store_1").update({
      name: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cannot create item referencing non-existent store
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("items").doc("item_orphan").set({
      userId: ALICE_UID,
      storeId: "missing_store",
      name: "Pan",
      quantity: "",
      aisle: "",
      note: "",
      checked: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cannot inject @DocumentId `id` field or ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("stores").doc("store_shadow").set({
      id: "store_shadow",
      userId: ALICE_UID,
      name: "Shadow Store",
      category: "OTHER",
      colorKey: "AMBER",
      note: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cannot mutate createdAt or use future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("stores").doc("store_1").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("stores").doc("store_2").set({
      userId: ALICE_UID,
      name: "Future Store",
      category: "OTHER",
      colorKey: "AMBER",
      note: "",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Owner can manage custom aisles, habitual items, and user config with cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // User config
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("meta").doc("config").set({
      userId: ALICE_UID,
      aislesInitialized: true,
      habitualsInitialized: true,
      updatedAt: created,
    })
  );

  // Create and update custom aisle
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("aisles").doc("aisle_1").set({
      userId: ALICE_UID,
      name: "Lácteos y huevos",
      colorKey: "COBALT",
      sortOrder: 0,
      baseKey: "Lácteos",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("aisles").doc("aisle_1").update({
      sortOrder: 2,
      updatedAt: updated,
    })
  );

  // Create and update habitual item
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habitualItems").doc("hab_1").set({
      userId: ALICE_UID,
      name: "Leche semidesnatada",
      quantity: "6 L",
      aisle: "Lácteos y huevos",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habitualItems").doc("hab_1").update({
      name: "Leche entera",
      quantity: "6 L",
      aisle: "Lácteos y huevos",
      updatedAt: updated,
    })
  );

  // Bob cannot read or write Alice's aisles, habituals, or config
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("aisles").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("habitualItems").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("meta").doc("config").get());
});

