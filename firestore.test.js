const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validLibraryEntryPayload(now = new Date(Date.now() - 2000)) {
  return {
    mediaId: "movie_550",
    mediaType: "MOVIE",
    title: "Fight Club",
    creator: "David Fincher",
    overview: "An insomniac office worker forms an underground club.",
    releaseYear: "1999",
    posterUrl: "https://image.tmdb.org/t/p/w500/poster.jpg",
    backdropUrl: "https://image.tmdb.org/t/p/w780/backdrop.jpg",
    trailerUrl: "https://www.youtube.com/watch?v=SUXWAEX2jlg",
    communityRating: 8.4,
    genres: ["Drama", "Thriller"],
    platforms: ["Netflix", "Prime Video"],
    status: "WANT",
    favorite: true,
    releaseAlert: false,
    userRating: 4.5,
    priority: "HIGH",
    recommendedBy: "Carlos",
    personalNote: "Me dijo que el giro final es legendario.",
    moods: ["Intenso", "Nocturno"],
    progressCurrent: 0,
    progressTotal: 1,
    seasonCurrent: 1,
    rewatchCount: 0,
    estimatedMinutes: 139,
    customListIds: ["list_classics"],
    releaseDateLabel: "1999",
    createdAt: now,
    updatedAt: now,
  };
}

function validCustomListPayload(now = new Date(Date.now() - 2000)) {
  return {
    name: "Imprescindibles Sci-Fi",
    description: "Películas, libros y juegos cyberpunk recomendados.",
    accentHex: "#F5A623",
    iconKey: "star",
    mediaFilter: "ALL",
    createdAt: now,
    updatedAt: now,
  };
}

function validPreferencesPayload(now = new Date(Date.now() - 2000)) {
  return {
    subscribedPlatforms: ["Netflix", "Prime Video", "Spotify", "Steam"],
    regionCode: "ES",
    themeMode: "DARK",
    releaseNotificationsEnabled: true,
    createdAt: now,
    updatedAt: now,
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

test("Unauthenticated users cannot read or write any boxMedia collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).collection("libraryItems").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("libraryItems").doc("movie_550").set(validLibraryEntryPayload())
  );
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("customLists").doc("list_1").set(validCustomListPayload())
  );
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("preferences").doc("profile").set(validPreferencesPayload())
  );
});

test("Owner can create, list, partially update, and delete library items; invalid payloads fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = aliceDb.collection("users").doc(ALICE_UID).collection("libraryItems").doc("movie_550");

  await assertSucceeds(ref.set(validLibraryEntryPayload()));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("libraryItems").get());

  // Partial update mirroring Kotlin repository update
  await assertSucceeds(
    ref.update({
      status: "COMPLETED",
      userRating: 5.0,
      personalNote: "Obra maestra absoluta.",
      recommendedBy: "Carlos",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost/shadow field injection
  await assertFails(
    ref.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    ref.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject immutable mediaId mutation
  await assertFails(
    ref.update({
      mediaId: "movie_999",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject @DocumentId "id" field on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("libraryItems").doc("movie_551").set({
      ...validLibraryEntryPayload(),
      id: "movie_551",
    })
  );

  // Reject future timestamp spoofing
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("libraryItems").doc("movie_552").set(
      validLibraryEntryPayload(new Date(Date.now() + 120000))
    )
  );

  // Reject out-of-bounds rating
  await assertFails(
    ref.update({
      userRating: 9.5,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  await assertSucceeds(ref.delete());
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's data", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).collection("libraryItems").doc("movie_550").set(validLibraryEntryPayload());
    await db.collection("users").doc(ALICE_UID).collection("customLists").doc("list_1").set(validCustomListPayload());
    await db.collection("users").doc(ALICE_UID).collection("preferences").doc("profile").set(validPreferencesPayload());
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("libraryItems").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("libraryItems").doc("movie_550").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("libraryItems").doc("movie_550").update({
      favorite: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("customLists").doc("list_1").delete());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("preferences").doc("profile").get());
});

test("Owner can manage customLists and preferences with strict schema bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const listRef = aliceDb.collection("users").doc(ALICE_UID).collection("customLists").doc("list_scifi");
  const prefRef = aliceDb.collection("users").doc(ALICE_UID).collection("preferences").doc("profile");

  await assertSucceeds(listRef.set(validCustomListPayload()));
  await assertSucceeds(listRef.update({ name: "Top Sci-Fi 2026", updatedAt: new Date(Date.now() - 400) }));
  await assertFails(listRef.update({ name: "", updatedAt: new Date(Date.now() - 300) }));

  await assertSucceeds(prefRef.set(validPreferencesPayload()));
  await assertSucceeds(
    prefRef.update({
      themeMode: "LIGHT",
      subscribedPlatforms: ["Netflix", "Filmin", "Steam"],
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertFails(
    prefRef.update({
      themeMode: "NEON_INVALID",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});
