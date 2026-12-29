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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any user collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);
  await assertFails(db.collection(`users/${ALICE_UID}/transactions`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/accounts`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/goals`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/debts`).get());
  await assertFails(
    db.doc(`users/${ALICE_UID}/transactions/tx_1`).set({
      userId: ALICE_UID,
      date: "2026-12-28",
      txType: "EXPENSE",
      amount: 35000,
      category: "Makan & Minum",
      note: "Nasi Padang",
      accountId: "acc_bca",
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Owner can create, read, list, partially update, and delete transactions", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/transactions/tx_1`).set({
      userId: ALICE_UID,
      date: "2026-12-28",
      txType: "EXPENSE",
      amount: 50000,
      category: "Makan & Minum",
      note: "Kopi sore",
      accountId: "acc_bca",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(db.collection(`users/${ALICE_UID}/transactions`).get());
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/transactions/tx_1`).update({
      note: "Kopi dan roti",
      amount: 65000,
      updatedAt: updated,
    })
  );
  // Transfer with optional toAccountId
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/transactions/tx_trf`).set({
      userId: ALICE_UID,
      date: "2026-12-28",
      txType: "TRANSFER",
      amount: 250000,
      category: "Transfer",
      note: "Top up GoPay",
      accountId: "acc_bca",
      toAccountId: "acc_gopay",
      createdAt: created,
      updatedAt: created,
    })
  );
  // Reject immutable createdAt modification
  await assertFails(
    db.doc(`users/${ALICE_UID}/transactions/tx_1`).update({
      createdAt: updated,
      updatedAt: updated,
    })
  );
  // Reject ghost field / @DocumentId field inside document body
  await assertFails(
    db.doc(`users/${ALICE_UID}/transactions/tx_bad`).set({
      id: "tx_bad",
      userId: ALICE_UID,
      date: "2026-12-28",
      txType: "EXPENSE",
      amount: 10000,
      category: "Lainnya",
      note: "Bad",
      accountId: "acc_bca",
      createdAt: created,
      updatedAt: created,
    })
  );
  // Reject future timestamp
  await assertFails(
    db.doc(`users/${ALICE_UID}/transactions/tx_future`).set({
      userId: ALICE_UID,
      date: "2026-12-28",
      txType: "INCOME",
      amount: 100000,
      category: "Bonus",
      note: "Future",
      accountId: "acc_bca",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
  await assertSucceeds(db.doc(`users/${ALICE_UID}/transactions/tx_1`).delete());
});

test("Cross-user access is strictly denied across all collections", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.doc(`users/${BOB_UID}/accounts/acc_1`).set({
      userId: BOB_UID, name: "Bank Bob", kind: "KAS", openingBalance: 5000000, createdAt: past, updatedAt: past,
    });
    await adminDb.doc(`users/${BOB_UID}/goals/g_1`).set({
      userId: BOB_UID, name: "Darurat", target: 10000000, saved: 2000000, createdAt: past, updatedAt: past,
    });
    await adminDb.doc(`users/${BOB_UID}/debts/d_1`).set({
      userId: BOB_UID, name: "Kartu Kredit", balance: 1000000, monthlyDue: 500000, createdAt: past, updatedAt: past,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.doc(`users/${BOB_UID}/accounts/acc_1`).get());
  await assertFails(aliceDb.collection(`users/${BOB_UID}/accounts`).get());
  await assertFails(aliceDb.doc(`users/${BOB_UID}/goals/g_1`).update({ saved: 999, updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(aliceDb.doc(`users/${BOB_UID}/debts/d_1`).delete());
});

test("Owner can manage accounts, goals, and debts with strict validation", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(db.doc(`users/${ALICE_UID}/accounts/acc_bca`).set({
    userId: ALICE_UID, name: "Bank BCA", kind: "KAS", openingBalance: 10000000, createdAt: past, updatedAt: past,
  }));
  await assertFails(db.doc(`users/${ALICE_UID}/accounts/acc_bad`).set({
    userId: ALICE_UID, name: "Invalid Kind", kind: "CRYPTO", openingBalance: 0, createdAt: past, updatedAt: past,
  }));

  await assertSucceeds(db.doc(`users/${ALICE_UID}/goals/goal_1`).set({
    userId: ALICE_UID, name: "Dana Darurat", target: 45000000, saved: 10000000, createdAt: past, updatedAt: past,
  }));
  await assertSucceeds(db.doc(`users/${ALICE_UID}/goals/goal_1`).update({
    saved: 12000000, updatedAt: new Date(Date.now() - 1000),
  }));

  await assertSucceeds(db.doc(`users/${ALICE_UID}/debts/debt_1`).set({
    userId: ALICE_UID, name: "Cicilan Motor", balance: 8000000, monthlyDue: 850000, createdAt: past, updatedAt: past,
  }));
  await assertFails(db.doc(`users/${ALICE_UID}/debts/debt_neg`).set({
    userId: ALICE_UID, name: "Neg Debt", balance: -500, monthlyDue: 0, createdAt: past, updatedAt: past,
  }));
});
