import { initializeApp, type FirebaseApp } from "firebase/app";
import {
  getAuth,
  GoogleAuthProvider,
  onAuthStateChanged,
  signInWithPopup,
  signOut,
  type Auth,
  type User,
} from "firebase/auth";
import {
  collection,
  collectionGroup,
  deleteDoc,
  doc,
  getDoc,
  getDocs,
  getFirestore,
  limit,
  onSnapshot,
  orderBy,
  query,
  serverTimestamp,
  setDoc,
  updateDoc,
  where,
  writeBatch,
  type Firestore,
  type Unsubscribe,
} from "firebase/firestore";
import type {
  CatalogItem,
  ContentSourceType,
  FocusPhase,
  MaturityRating,
  MediaReviewAggregate,
  MediaReviewEntry,
  SauraThemePalette,
  StudyGroupMember,
  StudyGroupNote,
  StudyGroupRoom,
  UserPreferences,
  UserRating,
  VerdictTag,
  WatchHistoryEntry,
  WatchlistCollection,
} from "../types";

export const FIRESTORE_DATABASE_ID =
  import.meta.env.VITE_FIRESTORE_DATABASE_ID ||
  "ai-studio-android-prismtv-7d1df076-f197-4e4d-b523-66244a3b82ca";

export const BOOTSTRAPPED_ADMIN_EMAIL = "prakashsuvedi@gmail.com";

const firebaseConfig = {
  apiKey: import.meta.env.VITE_FIREBASE_API_KEY || "",
  authDomain:
    import.meta.env.VITE_FIREBASE_AUTH_DOMAIN || "gen-lang-client-0337273714.firebaseapp.com",
  projectId: import.meta.env.VITE_FIREBASE_PROJECT_ID || "gen-lang-client-0337273714",
  storageBucket:
    import.meta.env.VITE_FIREBASE_STORAGE_BUCKET || "gen-lang-client-0337273714.firebasestorage.app",
  messagingSenderId: import.meta.env.VITE_FIREBASE_MESSAGING_SENDER_ID || "963625206612",
  appId: import.meta.env.VITE_FIREBASE_APP_ID || "",
};

export const isFirebaseWebConfigured = Boolean(
  firebaseConfig.apiKey && firebaseConfig.appId
);

let app: FirebaseApp | null = null;
let auth: Auth | null = null;
let db: Firestore | null = null;

if (isFirebaseWebConfigured) {
  app = initializeApp(firebaseConfig);
  auth = getAuth(app);
  // Strictly bind to the named Firestore database shared with SauraTV Android
  db = getFirestore(app, FIRESTORE_DATABASE_ID);
}

export function sanitizeFirestoreId(raw: string, prefix: string): string {
  const cleaned = raw
    .trim()
    .replace(/[^a-zA-Z0-9_-]/g, "_")
    .replace(/^_+|_+$/g, "")
    .slice(0, 80);
  if (cleaned && /^[a-zA-Z0-9_-]{1,128}$/.test(cleaned)) {
    return cleaned;
  }
  return `${prefix}_${Math.random().toString(36).slice(2, 12)}`;
}

export function isBootstrappedAdminUser(user: User | null): boolean {
  return Boolean(
    user?.emailVerified &&
      user.email?.trim().toLowerCase() === BOOTSTRAPPED_ADMIN_EMAIL.toLowerCase()
  );
}

export function subscribeToAuth(callback: (user: User | null) => void): Unsubscribe {
  if (!auth) {
    callback(null);
    return () => {};
  }
  return onAuthStateChanged(auth, callback);
}

export async function signInWithGoogleWeb(): Promise<User> {
  if (!auth) {
    throw new Error(
      "Firebase Web config (VITE_FIREBASE_API_KEY & VITE_FIREBASE_APP_ID) is not set yet. Running in local Guest Mode."
    );
  }
  const provider = new GoogleAuthProvider();
  provider.setCustomParameters({ prompt: "select_account" });
  const cred = await signInWithPopup(auth, provider);
  return cred.user;
}

export async function signOutWeb(): Promise<void> {
  if (auth) {
    await signOut(auth);
  }
}

function mapDocToCatalogItem(
  docId: string,
  data: Record<string, unknown>,
  flags: { isCloudManaged?: boolean; isPersonal?: boolean }
): CatalogItem {
  const sourceType = (String(data.sourceType || "LIVE_TV") as ContentSourceType) || "LIVE_TV";
  return {
    id: docId,
    name: String(data.title || "SauraTV Stream"),
    countryCode: String(data.countryCode || "GL").toLowerCase(),
    countryName: String(data.countryName || "Global"),
    flagEmoji: String(data.flagEmoji || "🌐"),
    category: String(data.category || "Entertainment"),
    streamUrl: String(data.streamUrl || ""),
    backupStreamUrl: data.backupStreamUrl ? String(data.backupStreamUrl) : undefined,
    logoUrl: String(data.thumbnailUrl || ""),
    language: String(data.language || "English"),
    audioLanguages: String(data.audioLanguages || data.language || "English"),
    maturityRating: (String(data.maturityRating || "PG") as MaturityRating) || "PG",
    isFeatured: Boolean(data.featured),
    sourceOrigin: flags.isPersonal ? "Personal Cloud" : "SauraTV Cloud",
    sourceType,
    durationLabel: String(data.durationLabel || (sourceType === "LIVE_TV" ? "LIVE" : "HD")),
    creatorHandle: String(data.creatorHandle || "SauraTV"),
    description: String(data.description || ""),
    qualityLabel: String(data.qualityLabel || "HD"),
    ratingScore: typeof data.ratingScore === "number" ? data.ratingScore : 4.5,
    releaseYear: typeof data.releaseYear === "number" ? data.releaseYear : 2025,
    genresCsv: String(data.genresCsv || data.category || "Entertainment"),
    hasCaptions: Boolean(data.hasCaptions),
    probeSummary: String(data.probeSummary || "Cloud Stream"),
    seriesId: data.seriesId ? String(data.seriesId) : undefined,
    seriesTitle: data.seriesTitle ? String(data.seriesTitle) : undefined,
    seasonNumber: typeof data.seasonNumber === "number" ? data.seasonNumber : undefined,
    episodeNumber: typeof data.episodeNumber === "number" ? data.episodeNumber : undefined,
    reviewCount: typeof data.reviewCount === "number" ? data.reviewCount : 12,
    curatedRank: typeof data.curatedRank === "number" ? data.curatedRank : 100,
    acclaimBadge: String(data.acclaimBadge || (flags.isPersonal ? "My Stream" : "Cloud Live")),
    xmltvChannelId: data.xmltvChannelId ? String(data.xmltvChannelId) : undefined,
    verificationStatus: data.healthStatus === "QUARANTINED" ? "UNVERIFIED" : "VERIFIED",
    isCloudManaged: flags.isCloudManaged,
    isPersonal: flags.isPersonal,
    published: Boolean(data.published ?? true) && data.healthStatus !== "QUARANTINED",
    criticPositivePct:
      typeof data.criticPositivePct === "number" ? data.criticPositivePct : undefined,
    mediaAspectClass: data.mediaAspectClass
      ? (String(data.mediaAspectClass) as CatalogItem["mediaAspectClass"])
      : undefined,
    posterUrl: data.posterUrl ? String(data.posterUrl) : undefined,
    backdropUrl: data.backdropUrl ? String(data.backdropUrl) : undefined,
    availabilityMode: data.availabilityMode
      ? (String(data.availabilityMode) as CatalogItem["availabilityMode"])
      : undefined,
    watchProvidersCsv: data.watchProvidersCsv ? String(data.watchProvidersCsv) : undefined,
    editorialSlot: data.editorialSlot
      ? (String(data.editorialSlot) as CatalogItem["editorialSlot"])
      : undefined,
    healthStatus: data.healthStatus
      ? (String(data.healthStatus) as CatalogItem["healthStatus"])
      : "PASS",
    releaseDateIso: data.releaseDateIso ? String(data.releaseDateIso) : undefined,
  };
}

export function subscribePublishedManagedStreams(
  onData: (items: CatalogItem[]) => void
): Unsubscribe {
  if (!db) return () => {};
  const q = query(collection(db, "managed_streams"), where("published", "==", true));
  return onSnapshot(
    q,
    (snap) => {
      onData(
        snap.docs.map((d) =>
          mapDocToCatalogItem(d.id, d.data() as Record<string, unknown>, {
            isCloudManaged: true,
          })
        )
      );
    },
    (err) => console.warn("Published managed_streams listener warning:", err.message)
  );
}

export function subscribeUserSync(
  user: User,
  handlers: {
    onFavorites: (ids: Set<string>) => void;
    onHistory: (entries: Record<string, WatchHistoryEntry>) => void;
    onWatchlists: (lists: WatchlistCollection[]) => void;
    onRatings: (ratings: Record<string, UserRating>) => void;
    onPersonalStreams: (items: CatalogItem[]) => void;
    onIsAdmin: (isAdmin: boolean) => void;
    onPreferences: (prefs: Partial<UserPreferences>) => void;
  }
): Unsubscribe {
  if (!db) return () => {};
  const uid = user.uid;
  const unsubs: Unsubscribe[] = [];

  unsubs.push(
    onSnapshot(collection(db, "users", uid, "favorites"), (snap) => {
      handlers.onFavorites(new Set(snap.docs.map((d) => d.id)));
    })
  );

  unsubs.push(
    onSnapshot(collection(db, "users", uid, "watch_history"), (snap) => {
      const map: Record<string, WatchHistoryEntry> = {};
      for (const d of snap.docs) {
        const data = d.data();
        map[d.id] = {
          streamId: String(data.streamId || d.id),
          title: String(data.title || "Stream"),
          sourceType: (String(data.sourceType || "VOD") as ContentSourceType) || "VOD",
          thumbnailUrl: String(data.thumbnailUrl || ""),
          category: String(data.category || "Entertainment"),
          durationLabel: String(data.durationLabel || "HD"),
          positionMs: Number(data.positionMs || 0),
          durationMs: Number(data.durationMs || 0),
          completed: Boolean(data.completed),
          seriesId: data.seriesId ? String(data.seriesId) : undefined,
          seasonNumber: typeof data.seasonNumber === "number" ? data.seasonNumber : undefined,
          episodeNumber: typeof data.episodeNumber === "number" ? data.episodeNumber : undefined,
          watchedAtMs: Number(data.watchedAtMs || Date.now()),
        };
      }
      handlers.onHistory(map);
    })
  );

  unsubs.push(
    onSnapshot(collection(db, "users", uid, "watchlists"), (snap) => {
      handlers.onWatchlists(
        snap.docs.map((d) => {
          const data = d.data();
          return {
            id: d.id,
            name: String(data.name || "Watchlist"),
            description: String(data.description || ""),
            streamIds: Array.isArray(data.streamIds) ? data.streamIds.map(String) : [],
          };
        })
      );
    })
  );

  unsubs.push(
    onSnapshot(collection(db, "users", uid, "ratings"), (snap) => {
      const map: Record<string, UserRating> = {};
      for (const d of snap.docs) {
        const data = d.data();
        map[d.id] = {
          streamId: String(data.streamId || d.id),
          rating: Number(data.rating || 5),
          reviewNote: String(data.reviewNote || ""),
        };
      }
      handlers.onRatings(map);
    })
  );

  unsubs.push(
    onSnapshot(collection(db, "users", uid, "personal_streams"), (snap) => {
      handlers.onPersonalStreams(
        snap.docs.map((d) =>
          mapDocToCatalogItem(d.id, d.data() as Record<string, unknown>, {
            isPersonal: true,
          })
        )
      );
    })
  );

  unsubs.push(
    onSnapshot(doc(db, "users", uid, "preferences", "main"), (snap) => {
      if (!snap.exists()) return;
      const data = snap.data();
      const themeMode = String(data.themeMode || "DARK");
      const themePalette: SauraThemePalette =
        themeMode === "LIGHT" ? "CLEAN_MINIMALIST" : "BROADCAST_DARK";
      handlers.onPreferences({
        themePalette,
        preferredAudioLanguage: String(data.preferredAudioLanguage || "auto"),
        maxAllowedRating: (String(data.maxAllowedRating || "PG-13") as MaturityRating) || "PG-13",
        parentalLockEnabled: Boolean(data.parentalLockEnabled),
        lowLatencyEnabled: Boolean(data.lowLatencyEnabled ?? true),
        verifiedOnly: Boolean(data.verifiedOnly),
        hdOnlyVodFilter: Boolean(data.hdOnlyVodFilter),
        preferredGenres: String(data.preferredGenresCsv || "")
          .split(",")
          .map((s) => s.trim())
          .filter(Boolean),
      });
    })
  );

  if (isBootstrappedAdminUser(user)) {
    handlers.onIsAdmin(true);
  } else {
    unsubs.push(
      onSnapshot(
        doc(db, "admins", uid),
        (snap) => handlers.onIsAdmin(snap.exists()),
        () => handlers.onIsAdmin(false)
      )
    );
  }

  return () => {
    unsubs.forEach((u) => u());
  };
}

export async function saveFavoriteCloud(
  uid: string,
  item: CatalogItem,
  favorite: boolean
): Promise<void> {
  if (!db || !uid) return;
  const safeId = sanitizeFirestoreId(item.id, "fav");
  const ref = doc(db, "users", uid, "favorites", safeId);
  if (!favorite) {
    await deleteDoc(ref);
    return;
  }
  const existing = await getDoc(ref);
  if (existing.exists()) {
    await updateDoc(ref, {
      sourceType: item.sourceType,
      title: item.name.trim().slice(0, 120) || "Stream",
      updatedAt: serverTimestamp(),
    });
  } else {
    await setDoc(ref, {
      userId: uid,
      streamId: safeId,
      sourceType: item.sourceType,
      title: item.name.trim().slice(0, 120) || "Stream",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  }
}

export async function saveWatchHistoryCloud(
  uid: string,
  entry: WatchHistoryEntry
): Promise<void> {
  if (!db || !uid) return;
  const safeId = sanitizeFirestoreId(entry.streamId, "wh");
  const ref = doc(db, "users", uid, "watch_history", safeId);
  const existing = await getDoc(ref);
  const baseFields: Record<string, unknown> = {
    title: entry.title.trim().slice(0, 120) || "Stream",
    sourceType: entry.sourceType,
    positionMs: Math.max(0, Math.min(86_400_000, Math.floor(entry.positionMs))),
    durationMs: Math.max(0, Math.min(86_400_000, Math.floor(entry.durationMs))),
    completed: entry.completed,
    watchedAtMs: Math.max(0, Math.floor(entry.watchedAtMs)),
    updatedAt: serverTimestamp(),
  };
  if (entry.thumbnailUrl) baseFields.thumbnailUrl = entry.thumbnailUrl.slice(0, 1000);
  if (entry.category) baseFields.category = entry.category.slice(0, 40);
  if (entry.durationLabel) baseFields.durationLabel = entry.durationLabel.slice(0, 40);
  if (entry.seriesId) baseFields.seriesId = entry.seriesId.slice(0, 100);
  if (entry.seasonNumber && entry.seasonNumber > 0) baseFields.seasonNumber = entry.seasonNumber;
  if (entry.episodeNumber && entry.episodeNumber > 0) baseFields.episodeNumber = entry.episodeNumber;

  if (existing.exists()) {
    await updateDoc(ref, baseFields);
  } else {
    await setDoc(ref, {
      userId: uid,
      streamId: safeId,
      ...baseFields,
      createdAt: serverTimestamp(),
    });
  }
}

export async function saveWatchlistCloud(
  uid: string,
  watchlist: WatchlistCollection
): Promise<void> {
  if (!db || !uid) return;
  const safeId = sanitizeFirestoreId(watchlist.id, "wl");
  const ref = doc(db, "users", uid, "watchlists", safeId);
  const existing = await getDoc(ref);
  const payload: Record<string, unknown> = {
    name: watchlist.name.trim().slice(0, 60) || "Watchlist",
    streamIds: Array.from(new Set(watchlist.streamIds)).slice(0, 200),
    updatedAt: serverTimestamp(),
  };
  if (watchlist.description.trim()) {
    payload.description = watchlist.description.trim().slice(0, 200);
  }
  if (existing.exists()) {
    await updateDoc(ref, payload);
  } else {
    await setDoc(ref, {
      userId: uid,
      ...payload,
      createdAt: serverTimestamp(),
    });
  }
}

export async function saveUserRatingCloud(uid: string, rating: UserRating): Promise<void> {
  if (!db || !uid) return;
  const safeId = sanitizeFirestoreId(rating.streamId, "rt");
  const ref = doc(db, "users", uid, "ratings", safeId);
  const existing = await getDoc(ref);
  const payload: Record<string, unknown> = {
    rating: Math.max(1, Math.min(5, rating.rating)),
    updatedAt: serverTimestamp(),
  };
  if (rating.reviewNote.trim()) {
    payload.reviewNote = rating.reviewNote.trim().slice(0, 240);
  }
  if (existing.exists()) {
    await updateDoc(ref, payload);
  } else {
    await setDoc(ref, {
      userId: uid,
      streamId: safeId,
      ...payload,
      createdAt: serverTimestamp(),
    });
  }
}

export function isLightThemePalette(palette: SauraThemePalette): boolean {
  return palette === "CLEAN_MINIMALIST" || palette === "SOLARIZED_PAPER";
}

export async function savePreferencesCloud(
  uid: string,
  prefs: UserPreferences
): Promise<void> {
  if (!db || !uid) return;
  const ref = doc(db, "users", uid, "preferences", "main");
  const existing = await getDoc(ref);
  const themeMode = isLightThemePalette(prefs.themePalette) ? "LIGHT" : "DARK";
  const payload: Record<string, unknown> = {
    themeMode,
    preferredAudioLanguage: (prefs.preferredAudioLanguage || "auto").slice(0, 16),
    maxAllowedRating: prefs.maxAllowedRating,
    parentalLockEnabled: prefs.parentalLockEnabled,
    lowLatencyEnabled: prefs.lowLatencyEnabled,
    verifiedOnly: prefs.verifiedOnly,
    preferredGenresCsv: prefs.preferredGenres.join(",").slice(0, 300),
    hdOnlyVodFilter: prefs.hdOnlyVodFilter,
    updatedAt: serverTimestamp(),
  };
  if (existing.exists()) {
    await updateDoc(ref, payload);
  } else {
    await setDoc(ref, {
      userId: uid,
      ...payload,
      createdAt: serverTimestamp(),
    });
  }
}

export async function savePersonalOrManagedStreamCloud(
  uid: string,
  item: CatalogItem,
  target: "personal" | "managed"
): Promise<string> {
  if (!db || !uid) {
    throw new Error("Sign in with Google to save cloud streams.");
  }
  const safeId = sanitizeFirestoreId(item.id, target === "managed" ? "adm" : "usr");
  const ref =
    target === "managed"
      ? doc(db, "managed_streams", safeId)
      : doc(db, "users", uid, "personal_streams", safeId);

  const payload: Record<string, unknown> = {
    ownerId: uid,
    title: item.name.trim().slice(0, 120),
    sourceType: item.sourceType,
    streamUrl: item.streamUrl.trim().slice(0, 1000),
    countryCode: (item.countryCode || "GL").toUpperCase().slice(0, 8),
    countryName: (item.countryName || "Global").slice(0, 60),
    flagEmoji: (item.flagEmoji || "🌐").slice(0, 16),
    category: (item.category || "Entertainment").slice(0, 40),
    language: (item.language || "English").slice(0, 40),
    audioLanguages: (item.audioLanguages || item.language || "English").slice(0, 120),
    maturityRating: item.maturityRating || "PG",
    published: item.published ?? true,
    featured: Boolean(item.isFeatured),
    lockedByParent: false,
    updatedAt: serverTimestamp(),
    createdAt: serverTimestamp(),
  };
  if (item.logoUrl) payload.thumbnailUrl = item.logoUrl.slice(0, 1000);
  if (item.description) payload.description = item.description.slice(0, 500);
  if (item.probeSummary) payload.probeSummary = item.probeSummary.slice(0, 240);
  if (item.qualityLabel) payload.qualityLabel = item.qualityLabel.slice(0, 24);
  if (item.mediaAspectClass) payload.mediaAspectClass = item.mediaAspectClass;
  if (typeof item.criticPositivePct === "number") {
    payload.criticPositivePct = Math.max(0, Math.min(100, Math.round(item.criticPositivePct)));
  }
  if (item.editorialSlot) payload.editorialSlot = item.editorialSlot;
  if (item.healthStatus) payload.healthStatus = item.healthStatus;
  if (item.availabilityMode) payload.availabilityMode = item.availabilityMode;

  await setDoc(ref, payload);
  return safeId;
}

export async function mergeGuestDataToCloud(
  uid: string,
  catalogById: Map<string, CatalogItem>,
  guestFavorites: string[],
  guestHistory: Record<string, WatchHistoryEntry>,
  guestWatchlists: WatchlistCollection[]
): Promise<void> {
  if (!db || !uid) return;
  const batch = writeBatch(db);
  let writes = 0;

  for (const favId of guestFavorites.slice(0, 40)) {
    const safeId = sanitizeFirestoreId(favId, "fav");
    const item = catalogById.get(favId);
    if (!item) continue;
    const ref = doc(db, "users", uid, "favorites", safeId);
    batch.set(
      ref,
      {
        userId: uid,
        streamId: safeId,
        sourceType: item.sourceType,
        title: item.name.slice(0, 120),
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      },
      { merge: true }
    );
    writes += 1;
  }

  for (const entry of Object.values(guestHistory).slice(0, 40)) {
    const safeId = sanitizeFirestoreId(entry.streamId, "wh");
    const ref = doc(db, "users", uid, "watch_history", safeId);
    batch.set(
      ref,
      {
        userId: uid,
        streamId: safeId,
        title: entry.title.slice(0, 120),
        sourceType: entry.sourceType,
        positionMs: Math.floor(entry.positionMs),
        durationMs: Math.floor(entry.durationMs),
        completed: entry.completed,
        watchedAtMs: Math.floor(entry.watchedAtMs),
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      },
      { merge: true }
    );
    writes += 1;
  }

  for (const wl of guestWatchlists.slice(0, 10)) {
    const safeId = sanitizeFirestoreId(wl.id, "wl");
    const ref = doc(db, "users", uid, "watchlists", safeId);
    batch.set(
      ref,
      {
        userId: uid,
        name: wl.name.slice(0, 60),
        streamIds: wl.streamIds.slice(0, 200),
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      },
      { merge: true }
    );
    writes += 1;
  }

  if (writes > 0) {
    await batch.commit();
  }
}

export function subscribeRecentCommunityReviews(
  onData: (reviews: MediaReviewEntry[]) => void
): Unsubscribe {
  if (!db) return () => {};
  const q = query(collectionGroup(db, "reviews"), orderBy("updatedAt", "desc"), limit(40));
  return onSnapshot(
    q,
    (snap) => {
      onData(
        snap.docs.map((d) => {
          const data = d.data();
          return {
            id: d.id,
            userId: String(data.userId || d.id),
            authorName: String(data.authorName || "SauraTV Viewer"),
            streamId: String(data.streamId || ""),
            streamTitle: String(data.streamTitle || "Title"),
            posterUrl: data.posterUrl ? String(data.posterUrl) : undefined,
            starRating: Number(data.starRating || 4.5),
            headline: String(data.headline || ""),
            reviewText: String(data.reviewText || ""),
            containsSpoilers: Boolean(data.containsSpoilers),
            verdictTag: (String(data.verdictTag || "MUST_WATCH") as VerdictTag) || "MUST_WATCH",
            watchedDateIso: String(data.watchedDateIso || ""),
            helpfulCount: Number(data.helpfulCount || 0),
          };
        })
      );
    },
    (err) => console.warn("Community reviews listener warning:", err.message)
  );
}

export function subscribeReviewAggregates(
  onData: (aggs: Record<string, MediaReviewAggregate>) => void
): Unsubscribe {
  if (!db) return () => {};
  const q = query(collection(db, "media_reviews"), limit(80));
  return onSnapshot(
    q,
    (snap) => {
      const out: Record<string, MediaReviewAggregate> = {};
      for (const d of snap.docs) {
        const data = d.data();
        const streamId = String(data.streamId || d.id);
        out[streamId] = {
          streamId,
          streamTitle: String(data.streamTitle || ""),
          avgRating: Number(data.avgRating || 4.5),
          totalReviews: Number(data.totalReviews || 1),
          positivePct: Number(data.positivePct || 90),
        };
      }
      onData(out);
    },
    () => {}
  );
}

export async function submitCommunityReviewCloud(
  user: User,
  input: {
    streamId: string;
    streamTitle: string;
    posterUrl?: string;
    starRating: number;
    headline: string;
    reviewText: string;
    containsSpoilers: boolean;
    verdictTag: VerdictTag;
  }
): Promise<void> {
  if (!db) throw new Error("Firebase is not configured.");
  const safeStreamId = sanitizeFirestoreId(input.streamId, "rev");
  const reviewRef = doc(db, "media_reviews", safeStreamId, "reviews", user.uid);
  const existing = await getDoc(reviewRef);
  const todayIso = new Date().toISOString().slice(0, 10);
  const starRating = Math.max(0.5, Math.min(5, Math.round(input.starRating * 2) / 2));
  const payload: Record<string, unknown> = {
    authorName: (user.displayName || user.email?.split("@")[0] || "SauraTV Viewer").slice(0, 80),
    streamTitle: input.streamTitle.trim().slice(0, 120) || "Feature",
    starRating,
    headline: input.headline.trim().slice(0, 120) || "Community Review",
    reviewText: input.reviewText.trim().slice(0, 1000),
    containsSpoilers: input.containsSpoilers,
    verdictTag: input.verdictTag,
    watchedDateIso: todayIso,
    updatedAt: serverTimestamp(),
  };
  if (input.posterUrl?.trim()) payload.posterUrl = input.posterUrl.trim().slice(0, 1000);

  if (existing.exists()) {
    await updateDoc(reviewRef, payload);
  } else {
    await setDoc(reviewRef, {
      userId: user.uid,
      streamId: safeStreamId,
      helpfulCount: 0,
      ...payload,
      createdAt: serverTimestamp(),
    });
  }

  const allSnap = await getDocs(collection(db, "media_reviews", safeStreamId, "reviews"));
  const docs = allSnap.docs.map((d) => d.data());
  const count = Math.max(1, docs.length);
  const avg = docs.reduce((s, d) => s + Number(d.starRating || 4), 0) / count;
  const pos = docs.filter((d) => Number(d.starRating || 4) >= 3.5).length;
  await setDoc(doc(db, "media_reviews", safeStreamId), {
    streamId: safeStreamId,
    streamTitle: input.streamTitle.trim().slice(0, 120) || "Feature",
    avgRating: Math.round(avg * 10) / 10,
    totalReviews: count,
    positivePct: Math.round((pos / count) * 100),
    updatedAt: serverTimestamp(),
  });
}

export async function voteHelpfulReviewCloud(
  voterUid: string,
  streamId: string,
  reviewOwnerUid: string
): Promise<void> {
  if (!db) return;
  const safeStreamId = sanitizeFirestoreId(streamId, "rev");
  const voteRef = doc(db, "media_reviews", safeStreamId, "reviews", reviewOwnerUid, "votes", voterUid);
  const voteSnap = await getDoc(voteRef);
  if (voteSnap.exists()) return;
  await setDoc(voteRef, { voterUid, createdAt: serverTimestamp() });
  const reviewRef = doc(db, "media_reviews", safeStreamId, "reviews", reviewOwnerUid);
  const rSnap = await getDoc(reviewRef);
  if (rSnap.exists()) {
    const cur = Number(rSnap.data().helpfulCount || 0);
    await updateDoc(reviewRef, {
      helpfulCount: Math.min(1_000_000, cur + 1),
      updatedAt: serverTimestamp(),
    });
  }
}

export function subscribePublicStudyGroups(
  onData: (rooms: StudyGroupRoom[]) => void
): Unsubscribe {
  if (!db) return () => {};
  const q = query(collection(db, "study_groups"), where("visibility", "==", "PUBLIC"), limit(40));
  return onSnapshot(
    q,
    (snap) => {
      const rooms = snap.docs
        .map((d) => {
          const data = d.data();
          return {
            id: d.id,
            hostUid: String(data.hostUid || ""),
            hostName: String(data.hostName || "Host"),
            title: String(data.title || "Focus Room"),
            subjectArea: String(data.subjectArea || "General Focus"),
            description: data.description ? String(data.description) : undefined,
            visibility: (String(data.visibility || "PUBLIC") as "PUBLIC" | "INVITE") || "PUBLIC",
            activeStreamId: data.activeStreamId ? String(data.activeStreamId) : undefined,
            activeStreamTitle: data.activeStreamTitle ? String(data.activeStreamTitle) : undefined,
            playlistStreamIds: Array.isArray(data.playlistStreamIds)
              ? data.playlistStreamIds.map(String)
              : [],
            focusPhase: (String(data.focusPhase || "FOCUS") as FocusPhase) || "FOCUS",
            focusDurationMin: Number(data.focusDurationMin || 25),
            breakDurationMin: Number(data.breakDurationMin || 5),
            phaseStartedAtMs: Number(data.phaseStartedAtMs || Date.now()),
            phaseEndsAtMs: Number(data.phaseEndsAtMs || Date.now() + 25 * 60_000),
            memberCount: Number(data.memberCount || 1),
          };
        })
        .sort((a, b) => b.memberCount - a.memberCount);
      onData(rooms);
    },
    (err) => console.warn("Study groups listener warning:", err.message)
  );
}

export function subscribeStudyGroupDetail(
  groupId: string,
  onMembers: (members: StudyGroupMember[]) => void,
  onNotes: (notes: StudyGroupNote[]) => void
): Unsubscribe {
  if (!db || !groupId) return () => {};
  const safeId = sanitizeFirestoreId(groupId, "grp");
  const u1 = onSnapshot(collection(db, "study_groups", safeId, "members"), (snap) => {
    onMembers(
      snap.docs.map((d) => {
        const data = d.data();
        return {
          userId: String(data.userId || d.id),
          displayName: String(data.displayName || "Learner"),
          goalText: String(data.goalText || ""),
          goalCompleted: Boolean(data.goalCompleted),
          streakDays: Number(data.streakDays || 1),
          studyMinutes: Number(data.studyMinutes || 0),
          roomVisibility: (String(data.roomVisibility || "PUBLIC") as "PUBLIC" | "INVITE") || "PUBLIC",
          joinedAtMs: Number(data.joinedAtMs || 0),
        };
      })
    );
  });
  const u2 = onSnapshot(
    query(collection(db, "study_groups", safeId, "notes"), orderBy("createdAt", "desc"), limit(50)),
    (snap) => {
      onNotes(
        snap.docs.map((d) => {
          const data = d.data();
          return {
            id: d.id,
            userId: String(data.userId || ""),
            authorName: String(data.authorName || "Learner"),
            streamId: data.streamId ? String(data.streamId) : undefined,
            timestampLabel: String(data.timestampLabel || "00:00"),
            noteText: String(data.noteText || ""),
            roomVisibility: (String(data.roomVisibility || "PUBLIC") as "PUBLIC" | "INVITE") || "PUBLIC",
          };
        })
      );
    }
  );
  return () => {
    u1();
    u2();
  };
}

export async function createStudyGroupCloud(
  user: User,
  input: {
    title: string;
    subjectArea: string;
    description: string;
    activeStreamId?: string;
    activeStreamTitle?: string;
    focusDurationMin: number;
    breakDurationMin: number;
  }
): Promise<string> {
  if (!db) throw new Error("Firebase is not configured.");
  const groupId = sanitizeFirestoreId(`grp_${input.title}_${Date.now() % 100000}`, "grp");
  const nowMs = Date.now();
  const focusMin = Math.max(5, Math.min(120, input.focusDurationMin));
  const breakMin = Math.max(1, Math.min(30, input.breakDurationMin));
  const hostName = (user.displayName || user.email?.split("@")[0] || "SauraTV Host").slice(0, 80);
  const payload: Record<string, unknown> = {
    hostUid: user.uid,
    hostName,
    title: input.title.trim().slice(0, 100) || "Focus Room",
    subjectArea: input.subjectArea.trim().slice(0, 40) || "MIT CS",
    visibility: "PUBLIC",
    playlistStreamIds: input.activeStreamId ? [input.activeStreamId] : [],
    focusPhase: "FOCUS",
    focusDurationMin: focusMin,
    breakDurationMin: breakMin,
    phaseStartedAtMs: nowMs,
    phaseEndsAtMs: nowMs + focusMin * 60_000,
    memberCount: 1,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };
  if (input.description.trim()) payload.description = input.description.trim().slice(0, 300);
  if (input.activeStreamId) payload.activeStreamId = input.activeStreamId.slice(0, 128);
  if (input.activeStreamTitle) payload.activeStreamTitle = input.activeStreamTitle.slice(0, 120);

  await setDoc(doc(db, "study_groups", groupId), payload);
  await setDoc(doc(db, "study_groups", groupId, "members", user.uid), {
    userId: user.uid,
    displayName: hostName,
    goalText: `Complete ${focusMin}m focus sprint`,
    goalCompleted: false,
    streakDays: 1,
    studyMinutes: 0,
    roomVisibility: "PUBLIC",
    joinedAtMs: nowMs,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  return groupId;
}

export async function togglePomodoroPhaseCloud(
  groupId: string,
  nextPhase: FocusPhase,
  durationMin: number
): Promise<void> {
  if (!db) return;
  const safeId = sanitizeFirestoreId(groupId, "grp");
  const nowMs = Date.now();
  await updateDoc(doc(db, "study_groups", safeId), {
    focusPhase: nextPhase,
    phaseStartedAtMs: nowMs,
    phaseEndsAtMs: nowMs + Math.max(1, Math.min(120, durationMin)) * 60_000,
    updatedAt: serverTimestamp(),
  });
}

export async function postStudyNoteCloud(
  groupId: string,
  user: User,
  input: { timestampLabel: string; noteText: string; streamId?: string }
): Promise<void> {
  if (!db) throw new Error("Firebase is not configured.");
  const safeId = sanitizeFirestoreId(groupId, "grp");
  const noteId = sanitizeFirestoreId(`n_${user.uid.slice(0, 8)}_${Date.now()}`, "note");
  const payload: Record<string, unknown> = {
    userId: user.uid,
    authorName: (user.displayName || user.email?.split("@")[0] || "Learner").slice(0, 80),
    timestampLabel: input.timestampLabel.trim().slice(0, 16) || "00:00",
    noteText: input.noteText.trim().slice(0, 500),
    roomVisibility: "PUBLIC",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };
  if (input.streamId) payload.streamId = input.streamId.slice(0, 128);
  await setDoc(doc(db, "study_groups", safeId, "notes", noteId), payload);
}

export async function deleteManagedOrPersonalStreamCloud(
  uid: string,
  streamId: string,
  target: "personal" | "managed"
): Promise<void> {
  if (!db || !uid) throw new Error("Sign in with Google to delete cloud streams.");
  const safeId = sanitizeFirestoreId(streamId, target === "managed" ? "adm" : "usr");
  const ref =
    target === "managed"
      ? doc(db, "managed_streams", safeId)
      : doc(db, "users", uid, "personal_streams", safeId);
  await deleteDoc(ref);
}

export async function toggleManagedStreamFlagCloud(
  streamId: string,
  patch: {
    published?: boolean;
    featured?: boolean;
    editorialSlot?: CatalogItem["editorialSlot"];
    healthStatus?: CatalogItem["healthStatus"];
  }
): Promise<void> {
  if (!db) throw new Error("Firebase is not configured.");
  const safeId = sanitizeFirestoreId(streamId, "adm");
  const ref = doc(db, "managed_streams", safeId);
  await updateDoc(ref, {
    ...patch,
    updatedAt: serverTimestamp(),
  });
}

export async function deleteCommunityReviewAdminCloud(
  streamId: string,
  reviewOwnerUid: string
): Promise<void> {
  if (!db) throw new Error("Firebase is not configured.");
  const safeStreamId = sanitizeFirestoreId(streamId, "rev");
  const safeUid = sanitizeFirestoreId(reviewOwnerUid, "usr");
  await deleteDoc(doc(db, "media_reviews", safeStreamId, "reviews", safeUid));
}

export async function deleteStudyGroupAdminCloud(groupId: string): Promise<void> {
  if (!db) throw new Error("Firebase is not configured.");
  const safeId = sanitizeFirestoreId(groupId, "grp");
  await deleteDoc(doc(db, "study_groups", safeId));
}

