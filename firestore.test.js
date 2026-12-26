const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_trader_01";
const BOB_UID = "bob_trader_02";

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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any PulseTrade collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("watchlist").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("profile").doc("account").set({
      userId: ALICE_UID,
      cashBalance: 100000,
      startingCash: 100000,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("trades").get());
});

test("Owner can initialize, read, and update paper account profile; immutable fields protected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const accountRef = aliceDb.collection("users").doc(ALICE_UID).collection("profile").doc("account");

  await assertSucceeds(
    accountRef.set({
      userId: ALICE_UID,
      cashBalance: 100000,
      startingCash: 100000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(accountRef.get());
  await assertSucceeds(
    accountRef.update({
      cashBalance: 94250.5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject mutating startingCash or negative cashBalance or ghost field
  await assertFails(accountRef.update({ startingCash: 500000, updatedAt: new Date(Date.now() - 500) }));
  await assertFails(accountRef.update({ cashBalance: -10, updatedAt: new Date(Date.now() - 500) }));
  await assertFails(accountRef.update({ isAdmin: true, updatedAt: new Date(Date.now() - 500) }));

  // Reject wrong docId
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("profile").doc("other").set({
      userId: ALICE_UID,
      cashBalance: 100000,
      startingCash: 100000,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Owner can manage watchlist items with optional targets and notes; rejects bad payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const nvdaRef = aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").doc("NVDA");

  // Empty list allowed
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").get());

  // Create without optional keys
  await assertSucceeds(
    nvdaRef.set({
      userId: ALICE_UID,
      ticker: "NVDA",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Update with optional target prices and note
  await assertSucceeds(
    nvdaRef.update({
      targetBuyPrice: 128.5,
      targetSellPrice: 162.0,
      note: "Wait for RSI dip pullback near SMA 20",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject @DocumentId 'id' field, future timestamp, oversized note, mismatched ticker
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").doc("AAPL").set({
      id: "AAPL",
      userId: ALICE_UID,
      ticker: "AAPL",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").doc("MSFT").set({
      userId: ALICE_UID,
      ticker: "AAPL",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").doc("AMD").set({
      userId: ALICE_UID,
      ticker: "AMD",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
  await assertFails(nvdaRef.update({ note: "x".repeat(250), updatedAt: new Date(Date.now() - 500) }));
  await assertSucceeds(nvdaRef.delete());
});

test("Owner can manage holdings and append immutable trades", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const holdingRef = aliceDb.collection("users").doc(ALICE_UID).collection("holdings").doc("AAPL");

  await assertSucceeds(
    holdingRef.set({
      userId: ALICE_UID,
      ticker: "AAPL",
      shares: 10,
      avgCost: 224.5,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    holdingRef.update({
      shares: 15,
      avgCost: 226.1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(holdingRef.update({ shares: 0, updatedAt: new Date(Date.now() - 500) }));

  const tradeRef = aliceDb.collection("users").doc(ALICE_UID).collection("trades").doc("trade_001");
  await assertSucceeds(
    tradeRef.set({
      userId: ALICE_UID,
      ticker: "AAPL",
      side: "BUY",
      shares: 10,
      price: 224.5,
      totalValue: 2245.0,
      signalAtTrade: "STRONG_BUY",
      note: "Golden cross entry",
      createdAt: created,
    })
  );
  // Matches repository orderBy createdAt desc query
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("trades").orderBy("createdAt", "desc").get()
  );
  // Trades are immutable on update
  await assertFails(tradeRef.update({ price: 1.0 }));
  // Invalid enum rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("trades").doc("trade_bad").set({
      userId: ALICE_UID,
      ticker: "AAPL",
      side: "SHORT",
      shares: 10,
      price: 224.5,
      totalValue: 2245.0,
      signalAtTrade: "STRONG_BUY",
      createdAt: created,
    })
  );
});

test("Cross-user access is strictly denied across all collections", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const bobDb = ctx.firestore();
    await bobDb.collection("users").doc(BOB_UID).collection("profile").doc("account").set({
      userId: BOB_UID,
      cashBalance: 98000,
      startingCash: 100000,
      createdAt: created,
      updatedAt: created,
    });
    await bobDb.collection("users").doc(BOB_UID).collection("watchlist").doc("TSLA").set({
      userId: BOB_UID,
      ticker: "TSLA",
      createdAt: created,
      updatedAt: created,
    });
    await bobDb.collection("users").doc(BOB_UID).collection("holdings").doc("TSLA").set({
      userId: BOB_UID,
      ticker: "TSLA",
      shares: 5,
      avgCost: 310,
      createdAt: created,
      updatedAt: created,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("profile").doc("account").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("watchlist").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("holdings").doc("TSLA").delete());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("trades").get());
});
