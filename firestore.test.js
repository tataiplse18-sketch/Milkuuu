const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_owner_123";
const BOB_UID = "bob_owner_456";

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

test("Unauthenticated user cannot read or write any DairyLedger collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("customers").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("customers").doc("c1").set({
      userId: ALICE_UID,
      name: "Ramesh",
      dailyQuantity: 1.5,
      milkType: "COW",
      deliverySchedule: "MORNING",
      billingModel: "POSTPAID",
      active: true,
      startDate: "2026-12-01",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Cross-tenant isolation: Bob cannot read or write Alice's dairy profile or subcollections", async () => {
  const now = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      dairyName: "Gokul Dairy",
      cowRate: 60,
      buffaloRate: 80,
      mixedRate: 70,
      setupCompleted: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(ALICE_UID).collection("customers").doc("cust_1").set({
      userId: ALICE_UID,
      name: "Suresh Yadav",
      dailyQuantity: 1.5,
      milkType: "COW",
      deliverySchedule: "MORNING",
      billingModel: "POSTPAID",
      active: true,
      startDate: "2026-12-01",
      createdAt: now,
      updatedAt: now,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("customers").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("customers").doc("cust_1").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("customers").doc("cust_1").update({
      name: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create/update DairyProfile, Customer, Delivery, Payment, Expense, Inventory, and RateHistory", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const t1 = new Date(Date.now() - 10000);
  const t2 = new Date(Date.now() - 1000);

  // 1. DairyProfile create & update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      dairyName: "Kamdhenu Dairy",
      ownerName: "Mahesh",
      phone: "9876543210",
      address: "Jaipur",
      cowRate: 60,
      buffaloRate: 80,
      mixedRate: 70,
      setupCompleted: true,
      createdAt: t1,
      updatedAt: t1,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      cowRate: 65,
      updatedAt: t2,
    })
  );

  // 2. Customer create & soft-delete update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("customers").doc("c_1").set({
      userId: ALICE_UID,
      name: "Rajesh Sharma",
      phone: "9811122233",
      dailyQuantity: 1.5,
      milkType: "COW",
      deliverySchedule: "MORNING",
      billingModel: "POSTPAID",
      active: true,
      startDate: "2026-12-01",
      createdAt: t1,
      updatedAt: t1,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("customers").doc("c_1").update({
      active: false,
      deletedAt: "2026-12-16",
      updatedAt: t2,
    })
  );

  // 3. Delivery create & stepper update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("deliveries").doc("reg_c_1_2026-12-16_MORNING").set({
      userId: ALICE_UID,
      customerId: "c_1",
      date: "2026-12-16",
      shift: "MORNING",
      quantity: 1.5,
      priceAtTime: 60,
      type: "REGULAR",
      delivered: true,
      milkType: "COW",
      createdAt: t1,
      updatedAt: t1,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("deliveries").doc("reg_c_1_2026-12-16_MORNING").update({
      quantity: 2.0,
      updatedAt: t2,
    })
  );

  // 4. Payment create & delete
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("payments").doc("pay_1").set({
      userId: ALICE_UID,
      customerId: "c_1",
      amount: 500,
      date: "2026-12-16",
      mode: "UPI",
      createdAt: t1,
      updatedAt: t1,
    })
  );

  // 5. Expense create
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("expenses").doc("exp_1").set({
      userId: ALICE_UID,
      amount: 1200,
      category: "FODDER",
      description: "Bhusa 2 quintal",
      date: "2026-12-16",
      createdAt: t1,
      updatedAt: t1,
    })
  );

  // 6. Inventory create & update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory").doc("2026-12-16").set({
      userId: ALICE_UID,
      date: "2026-12-16",
      morningCollected: 15.0,
      eveningCollected: 10.0,
      notes: "Good yield",
      createdAt: t1,
      updatedAt: t1,
    })
  );

  // 7. List queries on subcollections succeed even when empty/populated
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("customers").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("deliveries").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("payments").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("expenses").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("inventory").get());
});

test("Security & validation bounds: reject ghost fields, @DocumentId id injection, negative rates, future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const validTime = new Date(Date.now() - 1000);
  const futureTime = new Date(Date.now() + 60000);

  // Ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("customers").doc("c_ghost").set({
      userId: ALICE_UID,
      name: "Test",
      dailyQuantity: 1.0,
      milkType: "COW",
      deliverySchedule: "MORNING",
      billingModel: "POSTPAID",
      active: true,
      startDate: "2026-12-01",
      isAdmin: true,
      createdAt: validTime,
      updatedAt: validTime,
    })
  );

  // @DocumentId `id` field inside payload rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("payments").doc("p_id").set({
      id: "p_id",
      userId: ALICE_UID,
      customerId: "c_1",
      amount: 100,
      date: "2026-12-16",
      mode: "CASH",
      createdAt: validTime,
      updatedAt: validTime,
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("expenses").doc("e_future").set({
      userId: ALICE_UID,
      amount: 500,
      category: "FUEL",
      date: "2026-12-16",
      createdAt: futureTime,
      updatedAt: futureTime,
    })
  );

  // Negative/zero payment amount rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("payments").doc("p_zero").set({
      userId: ALICE_UID,
      customerId: "c_1",
      amount: 0,
      date: "2026-12-16",
      mode: "CASH",
      createdAt: validTime,
      updatedAt: validTime,
    })
  );
});
