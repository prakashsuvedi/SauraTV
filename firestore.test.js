const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_001";
const ADMIN_EMAIL = "prakashsuvedi@gmail.com";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validStreamPayload(ownerId, overrides = {}) {
  const nowPast = new Date(Date.now() - 2000);
  return {
    ownerId,
    title: "NASA UHD Live",
    sourceType: "LIVE_TV",
    streamUrl: "https://ntv1.akamaized.net/hls/live/2014075/NASA-NTV1-HLS/master.m3u8",
    countryCode: "US",
    countryName: "United States",
    flagEmoji: "🇺🇸",
    category: "Science",
    language: "English",
    audioLanguages: "English",
    maturityRating: "G",
    published: true,
    featured: true,
    lockedByParent: false,
    createdAt: nowPast,
    updatedAt: nowPast,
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

test("Unauthenticated users can query only published managed_streams and cannot read drafts, user data, or write", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  await adminDb.collection("managed_streams").doc("pub_guest_1").set(validStreamPayload(ADMIN_UID, { published: true }));
  await adminDb.collection("managed_streams").doc("draft_guest_1").set(validStreamPayload(ADMIN_UID, { published: false }));

  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(unauth.collection("managed_streams").where("published", "==", true).get());
  await assertFails(unauth.collection("managed_streams").get());
  await assertFails(unauth.collection("managed_streams").doc("draft_guest_1").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("personal_streams").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("favorites").get());
  await assertFails(unauth.collection("managed_streams").doc("s1").set(validStreamPayload(ALICE_UID)));
});

test("Email spoofing test: unverified admin email cannot create global managed stream", async () => {
  const spoofedAdmin = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(
    spoofedAdmin.collection("managed_streams").doc("stream_spoof").set(validStreamPayload("spoof_uid"))
  );
});

test("Verified admin can create, update, toggle, list, and delete global managed streams", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const ref = adminDb.collection("managed_streams").doc("stream_yt_1");
  await assertSucceeds(
    ref.set(
      validStreamPayload(ADMIN_UID, {
        title: "4K Space Walk YouTube",
        sourceType: "YOUTUBE",
        streamUrl: "https://www.youtube.com/watch?v=xRPjKQtRXR8",
        durationLabel: "LIVE",
        creatorHandle: "@NASA",
      })
    )
  );

  // Admin full list query succeeds
  await assertSucceeds(adminDb.collection("managed_streams").get());

  // Admin partial update preserving ownerId and createdAt succeeds
  await assertSucceeds(
    ref.update({
      published: false,
      featured: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Shadow field or createdAt mutation rejected even for admin
  await assertFails(
    ref.update({
      id: "injected_id",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    ref.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  await assertSucceeds(ref.delete());
});

test("Regular signed-in user can read published managed streams via filtered query but cannot write managed_streams", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  await adminDb.collection("managed_streams").doc("pub_1").set(validStreamPayload(ADMIN_UID, { published: true }));
  await adminDb.collection("managed_streams").doc("hidden_1").set(validStreamPayload(ADMIN_UID, { published: false }));

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  // Filtered viewer query succeeds
  await assertSucceeds(aliceDb.collection("managed_streams").where("published", "==", true).get());
  // Unfiltered scraping query fails
  await assertFails(aliceDb.collection("managed_streams").get());
  // Direct get of unpublished draft fails
  await assertFails(aliceDb.collection("managed_streams").doc("hidden_1").get());
  // Write to global catalog fails for non-admin
  await assertFails(aliceDb.collection("managed_streams").doc("alice_hack").set(validStreamPayload(ALICE_UID)));
});

test("Personal streams, favorites, and preferences enforce strict per-user ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 2000);

  // Alice manages her personal TikTok/VOD/YouTube streams
  const pRef = aliceDb.collection("users").doc(ALICE_UID).collection("personal_streams").doc("tk_1");
  await assertSucceeds(
    pRef.set(
      validStreamPayload(ALICE_UID, {
        title: "Midnight Neon Reel",
        sourceType: "TIKTOK",
        streamUrl: "https://storage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
        durationLabel: "0:15",
        creatorHandle: "@prismshorts",
      })
    )
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("personal_streams").get());
  await assertSucceeds(
    pRef.update({
      title: "Midnight Neon Reel HD",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice writes favorites and preferences
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("tk_1").set({
      userId: ALICE_UID,
      streamId: "tk_1",
      sourceType: "TIKTOK",
      title: "Midnight Neon Reel HD",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("preferences").doc("profile").set({
      userId: ALICE_UID,
      themeMode: "DARK",
      preferredAudioLanguage: "auto",
      maxAllowedRating: "PG-13",
      parentalLockEnabled: false,
      lowLatencyEnabled: true,
      verifiedOnly: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Bob cannot read or mutate Alice's personal streams, favorites, or preferences
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("personal_streams").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("favorites").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("preferences").doc("profile").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("personal_streams").doc("tk_1").delete());

  // Non-admin cannot self-grant admin role
  await assertFails(
    aliceDb.collection("admins").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      createdAt: past,
    })
  );
});

test("Stream quality, ratings, genres, captions, and user genre preferences are validated accurately", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const past = new Date(Date.now() - 2000);

  // Valid Archive.org / VOD stream with rating, quality, genres, captions
  const vodRef = adminDb.collection("managed_streams").doc("vod_archive_noir");
  await assertSucceeds(
    vodRef.set(
      validStreamPayload(ADMIN_UID, {
        title: "DOA Classic Mystery",
        sourceType: "VOD",
        category: "Mystery",
        streamUrl: "https://archive.org/download/doa_1949/doa_1949.mp4",
        qualityLabel: "1080p",
        ratingScore: 4.8,
        reviewCount: 412,
        releaseYear: 1949,
        genresCsv: "Mystery,Thriller,Crime,Movies",
        hasCaptions: true,
        probeSummary: "MP4 1080p • Captions OK",
      })
    )
  );

  // Integer ratingScore (5) also passes `is number` rule
  await assertSucceeds(
    vodRef.update({
      ratingScore: 5,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Out-of-bounds ratingScore (> 5.0) or negative reviewCount rejected
  await assertFails(
    vodRef.update({
      ratingScore: 5.5,
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertFails(
    vodRef.update({
      reviewCount: -3,
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Alice saves personalized genre preferences & HD filter
  const prefRef = aliceDb.collection("users").doc(ALICE_UID).collection("preferences").doc("main");
  await assertSucceeds(
    prefRef.set({
      userId: ALICE_UID,
      themeMode: "DARK",
      preferredAudioLanguage: "auto",
      maxAllowedRating: "PG-13",
      parentalLockEnabled: false,
      lowLatencyEnabled: true,
      verifiedOnly: true,
      preferredGenresCsv: "Mystery,Thriller,Sci-Fi,Documentary",
      hdOnlyVodFilter: true,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    prefRef.update({
      preferredGenresCsv: "Comedy,Animated",
      hdOnlyVodFilter: false,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Oversized preferredGenresCsv (>300 chars) rejected
  await assertFails(
    prefRef.update({
      preferredGenresCsv: "A".repeat(305),
      updatedAt: new Date(Date.now() - 300),
    })
  );
});

test("Watch history, custom watchlists, user ratings, and series metadata enforce strict user ownership & schema rules", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 2000);

  // Series episode metadata on managed_streams
  await assertSucceeds(
    adminDb.collection("managed_streams").doc("series_mahabharat_ep1").set(
      validStreamPayload(ADMIN_UID, {
        title: "Mahabharat • Episode 1",
        sourceType: "VOD",
        streamUrl: "https://archive.org/download/MahabaratEpisodeInHindiByB.R.ChopraPart1/Mahabharat%20-%20Episode%2001.mp4",
        seriesId: "series_mahabharat",
        seriesTitle: "Mahabharat (Hindi)",
        seasonNumber: 1,
        episodeNumber: 1,
        xmltvChannelId: "aajtak.in",
      })
    )
  );

  // Watch History create & resume update
  const whRef = aliceDb.collection("users").doc(ALICE_UID).collection("watch_history").doc("vod_1");
  await assertSucceeds(
    whRef.set({
      userId: ALICE_UID,
      streamId: "vod_1",
      title: "Mahabharat Episode 1",
      sourceType: "VOD",
      thumbnailUrl: "https://archive.org/services/img/test",
      category: "Hindi",
      durationLabel: "44:10",
      positionMs: 120000,
      durationMs: 2650000,
      completed: false,
      seriesId: "series_mahabharat",
      seasonNumber: 1,
      episodeNumber: 1,
      watchedAtMs: Date.now() - 500,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    whRef.update({
      positionMs: 2500000,
      completed: true,
      watchedAtMs: Date.now(),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Custom Watchlist create & update
  const wlRef = aliceDb.collection("users").doc(ALICE_UID).collection("watchlists").doc("wl_mystery");
  await assertSucceeds(
    wlRef.set({
      userId: ALICE_UID,
      name: "Weekend Mystery",
      description: "Classic Noir & Detective Nights",
      streamIds: ["vod_the_stranger", "vod_dressed_to_kill"],
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    wlRef.update({
      streamIds: ["vod_the_stranger", "vod_dressed_to_kill", "vod_suddenly"],
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Personal Rating create & out-of-bounds rejection
  const rtRef = aliceDb.collection("users").doc(ALICE_UID).collection("ratings").doc("vod_1");
  await assertSucceeds(
    rtRef.set({
      userId: ALICE_UID,
      streamId: "vod_1",
      rating: 4.5,
      reviewNote: "Great classic Hindi storytelling!",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    rtRef.update({
      rating: 6.0,
      updatedAt: new Date(Date.now() - 50),
    })
  );

  // Bob cannot access Alice's watch_history, watchlists, or ratings
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("watch_history").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("watchlists").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("ratings").get());
});

test("RADIO_FM and PODCAST sourceTypes are accepted across managed_streams, favorites, and watch_history", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    adminDb.collection("managed_streams").doc("radio_ujyaalo_1").set(
      validStreamPayload(ADMIN_UID, {
        title: "Ujyaalo 90 Network",
        sourceType: "RADIO_FM",
        streamUrl: "https://stream.zeno.fm/h527zwd11uquv",
        category: "News & Talk",
        language: "Nepali",
        audioLanguages: "Nepali",
      })
    )
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("radio_ujyaalo_1").set({
      userId: ALICE_UID,
      streamId: "radio_ujyaalo_1",
      sourceType: "RADIO_FM",
      title: "Ujyaalo 90 Network",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watch_history").doc("pod_tech_1").set({
      userId: ALICE_UID,
      streamId: "pod_tech_1",
      title: "Global Tech Podcast Ep 12",
      sourceType: "PODCAST",
      positionMs: 45000,
      durationMs: 1800000,
      completed: false,
      watchedAtMs: Date.now(),
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Stream artwork aspect, editorial slot, quarantine status, and daily streak preferences validate accurately", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 2000);

  const streamRef = adminDb.collection("managed_streams").doc("acclaimed_cinema_1");
  await assertSucceeds(
    streamRef.set(
      validStreamPayload(ADMIN_UID, {
        title: "Solaris Restored 4K",
        sourceType: "VOD",
        streamUrl: "https://archive.org/download/solaris_restored/solaris.mp4",
        mediaAspectClass: "POSTER_2_3",
        posterUrl: "https://image.tmdb.org/t/p/w500/examplePoster.jpg",
        backdropUrl: "https://image.tmdb.org/t/p/w1280/exampleBackdrop.jpg",
        availabilityMode: "PLAYABLE_FREE",
        watchProvidersCsv: "SauraTV Vault,Mosfilm",
        criticPositivePct: 92,
        editorialSlot: "RECENT_POSITIVE",
        healthStatus: "PASS",
        releaseDateIso: "2025-11-14",
        imdbRating: 8.1,
        rottenTomatoesScore: 92,
        acclaimBadge: "92% Positive Consensus",
        curatedRank: 4,
      })
    )
  );

  // Invalid editorial slot or criticPositivePct out of range must fail
  await assertFails(
    streamRef.update({
      editorialSlot: "INVALID_SLOT",
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertFails(
    streamRef.update({
      criticPositivePct: 120,
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Daily habit streak fields in preferences
  const prefRef = aliceDb.collection("users").doc(ALICE_UID).collection("preferences").doc("profile");
  await assertSucceeds(
    prefRef.set({
      userId: ALICE_UID,
      themeMode: "DARK",
      preferredAudioLanguage: "auto",
      maxAllowedRating: "PG-13",
      parentalLockEnabled: false,
      lowLatencyEnabled: true,
      verifiedOnly: false,
      currentStreakDays: 7,
      longestStreakDays: 14,
      lastActiveDateIso: "2026-12-30",
      streakFreezeAvailable: true,
      dailyActiveMinutes: 35,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Public media_reviews, owner-only review edits, helpful votes, and study_groups rooms/members/notes enforce zero-trust rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauth = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  // Alice writes a public review + aggregate
  const aggRef = aliceDb.collection("media_reviews").doc("vod_solaris");
  await assertSucceeds(
    aggRef.set({
      streamId: "vod_solaris",
      streamTitle: "Solaris Restored 4K",
      avgRating: 4.5,
      totalReviews: 1,
      positivePct: 100,
      updatedAt: past,
    })
  );

  const reviewRef = aggRef.collection("reviews").doc(ALICE_UID);
  await assertSucceeds(
    reviewRef.set({
      userId: ALICE_UID,
      authorName: "Alice",
      streamId: "vod_solaris",
      streamTitle: "Solaris Restored 4K",
      posterUrl: "https://image.tmdb.org/t/p/w500/examplePoster.jpg",
      starRating: 4.5,
      headline: "Hypnotic sci-fi craftsmanship",
      reviewText: "Deep atmospheric sound design and unforgettable pacing.",
      containsSpoilers: false,
      verdictTag: "MUST_WATCH",
      watchedDateIso: "2026-12-30",
      helpfulCount: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Unauthenticated guest can read review & aggregate, cannot write
  await assertSucceeds(unauth.collection("media_reviews").doc("vod_solaris").get());
  await assertSucceeds(unauth.collection("media_reviews").doc("vod_solaris").collection("reviews").get());
  await assertFails(
    unauth.collection("media_reviews").doc("vod_solaris").collection("reviews").doc("guest").set({
      userId: "guest",
      authorName: "Guest",
      streamId: "vod_solaris",
      streamTitle: "Solaris Restored 4K",
      starRating: 4.0,
      headline: "Nice",
      reviewText: "Good watch",
      containsSpoilers: false,
      verdictTag: "SOLID_WATCH",
      watchedDateIso: "2026-12-30",
      helpfulCount: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Bob can vote helpful (+1) and record his vote doc, but cannot overwrite Alice's review text or steal ownership
  await assertSucceeds(
    bobDb.collection("media_reviews").doc("vod_solaris").collection("reviews").doc(ALICE_UID).collection("votes").doc(BOB_UID).set({
      voterUid: BOB_UID,
      createdAt: past,
    })
  );
  await assertSucceeds(
    bobDb.collection("media_reviews").doc("vod_solaris").collection("reviews").doc(ALICE_UID).update({
      helpfulCount: 1,
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    bobDb.collection("media_reviews").doc("vod_solaris").collection("reviews").doc(ALICE_UID).update({
      headline: "Hacked headline",
      updatedAt: new Date(Date.now() - 50),
    })
  );

  // Study Groups: Alice creates PUBLIC room and INVITE room
  const publicRoomRef = aliceDb.collection("study_groups").doc("room_mit_cs");
  await assertSucceeds(
    publicRoomRef.set({
      hostUid: ALICE_UID,
      hostName: "Alice",
      title: "MIT 6.006 Algorithms Pomodoro",
      subjectArea: "MIT CS",
      description: "25/5 focus sprint with dynamic programming lecture",
      visibility: "PUBLIC",
      activeStreamId: "ocw_mit_algo_1",
      activeStreamTitle: "MIT 6.006 Lecture 1",
      playlistStreamIds: ["ocw_mit_algo_1"],
      focusPhase: "FOCUS",
      focusDurationMin: 25,
      breakDurationMin: 5,
      phaseStartedAtMs: Date.now() - 5000,
      phaseEndsAtMs: Date.now() + 1495000,
      memberCount: 1,
      createdAt: past,
      updatedAt: past,
    })
  );

  const inviteRoomRef = aliceDb.collection("study_groups").doc("room_private_1");
  await assertSucceeds(
    inviteRoomRef.set({
      hostUid: ALICE_UID,
      hostName: "Alice",
      title: "Exam Sprint Private",
      subjectArea: "NPTEL Engineering",
      visibility: "INVITE",
      inviteCode: "SAURA77",
      playlistStreamIds: ["nptel_ml_1"],
      focusPhase: "FOCUS",
      focusDurationMin: 50,
      breakDurationMin: 10,
      phaseStartedAtMs: Date.now() - 5000,
      phaseEndsAtMs: Date.now() + 2995000,
      memberCount: 1,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Guest can query PUBLIC rooms only; unfiltered query fails
  await assertSucceeds(unauth.collection("study_groups").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauth.collection("study_groups").get());
  await assertFails(unauth.collection("study_groups").doc("room_private_1").get());

  // Bob joins public room, sets goal, posts timestamped note, syncs Pomodoro break
  await assertSucceeds(
    bobDb.collection("study_groups").doc("room_mit_cs").collection("members").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      goalText: "Finish Lecture 1 notes",
      goalCompleted: false,
      streakDays: 3,
      studyMinutes: 25,
      roomVisibility: "PUBLIC",
      joinedAtMs: Date.now(),
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    bobDb.collection("study_groups").doc("room_mit_cs").collection("notes").doc("note_1").set({
      userId: BOB_UID,
      authorName: "Bob",
      streamId: "ocw_mit_algo_1",
      timestampLabel: "14:22",
      noteText: "Peak-finding divide and conquer runs in O(log n)",
      roomVisibility: "PUBLIC",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    bobDb.collection("study_groups").doc("room_mit_cs").update({
      focusPhase: "BREAK",
      memberCount: 2,
      updatedAt: new Date(Date.now() - 50),
    })
  );
  // Bob cannot rename Alice's room or delete Alice's room
  await assertFails(
    bobDb.collection("study_groups").doc("room_mit_cs").update({
      title: "Bob's Room",
      updatedAt: new Date(Date.now() - 50),
    })
  );
  await assertFails(bobDb.collection("study_groups").doc("room_mit_cs").delete());
});


