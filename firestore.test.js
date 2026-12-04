const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_store_owner";
const BOB_UID = "bob_other_owner";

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

test("Unauthenticated user: cannot read or write any store collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/products`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/transactions`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/customers`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/suppliers`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/store_config`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/devices`).get());
  await assertFails(unauthDb.doc("app_config/android").get());
});

test("Product CRUD in Guaraníes & security bounds: owner succeeds, ghost/invalid/cross-user fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);
  const nowMs = Date.now() - 5000;

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/products`).doc("prod_1").set({
      userId: ALICE_UID,
      name: "Cubeta de huevo 30u",
      barcode: "7840001",
      category: "ALMACEN",
      description: "Cubeta fresca",
      unit: "BOX",
      salePrice: 38000,
      costPrice: 28000,
      stock: 20,
      minStock: 4,
      suggestedImageKey: "huevo",
      entryDateMillis: nowMs,
      clientUpdatedAtMillis: nowMs,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid partial stock decrement
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/products`).doc("prod_1").update({
      stock: 19,
      clientUpdatedAtMillis: Date.now() - 1000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost `id` field
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/products`).doc("prod_2").set({
      id: "prod_2",
      userId: ALICE_UID,
      name: "Arroz 1kg",
      barcode: "",
      category: "ALMACEN",
      description: "",
      unit: "KG",
      salePrice: 10000,
      costPrice: 7000,
      stock: 10,
      minStock: 2,
      suggestedImageKey: "cat_almacen",
      entryDateMillis: nowMs,
      clientUpdatedAtMillis: nowMs,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject future timestamp spoofing
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/products`).doc("prod_3").set({
      userId: ALICE_UID,
      name: "Coca-Cola 2L",
      barcode: "",
      category: "COSAS_FRIAS",
      description: "",
      unit: "UNID",
      salePrice: 15000,
      costPrice: 11000,
      stock: 12,
      minStock: 4,
      suggestedImageKey: "bebida_fria",
      entryDateMillis: nowMs,
      clientUpdatedAtMillis: nowMs,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection(`users/${ALICE_UID}/products`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/products`).doc("prod_1").delete());
});

test("Transactions, Customers, Suppliers, Audit, Config & Devices parity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);
  const nowMs = Date.now() - 5000;

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/customers`).doc("cust_1").set({
      userId: ALICE_UID,
      name: "Doña Rosa",
      phone: "0981123456",
      documentId: "3456789",
      totalDebt: 150000,
      clientUpdatedAtMillis: nowMs,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/suppliers`).doc("sup_1").set({
      userId: ALICE_UID,
      name: "Distribuidora Central",
      phone: "021555111",
      address: "Ruta 2 Km 15",
      suppliedProductsNote: "Bebidas y lácteos",
      totalDebt: 1000000,
      clientUpdatedAtMillis: nowMs,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/transactions`).doc("tx_1").set({
      userId: ALICE_UID,
      type: "SALE",
      totalAmount: 150000,
      discountAmount: 0,
      cashReceived: 200000,
      costTotal: 110000,
      paymentMethod: "CASH",
      description: "2x Cubeta de huevo",
      itemsJson: "[]",
      itemCount: 2,
      isReturned: false,
      clientCreatedAtMillis: nowMs,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/transactions`).doc("tx_1").update({
      isReturned: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/audit_logs`).doc("log_1").set({
      userId: ALICE_UID,
      action: "SALE_COMPLETED",
      title: "Venta Efectivo: ₲ 150.000",
      description: "2x Cubeta de huevo",
      relatedId: "tx_1",
      clientCreatedAtMillis: nowMs,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/store_config`).doc("main").set({
      userId: ALICE_UID,
      storeName: "Ñande Mercadito",
      storeRuc: "80012345-6",
      defaultTicketWidth: "80mm",
      ticketFooter: "¡Gracias por su preferencia!",
      currencyCode: "PYG",
      currencyMigrationReviewed: true,
      useDarkTheme: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/store_config`).doc("app_release").set({
      userId: ALICE_UID,
      latestVersionCode: 300,
      latestVersionName: "3.0.0",
      releaseNotes: "Actualización mayor",
      downloadUrl: "https://example.com/nande-mercadito-v3.apk",
      mandatoryUpdate: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/devices`).doc("dev_android_1").set({
      userId: ALICE_UID,
      platform: "ANDROID",
      deviceName: "Samsung Galaxy A54",
      userName: "Daisy Mabel",
      appVersionName: "2.0.1",
      appVersionCode: 201,
      isOnline: true,
      syncStatus: "SYNCED",
      lastSeenAtMillis: nowMs,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Signed-in user can read global app_config/android, cannot write
  await assertSucceeds(aliceDb.doc("app_config/android").get());
  await assertFails(aliceDb.doc("app_config/android").set({ latestVersionCode: 99 }));

  // Cross-user isolation
  await assertFails(bobDb.collection(`users/${ALICE_UID}/store_config`).doc("main").get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/devices`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/suppliers`).get());
});

test("Presentations JSON, transaction operationId, and quick templates sync rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);
  const nowMs = Date.now() - 5000;

  const presentationsJson = JSON.stringify([
    { id: "pres_huevo_cubeta", name: "Una cubeta (30 unidades)", unitsEquivalent: 30, salePrice: 36000, barcode: "", isDefault: true },
    { id: "pres_huevo_unidad", name: "Por unidad", unitsEquivalent: 1, salePrice: 1500, barcode: "", isDefault: false },
  ]);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/products`).doc("prod_huevo").set({
      userId: ALICE_UID,
      name: "Huevo",
      barcode: "",
      category: "ALMACEN",
      description: "",
      unit: "UNID",
      salePrice: 1500,
      costPrice: 900,
      stock: 300,
      minStock: 30,
      suggestedImageKey: "huevo",
      presentationsJson,
      entryDateMillis: nowMs,
      clientUpdatedAtMillis: nowMs,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject oversized presentationsJson (> 30000 chars)
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/products`).doc("prod_huevo_bad").set({
      userId: ALICE_UID,
      name: "Huevo",
      barcode: "",
      category: "ALMACEN",
      description: "",
      unit: "UNID",
      salePrice: 1500,
      costPrice: 900,
      stock: 300,
      minStock: 30,
      suggestedImageKey: "huevo",
      presentationsJson: "x".repeat(30005),
      entryDateMillis: nowMs,
      clientUpdatedAtMillis: nowMs,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Transaction with operationId idempotency key succeeds
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/transactions`).doc("tx_op_1").set({
      userId: ALICE_UID,
      type: "SALE",
      totalAmount: 36000,
      discountAmount: 0,
      costTotal: 27000,
      paymentMethod: "CASH",
      description: "Venta: 1x Huevo (Una cubeta)",
      itemsJson: "[]",
      itemCount: 1,
      operationId: "op-uuid-1234",
      isReturned: false,
      clientCreatedAtMillis: nowMs,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Custom quick template with presentationsJson succeeds
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/custom_quick_templates`).doc("tpl_1").set({
      userId: ALICE_UID,
      name: "Huevo Casero",
      category: "ALMACEN",
      unit: "UNID",
      suggestedImageKey: "huevo",
      defaultSalePrice: 1500,
      defaultCostPrice: 900,
      defaultStock: 300,
      defaultMinStock: 30,
      presentationsJson,
      clientCreatedAtMillis: nowMs,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

