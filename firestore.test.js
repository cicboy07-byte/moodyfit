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

function pastTime(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

// 1. Unauthenticated denial across all collections
test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastTime();

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("fitness_goals")
      .get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("meal_plans").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("period_logs").get()
  );
  await assertFails(
    unauthDb.collection("shared_posts").where("visibility", "==", "PUBLIC").get()
  );
  await assertFails(
    unauthDb.collection("shared_posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      postType: "FITNESS",
      title: "5k Run",
      summaryMetric: "5 / 5 km",
      caption: "Morning run",
      visibility: "PUBLIC",
      cheersCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

// 2. User profile CRUD & cross-user isolation
test("Owner can create and update UserProfile; cross-user access fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTime(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      dailyCalorieTarget: 2000,
      dailyProteinTarget: 120,
      averageCycleLength: 28,
      averagePeriodLength: 5,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyCalorieTarget: 2100,
      updatedAt: pastTime(1000),
    })
  );

  // Reject ghost field & immutable createdAt overwrite
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastTime(500),
      updatedAt: pastTime(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastTime(500),
    })
  );

  // Bob cannot read or write Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: pastTime(500),
    })
  );
});

// 3. FitnessGoal CRUD, validation, and isolation
test("Owner can manage FitnessGoals; invalid payloads & cross-user access fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTime(10000);

  const goalsRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("fitness_goals");

  await assertSucceeds(
    goalsRef.doc("goal_1").set({
      userId: ALICE_UID,
      title: "Morning Run",
      category: "CARDIO",
      targetValue: 30,
      currentValue: 15,
      unit: "min",
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(goalsRef.get());

  await assertSucceeds(
    goalsRef.doc("goal_1").update({
      currentValue: 30,
      completed: true,
      updatedAt: pastTime(1000),
    })
  );

  // Reject @DocumentId "id" inside body
  await assertFails(
    goalsRef.doc("goal_2").set({
      id: "goal_2",
      userId: ALICE_UID,
      title: "Bad ID",
      category: "STEPS",
      targetValue: 8000,
      currentValue: 0,
      unit: "steps",
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid category or future timestamp
  await assertFails(
    goalsRef.doc("goal_3").set({
      userId: ALICE_UID,
      title: "Invalid Category",
      category: "FLYING",
      targetValue: 10,
      currentValue: 0,
      unit: "min",
      completed: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );

  // Cross-user denial
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("fitness_goals")
      .get()
  );
});

// 4. MealPlan CRUD & optional field handling
test("Owner can manage MealPlans with optional notes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const mealsRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("meal_plans");
  const created = pastTime(10000);

  // Without optional notes
  await assertSucceeds(
    mealsRef.doc("meal_1").set({
      userId: ALICE_UID,
      title: "Matcha Chia Bowl",
      mealSlot: "BREAKFAST",
      dayLabel: "Today",
      calories: 420,
      proteinGrams: 22,
      carbsGrams: 48,
      fatsGrams: 16,
      completed: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // With optional notes
  await assertSucceeds(
    mealsRef.doc("meal_2").set({
      userId: ALICE_UID,
      title: "Salmon Quinoa Salad",
      mealSlot: "LUNCH",
      dayLabel: "Today",
      calories: 580,
      proteinGrams: 42,
      carbsGrams: 45,
      fatsGrams: 24,
      notes: "Extra lemon & avocado",
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject explicit null notes
  await assertFails(
    mealsRef.doc("meal_3").set({
      userId: ALICE_UID,
      title: "Null Notes",
      mealSlot: "DINNER",
      dayLabel: "Today",
      calories: 500,
      proteinGrams: 30,
      carbsGrams: 40,
      fatsGrams: 18,
      notes: null,
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(mealsRef.get());
});

// 5. PeriodLog strictly private CRUD
test("Owner can manage private PeriodLogs; other users strictly blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const periodRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("period_logs");
  const created = pastTime(10000);

  await assertSucceeds(
    periodRef.doc("log_1").set({
      userId: ALICE_UID,
      startDateEpochDay: 20420,
      flowIntensity: "MEDIUM",
      mood: "CALM",
      symptoms: ["Cramps", "Fatigue"],
      notes: "Warm herbal tea helped",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    periodRef.doc("log_1").update({
      endDateEpochDay: 20424,
      flowIntensity: "LIGHT",
      updatedAt: pastTime(1000),
    })
  );

  await assertSucceeds(periodRef.get());

  // Reject >8 symptoms
  await assertFails(
    periodRef.doc("log_2").set({
      userId: ALICE_UID,
      startDateEpochDay: 20425,
      flowIntensity: "LIGHT",
      mood: "TIRED",
      symptoms: ["1", "2", "3", "4", "5", "6", "7", "8", "9"],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Bob strictly denied
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("period_logs")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("period_logs")
      .doc("log_1")
      .get()
  );
});

// 6. SharedPosts community visibility, filtered queries & atomic cheer/uncheer
test("SharedPosts enforces filtered queries, author edits, and atomic cheers", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTime(10000);

  // Alice creates a PUBLIC post and a PRIVATE post
  await assertSucceeds(
    aliceDb.collection("shared_posts").doc("pub_post").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      postType: "FITNESS",
      title: "Completed 10k Steps",
      summaryMetric: "10,420 steps",
      caption: "Sunny lakeside walk!",
      visibility: "PUBLIC",
      cheersCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("shared_posts").doc("priv_post").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      postType: "WELLNESS",
      title: "Evening Wind Down",
      summaryMetric: "20 min stretch",
      caption: "Private journal milestone",
      visibility: "PRIVATE",
      cheersCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cannot create a post with pre-inflated cheersCount > 0
  await assertFails(
    aliceDb.collection("shared_posts").doc("cheated_post").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      postType: "FITNESS",
      title: "Fake Cheers",
      summaryMetric: "999",
      caption: "Cheating",
      visibility: "PUBLIC",
      cheersCount: 50,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Filtered queries succeed; unfiltered list query fails
  await assertSucceeds(
    bobDb.collection("shared_posts").where("visibility", "==", "PUBLIC").get()
  );
  await assertSucceeds(
    aliceDb.collection("shared_posts").where("authorId", "==", ALICE_UID).get()
  );
  await assertFails(bobDb.collection("shared_posts").get());

  // Bob cannot get Alice's PRIVATE post directly
  await assertFails(bobDb.collection("shared_posts").doc("priv_post").get());

  // Bob cannot arbitrarily edit Alice's post caption or spoof cheersCount without atomic batch
  await assertFails(
    bobDb.collection("shared_posts").doc("pub_post").update({
      caption: "Hijacked",
      updatedAt: pastTime(500),
    })
  );
  await assertFails(
    bobDb.collection("shared_posts").doc("pub_post").update({
      cheersCount: 1,
      updatedAt: pastTime(500),
    })
  );

  // Bob atomically cheers Alice's PUBLIC post using WriteBatch
  const cheerBatch = bobDb.batch();
  cheerBatch.set(
    bobDb.collection("users").doc(BOB_UID).collection("cheered_posts").doc("pub_post"),
    {
      userId: BOB_UID,
      postId: "pub_post",
      createdAt: pastTime(500),
    }
  );
  cheerBatch.update(bobDb.collection("shared_posts").doc("pub_post"), {
    cheersCount: 1,
    updatedAt: pastTime(500),
  });
  await assertSucceeds(cheerBatch.commit());

  // Bob atomically uncheers
  const uncheerBatch = bobDb.batch();
  uncheerBatch.delete(
    bobDb.collection("users").doc(BOB_UID).collection("cheered_posts").doc("pub_post")
  );
  uncheerBatch.update(bobDb.collection("shared_posts").doc("pub_post"), {
    cheersCount: 0,
    updatedAt: pastTime(200),
  });
  await assertSucceeds(uncheerBatch.commit());

  // Bob cannot delete Alice's post; Alice can
  await assertFails(bobDb.collection("shared_posts").doc("pub_post").delete());
  await assertSucceeds(aliceDb.collection("shared_posts").doc("pub_post").delete());
});

// 7. CompanionPet CRUD & cross-user isolation
test("Owner can manage CompanionPet; invalid stats & cross-user access fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTime(10000);
  const petRef = aliceDb.collection("users").doc(ALICE_UID).collection("companion_pet").doc("main");

  await assertSucceeds(
    petRef.set({
      userId: ALICE_UID,
      petName: "Mochi",
      species: "MOCHI_CAT",
      hunger: 75,
      energy: 80,
      happiness: 85,
      xp: 0,
      level: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    petRef.update({
      happiness: 95,
      xp: 20,
      updatedAt: pastTime(1000),
    })
  );

  // Reject out-of-range stat
  await assertFails(
    petRef.update({
      hunger: 150,
      updatedAt: pastTime(500),
    })
  );

  // Cross-user denial
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("companion_pet").doc("main").get()
  );
});

// 8. MoodSong CRUD & cross-user isolation
test("Owner can manage MoodSongs; invalid soundKey & cross-user access fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTime(10000);
  const songsRef = aliceDb.collection("users").doc(ALICE_UID).collection("songs");

  await assertSucceeds(
    songsRef.doc("song_1").set({
      userId: ALICE_UID,
      title: "Glacier Lo-Fi",
      artist: "MoodyFit Studio",
      moodTag: "CALM",
      soundKey: "GLACIER_LOFI",
      bpm: 82,
      favorite: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(songsRef.get());

  await assertSucceeds(
    songsRef.doc("song_1").update({
      favorite: false,
      updatedAt: pastTime(1000),
    })
  );

  await assertFails(
    songsRef.doc("song_2").set({
      userId: ALICE_UID,
      title: "Invalid Track",
      artist: "Unknown",
      moodTag: "CALM",
      soundKey: "FAKE_TRACK",
      bpm: 90,
      favorite: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("songs").get()
  );
});

