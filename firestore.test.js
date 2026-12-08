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

function validProfilePayload(uid) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    displayName: "Alice Learner",
    email: "alice@example.com",
    primaryFocus: "BOTH",
    dailyGoalMinutes: 45,
    preferredTeachingMode: "DEEP_LEARNING",
    streakDays: 1,
    totalStudyMinutes: 30,
    onboardingDone: true,
    createdAt: now,
    updatedAt: now,
  };
}

function validJourneyPayload(uid) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    mode: "EXAM",
    title: "Calculus & Linear Algebra",
    subjectOrExam: "GATE CS Mathematics",
    currentLevel: "Intermediate",
    goalSummary: "Master core calculus and matrix eigenvalues for exam.",
    examDateLabel: "2027-02-10",
    targetScoreLabel: "Top 1%",
    dailyHours: 2.0,
    negativeMarkingRatio: 0.33,
    readinessScore: 42,
    masteryPercent: 25,
    totalTopics: 4,
    masteredTopics: 1,
    activeTopicId: "topic_1",
    createdAt: now,
    updatedAt: now,
  };
}

function validTopicPayload(uid, journeyId) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    journeyId,
    chapterIndex: 0,
    chapterTitle: "Foundations",
    orderIndex: 0,
    title: "Matrix Rank & Nullspace",
    summary: "Understand rank-nullity theorem and linear independence.",
    objectives: ["Compute row echelon form", "Apply rank-nullity theorem"],
    prerequisiteTitles: ["Linear Equations"],
    estimatedMinutes: 35,
    masteryState: "LEARNING",
    retentionScore: 0.5,
    accuracyPercent: 0,
    attemptsCount: 0,
    hintsUsedTotal: 0,
    consecutivePasses: 0,
    lastMisconception: "",
    nextReviewAtMs: Date.now() + 86400000,
    cachedLessonJson: "",
    createdAt: now,
    updatedAt: now,
  };
}

function validMessagePayload(uid, journeyId) {
  return {
    userId: uid,
    journeyId,
    topicId: "topic_1",
    topicTitle: "Matrix Rank & Nullspace",
    role: "USER",
    teachingMode: "SOCRATIC",
    content: "Why does row reduction preserve the nullspace?",
    createdAt: new Date(Date.now() - 1000),
  };
}

function validAttemptPayload(uid, journeyId) {
  return {
    userId: uid,
    journeyId,
    journeyTitle: "Calculus & Linear Algebra",
    topicId: "topic_1",
    topicTitle: "Matrix Rank & Nullspace",
    assessmentType: "TOPIC_CHECK",
    score: 4.0,
    maxScore: 5.0,
    accuracyPercent: 80,
    hintsUsed: 1,
    timeSpentSeconds: 185,
    misconceptions: ["Confused column space with row space"],
    feedbackSummary: "Strong grasp of pivot columns; review transpose basis.",
    aiGeneratedLabel: "AI-generated practice",
    createdAt: new Date(Date.now() - 1000),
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

test("Unauthenticated users cannot read or write any user collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("journeys").get()
  );
});

test("Owner can create and partially update profile; ghost fields and immutable mutations fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(profileRef.set(validProfilePayload(ALICE_UID)));
  await assertSucceeds(profileRef.get());

  await assertSucceeds(
    profileRef.update({
      dailyGoalMinutes: 60,
      preferredTeachingMode: "SOCRATIC",
      streakDays: 3,
      lastStudyDate: "2026-11-29",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject oversized lastStudyDate
  await assertFails(
    profileRef.update({
      lastStudyDate: "2026-11-29T00:00:00.000Z",
      updatedAt: new Date(Date.now() - 250),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    profileRef.update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject ghost field
  await assertFails(
    profileRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject future timestamp
  await assertFails(
    profileRef.update({
      dailyGoalMinutes: 90,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's journeys, topics, messages, and attempts", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID));
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("journeys")
      .doc("j_1")
      .set(validJourneyPayload(ALICE_UID));
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("journeys")
      .doc("j_1")
      .collection("topics")
      .doc("topic_1")
      .set(validTopicPayload(ALICE_UID, "j_1"));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("journeys").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("journeys")
      .doc("j_1")
      .collection("topics")
      .doc("topic_1")
      .update({ masteryState: "MASTERED", updatedAt: new Date(Date.now() - 500) })
  );
});

test("Owner batch-creates journey and topics, appends messages and immutable attempts, and rejects @DocumentId id keys", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const journeyRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("journeys")
    .doc("j_1");
  const topicRef = journeyRef.collection("topics").doc("topic_1");

  const batch = aliceDb.batch();
  batch.set(journeyRef, validJourneyPayload(ALICE_UID));
  batch.set(topicRef, validTopicPayload(ALICE_UID, "j_1"));
  await assertSucceeds(batch.commit());

  // List subcollections (matches Kotlin observeJourneys / observeTopics)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("journeys").get()
  );
  await assertSucceeds(journeyRef.collection("topics").get());

  // Update topic mastery evidence
  await assertSucceeds(
    topicRef.update({
      masteryState: "PROVISIONAL_MASTERY",
      retentionScore: 0.85,
      accuracyPercent: 90,
      attemptsCount: 1,
      consecutivePasses: 1,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Append tutor message & reject message update
  const msgRef = journeyRef.collection("messages").doc("msg_1");
  await assertSucceeds(msgRef.set(validMessagePayload(ALICE_UID, "j_1")));
  await assertFails(msgRef.update({ content: "Edited" }));

  // Append attempt & reject attempt update
  const attemptRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("attempts")
    .doc("att_1");
  await assertSucceeds(attemptRef.set(validAttemptPayload(ALICE_UID, "j_1")));
  await assertFails(attemptRef.update({ score: 5.0 }));

  // Reject @DocumentId `id` field in create payload
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("journeys")
      .doc("j_bad")
      .set({ ...validJourneyPayload(ALICE_UID), id: "j_bad" })
  );
});
