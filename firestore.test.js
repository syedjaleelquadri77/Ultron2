const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_ultron_123";
const BOB_UID = "bob_ultron_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, ts = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    displayName: "Alex Mercer",
    memoryEnabled: false,
    voiceGender: "female",
    speechSpeed: 1.0,
    languageCode: "en-US",
    themeMode: "obsidian",
    autoTalkBack: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validConversationPayload(uid, ts = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    title: "Neural Design Session",
    mode: "chat",
    lastMessagePreview: "Hello, I'm ULTRON.",
    messageCount: 1,
    pinned: false,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validMessagePayload(uid, convId, ts = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    conversationId: convId,
    role: "assistant",
    content: "Hello, I'm ULTRON. How can I help you?",
    mode: "chat",
    reaction: "",
    sources: [{ title: "Android Developers", url: "https://developer.android.com" }],
    createdAt: ts,
    updatedAt: ts,
  };
}

function validMemoryPayload(uid, ts = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    category: "preference",
    content: "Prefers concise Kotlin explanations with Jetpack Compose examples.",
    approved: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validTaskPayload(uid, ts = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    title: "Prepare morning standup briefing",
    notes: "Review sprint tasks and metrics",
    category: "reminder",
    dueLabel: "Tomorrow 9:00 AM",
    completed: false,
    createdAt: ts,
    updatedAt: ts,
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

test("Unauthenticated users cannot read or write any ULTRON collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("conversations").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("memories").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("assistantTasks").get()
  );
});

test("Owner can create, read, update, and delete own UserProfile; cross-user and ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Partial update allowed keys
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      memoryEnabled: true,
      voiceGender: "male",
      speechSpeed: 1.25,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      memoryEnabled: false,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject ghost field (Shadow Update Test)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Root users list denied
  await assertFails(aliceDb.collection("users").get());
});

test("Conversations and messages enforce ownership, parent existence, reactions, and rename updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const convRef = aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1");

  // Orphaned message creation before parent conversation exists must fail
  await assertFails(
    convRef.collection("messages").doc("msg_orphan").set(validMessagePayload(ALICE_UID, "conv_1"))
  );

  // Create parent conversation
  await assertSucceeds(convRef.set(validConversationPayload(ALICE_UID)));

  // Reject unexpected @DocumentId 'id' field on conversation create
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("conversations")
      .doc("conv_bad")
      .set({
        id: "conv_bad",
        ...validConversationPayload(ALICE_UID),
      })
  );

  // Rename conversation
  await assertSucceeds(
    convRef.update({
      title: "Renamed ULTRON Chat",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Create message under existing conversation
  const msgRef = convRef.collection("messages").doc("msg_1");
  await assertSucceeds(msgRef.set(validMessagePayload(ALICE_UID, "conv_1")));

  // React to message
  await assertSucceeds(
    msgRef.update({
      reaction: "🔥",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Update assistant regenerated content
  await assertSucceeds(
    msgRef.update({
      content: "Regenerated ULTRON response with clean Markdown.",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // List own conversations and messages
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").get()
  );
  await assertSucceeds(convRef.collection("messages").get());

  // Cross-user read/list/delete denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("conversations").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1").collection("messages").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1").delete()
  );

  // Owner can delete message and conversation
  await assertSucceeds(msgRef.delete());
  await assertSucceeds(convRef.delete());
});

test("Memories and AssistantTasks enforce owner isolation, schema limits, and partial updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const memRef = aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_1");
  await assertSucceeds(memRef.set(validMemoryPayload(ALICE_UID)));
  await assertSucceeds(
    memRef.update({
      category: "work",
      content: "Works as an Android engineer building Compose apps.",
      approved: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("memories").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("memories").get());

  // Invalid memory category fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_bad").set({
      ...validMemoryPayload(ALICE_UID),
      category: "invalid_cat",
    })
  );

  const taskRef = aliceDb.collection("users").doc(ALICE_UID).collection("assistantTasks").doc("task_1");
  await assertSucceeds(taskRef.set(validTaskPayload(ALICE_UID)));
  await assertSucceeds(
    taskRef.update({
      completed: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("assistantTasks").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("assistantTasks").doc("task_1").delete()
  );
  await assertSucceeds(taskRef.delete());
  await assertSucceeds(memRef.delete());
});
