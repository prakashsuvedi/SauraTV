import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import type { User } from "firebase/auth";
import {
  Baby,
  Bookmark,
  Calendar,
  CheckCircle2,
  Compass,
  ExternalLink,
  Film,
  Flame,
  GraduationCap,
  Heart,
  Home,
  LogIn,
  LogOut,
  MessageSquare,
  Moon,
  PanelLeftClose,
  PanelLeftOpen,
  Play,
  Plus,
  Radio,
  Search,
  Settings as SettingsIcon,
  Sliders,
  Sparkles,
  Star,
  ThumbsUp,
  Tv,
  Volume2,
  X,
  Zap,
} from "lucide-react";
import { AudioAndStoriesHub } from "./components/AudioAndStoriesHub";
import { LiveGuideView, ShortsFeedView } from "./components/GuideAndShorts";
import { ExploreAndAiView, KidsCornerView, StudioView } from "./components/KidsAndStudio";
import { ReviewsHubView } from "./components/ReviewsHubView";
import { SmartMediaImage } from "./components/SmartMediaImage";
import { StudyGroupsView } from "./components/StudyGroupsView";
import { UnifiedPlayer } from "./components/UnifiedPlayer";
import {
  buildCategoryLabel,
  isAudioContent,
  isCinemaMovieContent,
  isKidsContent,
  isLiveTvContent,
  isRecentPositiveMovie,
  isSeriesContent,
  isShortsContent,
  isSportsContent,
  isStudyContent,
  matchesCinemaSubTab,
  type CinemaSubTab,
} from "./services/contentClassifier";
import {
  createStudyGroupCloud,
  isFirebaseWebConfigured,
  mergeGuestDataToCloud,
  postStudyNoteCloud,
  saveFavoriteCloud,
  savePersonalOrManagedStreamCloud,
  savePreferencesCloud,
  saveUserRatingCloud,
  saveWatchHistoryCloud,
  saveWatchlistCloud,
  signInWithGoogleWeb,
  signOutWeb,
  subscribePublicStudyGroups,
  subscribePublishedManagedStreams,
  subscribeRecentCommunityReviews,
  subscribeReviewAggregates,
  subscribeStudyGroupDetail,
  subscribeToAuth,
  subscribeUserSync,
  submitCommunityReviewCloud,
  togglePomodoroPhaseCloud,
  voteHelpfulReviewCloud,
} from "./services/firebaseClient";
import {
  apiUrl,
  isBackendProxyLikelyAvailable,
  isJsonResponse,
  isStaticPagesHost,
  setBackendProxyAvailable,
} from "./services/apiClient";
import type {
  CatalogItem,
  CuratedMovieRanking,
  DailyHabitStats,
  EpgProgram,
  MediaAspectClass,
  MediaReviewAggregate,
  MediaReviewEntry,
  NavTab,
  ReleaseRadarItem,
  ReminderItem,
  SauraThemePalette,
  StudyGroupMember,
  StudyGroupNote,
  StudyGroupRoom,
  UserPreferences,
  UserRating,
  WatchHistoryEntry,
  WatchlistCollection,
} from "./types";

const STORAGE_KEYS = {
  favorites: "sauratv_guest_favorites",
  history: "sauratv_guest_history",
  watchlists: "sauratv_guest_watchlists",
  ratings: "sauratv_guest_ratings",
  personal: "sauratv_guest_personal",
  prefs: "sauratv_user_prefs",
  reminders: "sauratv_reminders",
  habit: "sauratv_daily_habit",
  sidebarCollapsed: "sauratv_sidebar_collapsed",
};

const DEFAULT_PREFS: UserPreferences = {
  themePalette: "BROADCAST_DARK",
  preferredAudioLanguage: "auto",
  maxAllowedRating: "PG-13",
  parentalLockEnabled: false,
  kidsPin: "1234",
  lowLatencyEnabled: true,
  verifiedOnly: false,
  dataSaverEnabled: false,
  hdOnlyVodFilter: false,
  preferredGenres: [],
};

function readStorage<T>(key: string, fallback: T): T {
  try {
    const raw = localStorage.getItem(key);
    return raw ? (JSON.parse(raw) as T) : fallback;
  } catch {
    return fallback;
  }
}

function todayIsoDate(): string {
  return new Date().toISOString().slice(0, 10);
}

const STARTER_STUDY_ROOMS: StudyGroupRoom[] = [
  {
    id: "room_mit_algorithms",
    hostUid: "host_sauratv",
    hostName: "SauraTV Academy",
    title: "MIT 6.006 Algorithms Focus Room",
    subjectArea: "MIT CS",
    description: "25m deep-work lecture sprint paired with Asymptotic Complexity & Trees.",
    visibility: "PUBLIC",
    activeStreamId: "study_mit_6006_algo",
    activeStreamTitle: "MIT 6.006 • Introduction to Algorithms",
    playlistStreamIds: ["study_mit_6006_algo"],
    focusPhase: "FOCUS",
    focusDurationMin: 25,
    breakDurationMin: 5,
    phaseStartedAtMs: Date.now(),
    phaseEndsAtMs: Date.now() + 25 * 60_000,
    memberCount: 14,
  },
  {
    id: "room_nptel_ml",
    hostUid: "host_sauratv",
    hostName: "IIT Study Circle",
    title: "IIT NPTEL Machine Learning Lab",
    subjectArea: "NPTEL Engineering",
    description: "Collaborative engineering notes on gradient descent and neural nets.",
    visibility: "PUBLIC",
    activeStreamId: "study_nptel_ml_iit",
    activeStreamTitle: "IIT NPTEL • Practical Machine Learning",
    playlistStreamIds: ["study_nptel_ml_iit"],
    focusPhase: "FOCUS",
    focusDurationMin: 25,
    breakDurationMin: 5,
    phaseStartedAtMs: Date.now(),
    phaseEndsAtMs: Date.now() + 22 * 60_000,
    memberCount: 9,
  },
];

const STARTER_REVIEWS: MediaReviewEntry[] = [
  {
    id: "starter_rev_1",
    userId: "critic_sauratv_1",
    authorName: "Aarav K.",
    streamId: "yt_12th_fail_review",
    streamTitle: "12th Fail • Critics Consensus",
    starRating: 5,
    headline: "Inspiring pacing that earns every frame",
    reviewText: "Grounded performances and crisp editing make this an unforgettable watch.",
    containsSpoilers: false,
    verdictTag: "MUST_WATCH",
    watchedDateIso: "2026-04-02",
    helpfulCount: 42,
  },
  {
    id: "starter_rev_2",
    userId: "critic_sauratv_2",
    authorName: "Meera S.",
    streamId: "study_mit_6006_algo",
    streamTitle: "MIT 6.006 • Introduction to Algorithms",
    starRating: 5,
    headline: "Best free CS lecture series on Earth",
    reviewText: "Peak finding visual intuition clicks in 15 minutes inside Study Lounge.",
    containsSpoilers: false,
    verdictTag: "HIDDEN_GEM",
    watchedDateIso: "2026-04-04",
    helpfulCount: 29,
  },
];

function aspectToCss(aspect: MediaAspectClass): string {
  switch (aspect) {
    case "POSTER_2_3":
      return "ratio-poster";
    case "SQUARE_1_1":
      return "ratio-square";
    case "VERTICAL_9_16":
      return "ratio-vertical";
    default:
      return "ratio-wide";
  }
}

export function App() {
  const [activeTab, setActiveTab] = useState<NavTab>("HOME");
  const [sidebarCollapsed, setSidebarCollapsed] = useState<boolean>(() =>
    readStorage<boolean>(STORAGE_KEYS.sidebarCollapsed, false)
  );
  const [searchQuery, setSearchQuery] = useState("");
  const [selectedLangFilter, setSelectedLangFilter] = useState<string>("ALL");
  const [cinemaSubTab, setCinemaSubTab] = useState<CinemaSubTab>("ALL");
  const [cinemaEraFilter, setCinemaEraFilter] = useState<"ALL" | "2020s" | "2010s" | "CLASSIC">("ALL");
  const [liveRegionFilter, setLiveRegionFilter] = useState<string>("ALL");
  const [liveCategoryFilter, setLiveCategoryFilter] = useState<string>("ALL");
  const [liveVisibleLimit, setLiveVisibleLimit] = useState<number>(96);
  const [audioInitialSubTab, setAudioInitialSubTab] = useState<"RADIO" | "PODCASTS" | "STORIES">("RADIO");
  const [radarKindFilter, setRadarKindFilter] = useState<"ALL" | "MOVIE" | "SERIES">("ALL");

  const [baseCatalog, setBaseCatalog] = useState<CatalogItem[]>([]);
  const [freeVaultItems, setFreeVaultItems] = useState<CatalogItem[]>([]);
  const [radarItems, setRadarItems] = useState<ReleaseRadarItem[]>([]);
  const [curatedRankings, setCuratedRankings] = useState<CuratedMovieRanking[]>([]);
  const [radioApiStations, setRadioApiStations] = useState<CatalogItem[]>([]);
  const [podcastApiItems, setPodcastApiItems] = useState<CatalogItem[]>([]);
  const [epgPrograms, setEpgPrograms] = useState<EpgProgram[]>([]);
  const [catalogLoading, setCatalogLoading] = useState(true);

  const [currentUser, setCurrentUser] = useState<User | null>(null);
  const [isAdmin, setIsAdmin] = useState(false);
  const [cloudStreams, setCloudStreams] = useState<CatalogItem[]>([]);
  const [personalStreams, setPersonalStreams] = useState<CatalogItem[]>(() =>
    readStorage<CatalogItem[]>(STORAGE_KEYS.personal, [])
  );

  const [favoriteIds, setFavoriteIds] = useState<Set<string>>(
    () => new Set(readStorage<string[]>(STORAGE_KEYS.favorites, []))
  );
  const [watchHistory, setWatchHistory] = useState<Record<string, WatchHistoryEntry>>(() =>
    readStorage<Record<string, WatchHistoryEntry>>(STORAGE_KEYS.history, {})
  );
  const [watchlists, setWatchlists] = useState<WatchlistCollection[]>(() =>
    readStorage<WatchlistCollection[]>(STORAGE_KEYS.watchlists, [
      { id: "wl_weekend", name: "Weekend Picks", description: "Saved for weekend watch", streamIds: [] },
    ])
  );
  const [userRatings, setUserRatings] = useState<Record<string, UserRating>>(() =>
    readStorage<Record<string, UserRating>>(STORAGE_KEYS.ratings, {})
  );
  const [prefs, setPrefs] = useState<UserPreferences>(() =>
    readStorage<UserPreferences>(STORAGE_KEYS.prefs, DEFAULT_PREFS)
  );
  const [reminders, setReminders] = useState<ReminderItem[]>(() =>
    readStorage<ReminderItem[]>(STORAGE_KEYS.reminders, [])
  );
  const [habitStats, setHabitStats] = useState<DailyHabitStats>(() => {
    const today = todayIsoDate();
    const stored = readStorage<DailyHabitStats>(STORAGE_KEYS.habit, {
      currentStreakDays: 1,
      longestStreakDays: 1,
      lastActiveDateIso: today,
      streakFreezeAvailable: true,
      dailyActiveMinutes: 3,
    });
    if (stored.lastActiveDateIso !== today) {
      return {
        ...stored,
        currentStreakDays: stored.currentStreakDays + 1,
        longestStreakDays: Math.max(stored.longestStreakDays, stored.currentStreakDays + 1),
        lastActiveDateIso: today,
        dailyActiveMinutes: 1,
      };
    }
    return stored;
  });

  const [cloudReviews, setCloudReviews] = useState<MediaReviewEntry[]>([]);
  const [localReviews, setLocalReviews] = useState<MediaReviewEntry[]>(STARTER_REVIEWS);
  const [reviewAggregates, setReviewAggregates] = useState<Record<string, MediaReviewAggregate>>({});
  const [cloudStudyRooms, setCloudStudyRooms] = useState<StudyGroupRoom[]>([]);
  const [localStudyRooms, setLocalStudyRooms] = useState<StudyGroupRoom[]>(STARTER_STUDY_ROOMS);
  const [selectedStudyGroupId, setSelectedStudyGroupId] = useState<string>("room_mit_algorithms");
  const [studyMembers, setStudyMembers] = useState<StudyGroupMember[]>([]);
  const [cloudStudyNotes, setCloudStudyNotes] = useState<StudyGroupNote[]>([]);
  const [localStudyNotes, setLocalStudyNotes] = useState<StudyGroupNote[]>([]);
  const [quarantinedIds, setQuarantinedIds] = useState<Set<string>>(() => new Set());

  const [activePlayerItem, setActivePlayerItem] = useState<CatalogItem | null>(null);
  const [activeAudioItem, setActiveAudioItem] = useState<CatalogItem | null>(null);
  const [heroIndex, setHeroIndex] = useState(0);
  const [toastMsg, setToastMsg] = useState<string | null>(null);
  const [kidsModeLocked, setKidsModeLocked] = useState(false);
  const [newWatchlistName, setNewWatchlistName] = useState("");

  const miniAudioRef = useRef<HTMLAudioElement | null>(null);
  const mergedForUidRef = useRef<string | null>(null);

  const showToast = useCallback((msg: string) => {
    setToastMsg(msg);
    window.setTimeout(() => setToastMsg((cur) => (cur === msg ? null : cur)), 3400);
  }, []);

  // Apply theme CSS attribute
  useEffect(() => {
    document.documentElement.setAttribute("data-theme", prefs.themePalette);
    localStorage.setItem(STORAGE_KEYS.prefs, JSON.stringify(prefs));
  }, [prefs]);

  // Persist daily habit streak
  useEffect(() => {
    localStorage.setItem(STORAGE_KEYS.habit, JSON.stringify(habitStats));
  }, [habitStats]);

  // Persist collapsible sidebar preference
  useEffect(() => {
    localStorage.setItem(STORAGE_KEYS.sidebarCollapsed, JSON.stringify(sidebarCollapsed));
  }, [sidebarCollapsed]);

  // Reset Live TV pagination when filters change
  useEffect(() => {
    setLiveVisibleLimit(96);
  }, [liveRegionFilter, liveCategoryFilter, selectedLangFilter, searchQuery]);

  // Initial server catalog, Free World Vaults, Release Radar & EPG load
  // Automatically falls back to ./static-catalog.json on GitHub Pages static hosting.
  useEffect(() => {
    let active = true;
    async function loadStaticFallback() {
      const snapRes = await fetch("./static-catalog.json").catch(() => null);
      if (!active || !snapRes || !isJsonResponse(snapRes)) return;
      const snap = (await snapRes.json()) as {
        items?: CatalogItem[];
        freeVaults?: CatalogItem[];
        rankings?: CuratedMovieRanking[];
        radar?: ReleaseRadarItem[];
        epg?: EpgProgram[];
      };
      if (!active) return;
      setBackendProxyAvailable(false);
      setBaseCatalog(snap.items || []);
      setCuratedRankings(snap.rankings || []);
      setEpgPrograms(snap.epg || []);
      setFreeVaultItems(snap.freeVaults || []);
      setRadarItems(snap.radar || []);
      setRadioApiStations((snap.items || []).filter((i) => i.sourceType === "RADIO_FM"));
      setPodcastApiItems((snap.items || []).filter((i) => i.sourceType === "PODCAST"));
    }

    async function load() {
      try {
        if (isStaticPagesHost()) {
          await loadStaticFallback();
          return;
        }
        const [catRes, epgRes, radRes, podRes, radarRes, vaultRes] = await Promise.all([
          fetch(apiUrl("/api/catalog")).catch(() => null),
          fetch(apiUrl("/api/epg")).catch(() => null),
          fetch(apiUrl("/api/radio")).catch(() => null),
          fetch(apiUrl("/api/podcasts")).catch(() => null),
          fetch(apiUrl("/api/releases/radar")).catch(() => null),
          fetch(apiUrl("/api/free-vaults")).catch(() => null),
        ]);
        if (!active) return;
        if (!catRes || !isJsonResponse(catRes)) {
          await loadStaticFallback();
          return;
        }
        setBackendProxyAvailable(true);
        const data = (await catRes.json()) as {
          items: CatalogItem[];
          rankings: CuratedMovieRanking[];
        };
        setBaseCatalog(data.items || []);
        setCuratedRankings(data.rankings || []);
        if (epgRes && isJsonResponse(epgRes)) {
          const epg = (await epgRes.json()) as { programs: EpgProgram[] };
          setEpgPrograms(epg.programs || []);
        }
        if (radRes && isJsonResponse(radRes)) {
          const rad = (await radRes.json()) as { stations: CatalogItem[] };
          setRadioApiStations(rad.stations || []);
        }
        if (podRes && isJsonResponse(podRes)) {
          const pod = (await podRes.json()) as { podcasts: CatalogItem[] };
          setPodcastApiItems(pod.podcasts || []);
        }
        if (radarRes && isJsonResponse(radarRes)) {
          const rr = (await radarRes.json()) as { items: ReleaseRadarItem[] };
          setRadarItems(rr.items || []);
        }
        if (vaultRes && isJsonResponse(vaultRes)) {
          const vv = (await vaultRes.json()) as { items: CatalogItem[] };
          setFreeVaultItems(vv.items || []);
        }
      } finally {
        if (active) setCatalogLoading(false);
      }
    }
    void load();
    return () => {
      active = false;
    };
  }, []);

  // Published global cloud streams, community reviews & study rooms listeners
  useEffect(() => {
    const u1 = subscribePublishedManagedStreams(setCloudStreams);
    const u2 = subscribeRecentCommunityReviews(setCloudReviews);
    const u3 = subscribeReviewAggregates(setReviewAggregates);
    const u4 = subscribePublicStudyGroups(setCloudStudyRooms);
    return () => {
      u1();
      u2();
      u3();
      u4();
    };
  }, []);

  useEffect(() => {
    return subscribeStudyGroupDetail(selectedStudyGroupId, setStudyMembers, setCloudStudyNotes);
  }, [selectedStudyGroupId]);

  // Auth listener
  useEffect(() => {
    return subscribeToAuth((user) => {
      setCurrentUser(user);
      if (!user) {
        setIsAdmin(false);
        mergedForUidRef.current = null;
      }
    });
  }, []);

  // Full merged catalog (applying quarantine filter)
  const allCatalog = useMemo(() => {
    const map = new Map<string, CatalogItem>();
    for (const item of baseCatalog) map.set(item.id, item);
    for (const item of freeVaultItems) if (!map.has(item.id)) map.set(item.id, item);
    for (const item of radioApiStations) if (!map.has(item.id)) map.set(item.id, item);
    for (const item of podcastApiItems) if (!map.has(item.id)) map.set(item.id, item);
    for (const item of cloudStreams) map.set(item.id, item);
    for (const item of personalStreams) map.set(item.id, item);
    return Array.from(map.values()).map((it) =>
      quarantinedIds.has(it.id) ? { ...it, healthStatus: "QUARANTINED" as const } : it
    );
  }, [baseCatalog, freeVaultItems, radioApiStations, podcastApiItems, cloudStreams, personalStreams, quarantinedIds]);

  const catalogById = useMemo(() => {
    const m = new Map<string, CatalogItem>();
    for (const item of allCatalog) m.set(item.id, item);
    return m;
  }, [allCatalog]);

  // Firestore user listeners + automatic Guest merge on Sign-In
  useEffect(() => {
    if (!currentUser) return;
    const uid = currentUser.uid;

    if (mergedForUidRef.current !== uid) {
      mergedForUidRef.current = uid;
      const gFavs = readStorage<string[]>(STORAGE_KEYS.favorites, []);
      const gHist = readStorage<Record<string, WatchHistoryEntry>>(STORAGE_KEYS.history, {});
      const gLists = readStorage<WatchlistCollection[]>(STORAGE_KEYS.watchlists, []);
      void mergeGuestDataToCloud(uid, catalogById, gFavs, gHist, gLists).catch(() => {});
    }

    return subscribeUserSync(currentUser, {
      onFavorites: setFavoriteIds,
      onHistory: setWatchHistory,
      onWatchlists: setWatchlists,
      onRatings: setUserRatings,
      onPersonalStreams: setPersonalStreams,
      onIsAdmin: setIsAdmin,
      onPreferences: (cloudPrefs) =>
        setPrefs((prev) => ({
          ...prev,
          ...cloudPrefs,
        })),
    });
  }, [currentUser, catalogById]);

  // Reminder polling for Desktop Notifications
  useEffect(() => {
    const timer = window.setInterval(() => {
      const now = Date.now();
      const due = reminders.filter((r) => r.startTimeMillis <= now + 60_000);
      if (due.length === 0) return;
      for (const r of due) {
        if ("Notification" in window && Notification.permission === "granted") {
          new Notification(`Starting on ${r.channelName}`, { body: r.programTitle });
        } else {
          showToast(`Starting now: ${r.programTitle} on ${r.channelName}`);
        }
      }
      const remaining = reminders.filter((r) => r.startTimeMillis > now + 60_000);
      setReminders(remaining);
      localStorage.setItem(STORAGE_KEYS.reminders, JSON.stringify(remaining));
    }, 15_000);
    return () => window.clearInterval(timer);
  }, [reminders, showToast]);

  // Persist guest states locally whenever unauthenticated
  useEffect(() => {
    if (!currentUser) {
      localStorage.setItem(STORAGE_KEYS.favorites, JSON.stringify(Array.from(favoriteIds)));
    }
  }, [favoriteIds, currentUser]);

  useEffect(() => {
    if (!currentUser) {
      localStorage.setItem(STORAGE_KEYS.history, JSON.stringify(watchHistory));
    }
  }, [watchHistory, currentUser]);

  useEffect(() => {
    if (!currentUser) {
      localStorage.setItem(STORAGE_KEYS.watchlists, JSON.stringify(watchlists));
    }
  }, [watchlists, currentUser]);

  // Derived filtered catalog (excludes quarantined broken streams from viewer surfaces)
  const visibleCatalog = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return allCatalog.filter((item) => {
      if (item.healthStatus === "QUARANTINED") return false;
      if (prefs.verifiedOnly && item.verificationStatus !== "VERIFIED") return false;
      if (
        (prefs.parentalLockEnabled || kidsModeLocked) &&
        (item.maturityRating === "PG-13" || item.maturityRating === "TV-14")
      ) {
        return false;
      }
      if (
        selectedLangFilter !== "ALL" &&
        !item.language.toLowerCase().includes(selectedLangFilter.toLowerCase()) &&
        !item.audioLanguages.toLowerCase().includes(selectedLangFilter.toLowerCase())
      ) {
        return false;
      }
      if (q) {
        const hay = `${item.name} ${item.category} ${item.language} ${item.genresCsv} ${item.countryName}`.toLowerCase();
        if (!hay.includes(q)) return false;
      }
      return true;
    });
  }, [allCatalog, prefs.verifiedOnly, prefs.parentalLockEnabled, kidsModeLocked, selectedLangFilter, searchQuery]);

  const heroItems = useMemo(() => {
    const featured = visibleCatalog
      .filter(
        (c) =>
          c.isFeatured &&
          !isStudyContent(c) &&
          !isAudioContent(c) &&
          !isShortsContent(c) &&
          (c.sourceType === "VOD" || c.sourceType === "YOUTUBE" || c.sourceType === "LIVE_TV")
      )
      .sort((a, b) => b.ratingScore - a.ratingScore);
    return featured.slice(0, 8);
  }, [visibleCatalog]);

  const activeHero = heroItems[heroIndex % Math.max(1, heroItems.length)];

  useEffect(() => {
    if (heroItems.length <= 1) return;
    const t = window.setInterval(() => setHeroIndex((i) => (i + 1) % heroItems.length), 6500);
    return () => window.clearInterval(t);
  }, [heroItems.length]);

  const continueWatchingItems = useMemo(() => {
    return Object.values(watchHistory)
      .filter((w) => !w.completed && w.positionMs > 2000)
      .sort((a, b) => b.watchedAtMs - a.watchedAtMs)
      .map((w) => ({ history: w, item: catalogById.get(w.streamId) }))
      .filter((x): x is { history: WatchHistoryEntry; item: CatalogItem } => Boolean(x.item));
  }, [watchHistory, catalogById]);

  const liveTvItems = useMemo(
    () => visibleCatalog.filter((c) => isLiveTvContent(c) && !isSportsContent(c)),
    [visibleCatalog]
  );

  const sportsItems = useMemo(
    () =>
      visibleCatalog.filter(
        (c) => isSportsContent(c) && !isStudyContent(c) && !isAudioContent(c)
      ),
    [visibleCatalog]
  );

  const filteredLiveChannels = useMemo(() => {
    const combined = [...liveTvItems, ...sportsItems];
    return combined.filter((ch) => {
      if (liveRegionFilter !== "ALL") {
        const code = (ch.countryCode || "").toUpperCase();
        if (liveRegionFilter === "GL") {
          if (["NP", "IN", "US", "GB"].includes(code)) return false;
        } else if (code !== liveRegionFilter) {
          return false;
        }
      }
      if (liveCategoryFilter !== "ALL") {
        const cat = `${ch.category} ${ch.genresCsv}`.toLowerCase();
        if (!cat.includes(liveCategoryFilter.toLowerCase())) return false;
      }
      return true;
    });
  }, [liveTvItems, sportsItems, liveRegionFilter, liveCategoryFilter]);

  const allPlayableCinemaMovies = useMemo(() => {
    return visibleCatalog
      .filter((c) => isCinemaMovieContent(c))
      .sort((a, b) => b.ratingScore - a.ratingScore);
  }, [visibleCatalog]);

  const cinemaItems = useMemo(() => {
    const baseList =
      cinemaSubTab === "RANKINGS"
        ? allPlayableCinemaMovies
        : visibleCatalog.filter((c) => matchesCinemaSubTab(c, cinemaSubTab));
    return baseList
      .filter((c) => {
        if (cinemaEraFilter === "2020s") return c.releaseYear >= 2020;
        if (cinemaEraFilter === "2010s") return c.releaseYear >= 2010 && c.releaseYear < 2020;
        if (cinemaEraFilter === "CLASSIC") return c.releaseYear > 0 && c.releaseYear < 2010;
        return true;
      })
      .sort((a, b) => {
        if (b.ratingScore !== a.ratingScore) return b.ratingScore - a.ratingScore;
        return b.releaseYear - a.releaseYear;
      });
  }, [visibleCatalog, allPlayableCinemaMovies, cinemaSubTab, cinemaEraFilter]);

  const seriesItems = useMemo(
    () => visibleCatalog.filter((c) => isSeriesContent(c)),
    [visibleCatalog]
  );

  const kidsItems = useMemo(
    () => allCatalog.filter((c) => c.healthStatus !== "QUARANTINED" && isKidsContent(c)),
    [allCatalog]
  );

  const shortsItems = useMemo(
    () =>
      allCatalog
        .filter((c) => c.healthStatus !== "QUARANTINED" && isShortsContent(c))
        .slice(0, 48),
    [allCatalog]
  );

  const radioStations = useMemo(
    () => allCatalog.filter((c) => c.healthStatus !== "QUARANTINED" && c.sourceType === "RADIO_FM"),
    [allCatalog]
  );

  const podcasts = useMemo(
    () => allCatalog.filter((c) => c.healthStatus !== "QUARANTINED" && c.sourceType === "PODCAST"),
    [allCatalog]
  );

  const recentPositiveMovies = useMemo(() => {
    return visibleCatalog
      .filter((c) => isRecentPositiveMovie(c))
      .sort((a, b) => {
        const aPin = a.editorialSlot === "RECENT_POSITIVE" ? 1 : 0;
        const bPin = b.editorialSlot === "RECENT_POSITIVE" ? 1 : 0;
        if (aPin !== bPin) return bPin - aPin;
        if (b.releaseYear !== a.releaseYear) return b.releaseYear - a.releaseYear;
        return b.ratingScore - a.ratingScore;
      });
  }, [visibleCatalog]);

  const openStudyCourses = useMemo(() => {
    return allCatalog.filter((c) => c.healthStatus !== "QUARANTINED" && isStudyContent(c));
  }, [allCatalog]);

  const mergedReviews = useMemo(() => {
    const map = new Map<string, MediaReviewEntry>();
    for (const r of [...cloudReviews, ...localReviews]) {
      map.set(`${r.streamId}_${r.userId}`, r);
    }
    return Array.from(map.values());
  }, [cloudReviews, localReviews]);

  const mergedStudyRooms = useMemo(() => {
    const map = new Map<string, StudyGroupRoom>();
    for (const r of [...cloudStudyRooms, ...localStudyRooms]) {
      map.set(r.id, r);
    }
    return Array.from(map.values());
  }, [cloudStudyRooms, localStudyRooms]);

  const mergedStudyNotes = useMemo(() => {
    const map = new Map<string, StudyGroupNote>();
    for (const n of [...cloudStudyNotes, ...localStudyNotes.filter((ln) => ln.streamId === selectedStudyGroupId || !ln.streamId)]) {
      map.set(n.id, n);
    }
    return Array.from(map.values());
  }, [cloudStudyNotes, localStudyNotes, selectedStudyGroupId]);

  const handleToggleFavorite = async (item: CatalogItem) => {
    const nextFav = !favoriteIds.has(item.id);
    setFavoriteIds((prev) => {
      const next = new Set(prev);
      if (nextFav) next.add(item.id);
      else next.delete(item.id);
      return next;
    });
    if (currentUser) {
      await saveFavoriteCloud(currentUser.uid, item, nextFav).catch(() => {});
    }
    showToast(nextFav ? `Added ${item.name} to Favorites` : `Removed from Favorites`);
  };

  const handleSaveProgress = useCallback(
    (item: CatalogItem, positionMs: number, durationMs: number) => {
      const completed = durationMs > 0 && positionMs >= durationMs * 0.92;
      const entry: WatchHistoryEntry = {
        streamId: item.id,
        title: item.name,
        sourceType: item.sourceType,
        thumbnailUrl: item.logoUrl,
        category: item.category,
        durationLabel: item.durationLabel,
        positionMs,
        durationMs,
        completed,
        seriesId: item.seriesId,
        seasonNumber: item.seasonNumber,
        episodeNumber: item.episodeNumber,
        watchedAtMs: Date.now(),
      };
      setWatchHistory((prev) => ({ ...prev, [item.id]: entry }));
      if (currentUser) {
        void saveWatchHistoryCloud(currentUser.uid, entry).catch(() => {});
      }
    },
    [currentUser]
  );

  const handleRateItem = async (item: CatalogItem, score: number) => {
    const rating: UserRating = { streamId: item.id, rating: score, reviewNote: "" };
    setUserRatings((prev) => ({ ...prev, [item.id]: rating }));
    localStorage.setItem(STORAGE_KEYS.ratings, JSON.stringify({ ...userRatings, [item.id]: rating }));
    if (currentUser) {
      await saveUserRatingCloud(currentUser.uid, rating).catch(() => {});
    }
    showToast(`Rated ${item.name} ${score}/5 stars`);
  };

  const handleToggleReminder = async (channel: CatalogItem, prog: EpgProgram) => {
    if ("Notification" in window && Notification.permission === "default") {
      await Notification.requestPermission().catch(() => {});
    }
    const exists = reminders.some((r) => r.programId === prog.id);
    const next = exists
      ? reminders.filter((r) => r.programId !== prog.id)
      : [
          ...reminders,
          {
            programId: prog.id,
            channelId: channel.id,
            channelName: channel.name,
            programTitle: prog.title,
            startTimeMillis: prog.startTimeMillis,
          },
        ];
    setReminders(next);
    localStorage.setItem(STORAGE_KEYS.reminders, JSON.stringify(next));
    showToast(exists ? "Reminder removed" : `Reminder set for ${prog.title}`);
  };

  const handleSavePrefs = async (patch: Partial<UserPreferences>) => {
    const updated = { ...prefs, ...patch };
    setPrefs(updated);
    if (currentUser) {
      await savePreferencesCloud(currentUser.uid, updated).catch(() => {});
    }
  };

  const handlePlayAudio = (item: CatalogItem) => {
    setActiveAudioItem(item);
    if (miniAudioRef.current) {
      miniAudioRef.current.src = isBackendProxyLikelyAvailable()
        ? apiUrl(`/api/proxy/stream?url=${encodeURIComponent(item.streamUrl)}`)
        : item.streamUrl;
      miniAudioRef.current.play().catch(() => {});
    }
  };

  const addHabitMinutes = useCallback((mins: number) => {
    const today = todayIsoDate();
    setHabitStats((prev) => ({
      ...prev,
      currentStreakDays: prev.lastActiveDateIso === today ? prev.currentStreakDays : prev.currentStreakDays + 1,
      longestStreakDays: Math.max(prev.longestStreakDays, prev.currentStreakDays),
      lastActiveDateIso: today,
      dailyActiveMinutes: Math.min(180, prev.dailyActiveMinutes + mins),
    }));
  }, []);

  const triggerInstantPlay = () => {
    const resume = continueWatchingItems[0]?.item;
    const candidate = resume || recentPositiveMovies[0] || liveTvItems[0] || visibleCatalog[0];
    if (candidate) {
      addHabitMinutes(2);
      setActivePlayerItem(candidate);
    }
  };

  const renderUniformThumb = (
    item: CatalogItem,
    customBadge?: string,
    forcedAspect?: MediaAspectClass
  ) => {
    // Enforce uniform card aspect ratios inside every grid & rail so rows never stretch unevenly.
    const defaultAspect: MediaAspectClass =
      item.sourceType === "RADIO_FM" || item.sourceType === "PODCAST"
        ? "SQUARE_1_1"
        : item.sourceType === "TIKTOK"
        ? "VERTICAL_9_16"
        : "WIDESCREEN_16_9";
    const aspect = forcedAspect || defaultAspect;
    const ratioClass = aspectToCss(aspect);
    const rawArt = item.posterUrl || item.logoUrl;
    const label = customBadge || (item.sourceType === "LIVE_TV" ? "LIVE" : item.qualityLabel);

    return (
      <div className={`thumb-wrap ${ratioClass}`}>
        {item.sourceType === "LIVE_TV" ? (
          <div className="live-stage-plate">
            <div className="live-logo-pill">
              <SmartMediaImage
                src={rawArt}
                alt={item.name}
                category={item.category}
                aspectClass="WIDESCREEN_16_9"
              />
            </div>
          </div>
        ) : (
          <SmartMediaImage
            src={rawArt}
            alt={item.name}
            category={buildCategoryLabel(item)}
            aspectClass={aspect}
          />
        )}
        <div className="thumb-play-overlay" aria-hidden="true">
          <div className="thumb-play-circle">
            <Play size={18} fill="currentColor" />
          </div>
        </div>
        <span
          className={`badge ${item.sourceType === "LIVE_TV" ? "live" : "quality"}`}
          style={{ position: "absolute", top: 8, left: 8, zIndex: 2 }}
        >
          {item.sourceType === "LIVE_TV" && (
            <span className="live-dot" style={{ width: 6, height: 6, marginRight: 5 }} />
          )}
          {label}
        </span>
      </div>
    );
  };

  const renderMediaRail = (
    title: string,
    items: CatalogItem[],
    seeAllTab?: NavTab,
    railVariant: "default" | "wide" | "square" = "wide"
  ) => {
    if (items.length === 0) return null;
    const railClass =
      railVariant === "wide"
        ? "rail-scroll wide-rail"
        : railVariant === "square"
        ? "rail-scroll square-rail"
        : "rail-scroll wide-rail";
    const cardAspect: MediaAspectClass =
      railVariant === "square" ? "SQUARE_1_1" : "WIDESCREEN_16_9";
    return (
      <section>
        <div className="section-header">
          <h2 style={{ margin: 0, fontSize: 19 }}>{title}</h2>
          {seeAllTab && (
            <button type="button" className="pill-btn compact" onClick={() => setActiveTab(seeAllTab)}>
              View All
            </button>
          )}
        </div>
        <div className={railClass}>
          {items.slice(0, 18).map((item) => (
            <div
              key={item.id}
              className="media-card"
              onClick={() => {
                addHabitMinutes(2);
                setActivePlayerItem(item);
              }}
              role="button"
              tabIndex={0}
              onKeyDown={(e) => {
                if (e.key === "Enter") setActivePlayerItem(item);
              }}
            >
              {renderUniformThumb(item, undefined, cardAspect)}
              <div className="card-body">
                <div className="card-title">{item.name}</div>
                <div className="card-meta">
                  {item.flagEmoji} {item.language} • {buildCategoryLabel(item)} • ★{" "}
                  {item.ratingScore.toFixed(1)}
                </div>
              </div>
            </div>
          ))}
        </div>
      </section>
    );
  };

  const navGroups: Array<{
    label: string;
    items: Array<{ id: NavTab; label: string; icon: typeof Home }>;
  }> = kidsModeLocked
    ? [
        {
          label: "KIDS MODE",
          items: [
            { id: "KIDS", label: "Kids Corner", icon: Baby },
            { id: "AUDIO_STORIES", label: "Bedtime Stories", icon: Moon },
          ],
        },
      ]
    : [
        {
          label: "DISCOVER",
          items: [
            { id: "HOME", label: "Home", icon: Home },
            { id: "LIVE_TV", label: "Live TV", icon: Tv },
            { id: "GUIDE", label: "Live Guide", icon: Calendar },
            { id: "CINEMA", label: "Cinema & Series", icon: Film },
            { id: "SHORTS", label: "Reels", icon: Flame },
          ],
        },
        {
          label: "COMMUNITY",
          items: [
            { id: "REVIEWS", label: "Movie Reviews", icon: MessageSquare },
            { id: "STUDY", label: "Study Lounge", icon: GraduationCap },
            { id: "AUDIO_STORIES", label: "Radio & Stories", icon: Radio },
            { id: "KIDS", label: "Kids Corner", icon: Baby },
          ],
        },
        {
          label: "LIBRARY",
          items: [
            { id: "EXPLORE", label: "Explore & AI", icon: Compass },
            { id: "WATCHLIST", label: "Watchlist", icon: Bookmark },
          ],
        },
        {
          label: "MANAGE",
          items: [
            { id: "STUDIO", label: "Studio", icon: Sliders },
            { id: "SETTINGS", label: "Settings", icon: SettingsIcon },
          ],
        },
      ];

  const flatNavItems = useMemo(
    () => navGroups.flatMap((g) => g.items),
    [kidsModeLocked]
  );

  const activePlayerNextEpisode = useMemo(() => {
    if (!activePlayerItem?.seriesId) return null;
    const episodes = allCatalog
      .filter((c) => c.seriesId === activePlayerItem.seriesId)
      .sort((a, b) => (a.episodeNumber || 0) - (b.episodeNumber || 0));
    const idx = episodes.findIndex((e) => e.id === activePlayerItem.id);
    return idx >= 0 && idx + 1 < episodes.length ? episodes[idx + 1] : null;
  }, [activePlayerItem, allCatalog]);

  const activePlayerSimilar = useMemo(() => {
    if (!activePlayerItem) return [];
    const activeIsStudy = isStudyContent(activePlayerItem);
    return allCatalog
      .filter(
        (c) =>
          c.id !== activePlayerItem.id &&
          c.healthStatus !== "QUARANTINED" &&
          isStudyContent(c) === activeIsStudy &&
          (c.category === activePlayerItem.category || c.language === activePlayerItem.language)
      )
      .slice(0, 8);
  }, [activePlayerItem, allCatalog]);

  return (
    <div className={`app-shell ${sidebarCollapsed ? "sidebar-collapsed" : ""}`}>
      {/* Collapsible Desktop Navigation Sidebar */}
      <aside className="nav-rail" aria-label="Main navigation">
        <div className="brand-lockup">
          <img
            src="./sauratv-logo.png"
            alt="SauraTV Logo"
            className="brand-logo"
            onClick={() => setActiveTab(kidsModeLocked ? "KIDS" : "HOME")}
          />
          <button
            type="button"
            className="sidebar-toggle-btn"
            onClick={() => setSidebarCollapsed((c) => !c)}
            title={sidebarCollapsed ? "Expand sidebar" : "Collapse sidebar"}
            aria-label={sidebarCollapsed ? "Expand sidebar" : "Collapse sidebar"}
          >
            {sidebarCollapsed ? <PanelLeftOpen size={16} /> : <PanelLeftClose size={16} />}
          </button>
        </div>
        {navGroups.map((group) => (
          <div key={group.label} style={{ display: "flex", flexDirection: "column", gap: 3 }}>
            <div className="nav-section-label">{group.label}</div>
            {group.items.map((nav) => {
              const Icon = nav.icon;
              return (
                <button
                  key={nav.id}
                  type="button"
                  title={sidebarCollapsed ? nav.label : undefined}
                  aria-label={nav.label}
                  className={`nav-btn ${activeTab === nav.id ? "active" : ""}`}
                  onClick={() => {
                    if (nav.id === "KIDS") setKidsModeLocked(true);
                    if (nav.id === "AUDIO_STORIES" && kidsModeLocked) {
                      setAudioInitialSubTab("STORIES");
                    }
                    setActiveTab(nav.id);
                  }}
                >
                  <Icon size={18} />
                  <span className="nav-btn-label">{nav.label}</span>
                </button>
              );
            })}
          </div>
        ))}
      </aside>

      {/* Main Content */}
      <main className="main-area">
        <header className="top-bar">
          <div className="search-box">
            <Search size={16} color="var(--text-muted)" />
            <input
              type="search"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Search Nepali, Hindi, English cinema, Live TV, Radio..."
              aria-label="Search SauraTV catalog"
            />
          </div>

          <div style={{ display: "flex", alignItems: "center", gap: 8, flexWrap: "wrap" }}>
            <div className="segmented-control" role="group" aria-label="Language filter">
              {(["ALL", "Nepali", "Hindi", "English"] as const).map((lang) => (
                <button
                  key={lang}
                  type="button"
                  className={`seg-btn ${selectedLangFilter === lang ? "active" : ""}`}
                  onClick={() => setSelectedLangFilter(lang)}
                >
                  {lang}
                </button>
              ))}
            </div>

            <span
              className="badge verified"
              title="Daily SauraTV Streak"
              style={{ padding: "6px 10px" }}
            >
              🔥 {habitStats.currentStreakDays}d Streak
            </span>

            <button
              type="button"
              className="pill-btn primary"
              onClick={triggerInstantPlay}
            >
              <Zap size={14} /> {continueWatchingItems[0] ? "Resume" : "Instant Play"}
            </button>

            {currentUser ? (
              <button
                type="button"
                className="pill-btn"
                onClick={() => void signOutWeb()}
                title={currentUser.email || "Signed in"}
              >
                <CheckCircle2 size={14} color="#22C58B" />
                {currentUser.displayName?.split(" ")[0] || "Account"}
                <LogOut size={14} />
              </button>
            ) : (
              <button
                type="button"
                className="pill-btn"
                onClick={() => {
                  void signInWithGoogleWeb().catch((err) =>
                    showToast(err instanceof Error ? err.message : "Sign-in unavailable")
                  );
                }}
              >
                <LogIn size={14} /> Sign in
              </button>
            )}
          </div>
        </header>

        {activeTab === "HOME" && (
          <div className="page-container">
            {activeHero && (
              <section className="hero-banner">
                <div className="hero-content">
                  <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
                    <span className="badge live">
                      {activeHero.sourceType === "LIVE_TV" ? "LIVE NOW" : "FEATURED"}
                    </span>
                    <span className="badge quality">{activeHero.qualityLabel}</span>
                    <span className="badge verified">★ {activeHero.ratingScore.toFixed(1)}</span>
                  </div>
                  <h1 style={{ margin: 0, fontSize: 32 }}>{activeHero.name}</h1>
                  <p style={{ margin: 0, color: "var(--text-muted)", maxWidth: 520, fontSize: 14 }}>
                    {activeHero.flagEmoji} {activeHero.language} • {activeHero.category} —{" "}
                    {activeHero.description || activeHero.probeSummary}
                  </p>
                  <div style={{ display: "flex", gap: 10, marginTop: 6, flexWrap: "wrap" }}>
                    <button
                      type="button"
                      className="pill-btn primary"
                      onClick={() => {
                        addHabitMinutes(2);
                        setActivePlayerItem(activeHero);
                      }}
                    >
                      <Play size={15} /> Watch Now
                    </button>
                    <button
                      type="button"
                      className="pill-btn"
                      onClick={() => void handleToggleFavorite(activeHero)}
                    >
                      <Heart size={15} /> {favoriteIds.has(activeHero.id) ? "Saved" : "Save"}
                    </button>
                  </div>
                </div>
                <div className="hero-media">
                  <SmartMediaImage
                    src={activeHero.backdropUrl || activeHero.posterUrl || activeHero.logoUrl}
                    alt={activeHero.name}
                    category={buildCategoryLabel(activeHero)}
                    aspectClass="WIDESCREEN_16_9"
                    loading="eager"
                  />
                </div>
              </section>
            )}

            {/* Step 2: Daily Streak & One-Tap Concierge */}
            <section className="glass-panel" style={{ padding: 16, marginBottom: 20, display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 14 }}>
              <div style={{ flex: 1, minWidth: 230 }}>
                <div style={{ display: "flex", alignItems: "center", gap: 10, marginBottom: 6 }}>
                  <span className="badge verified">🔥 {habitStats.currentStreakDays}-Day Habit Streak</span>
                  <span style={{ fontSize: 12, color: "var(--text-muted)" }}>
                    {habitStats.dailyActiveMinutes} / 15 min daily goal
                  </span>
                </div>
                <div className="consensus-track">
                  <div
                    className="consensus-fill"
                    style={{ width: `${Math.min(100, Math.round((habitStats.dailyActiveMinutes / 15) * 100))}%` }}
                  />
                </div>
              </div>
              <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
                <button type="button" className="pill-btn primary" onClick={triggerInstantPlay}>
                  <Zap size={14} /> {continueWatchingItems[0] ? `Resume ${continueWatchingItems[0].item.name.slice(0, 18)}` : "One-Tap Instant Play"}
                </button>
                <button
                  type="button"
                  className="pill-btn"
                  onClick={() => {
                    setAudioInitialSubTab("STORIES");
                    setActiveTab("AUDIO_STORIES");
                  }}
                >
                  <Moon size={14} /> Bedtime Stories
                </button>
                <button type="button" className="pill-btn" onClick={() => setActiveTab("STUDY")}>
                  <GraduationCap size={14} /> Study Lounge
                </button>
                <button type="button" className="pill-btn" onClick={() => setActiveTab("REVIEWS")}>
                  <MessageSquare size={14} /> Movie Reviews
                </button>
              </div>
            </section>

            {catalogLoading && (
              <p style={{ color: "var(--text-muted)" }}>Loading verified SauraTV streams...</p>
            )}

            {continueWatchingItems.length > 0 && (
              <section>
                <div className="section-header">
                  <h2 style={{ margin: 0, fontSize: 19 }}>Continue Watching</h2>
                </div>
                <div className="rail-scroll wide-rail">
                  {continueWatchingItems.map(({ history, item }) => {
                    const pct =
                      history.durationMs > 0
                        ? Math.min(100, Math.round((history.positionMs / history.durationMs) * 100))
                        : 15;
                    return (
                      <div
                        key={item.id}
                        className="media-card"
                        onClick={() => setActivePlayerItem(item)}
                      >
                        <div className="thumb-wrap ratio-wide">
                          <SmartMediaImage
                            src={item.posterUrl || item.logoUrl}
                            alt={item.name}
                            category={buildCategoryLabel(item)}
                            aspectClass="WIDESCREEN_16_9"
                          />
                          <div className="thumb-play-overlay" aria-hidden="true">
                            <div className="thumb-play-circle">
                              <Play size={18} fill="currentColor" />
                            </div>
                          </div>
                        </div>
                        <div className="progress-bar-track">
                          <div className="progress-bar-fill" style={{ width: `${pct}%` }} />
                        </div>
                        <div className="card-body">
                          <div className="card-title">{item.name}</div>
                          <div className="card-meta" style={{ color: "var(--accent-soft)" }}>
                            {pct}% watched
                          </div>
                        </div>
                      </div>
                    );
                  })}
                </div>
              </section>
            )}

            {/* Step 3: Recent Movies with Wide Positive Reviews (>= 80%, uniform 16:9) */}
            {recentPositiveMovies.length > 0 && (
              <section>
                <div className="section-header">
                  <h2 style={{ margin: 0, fontSize: 19 }}>
                    Recent Movies • Wide Positive Reviews (80%+)
                  </h2>
                  <button type="button" className="pill-btn compact" onClick={() => setActiveTab("REVIEWS")}>
                    Reviews Hub
                  </button>
                </div>
                <div className="rail-scroll wide-rail">
                  {recentPositiveMovies.slice(0, 16).map((item) => {
                    const pct = item.criticPositivePct ?? Math.min(98, Math.round(item.ratingScore * 20));
                    return (
                      <div
                        key={`pos_${item.id}`}
                        className="media-card"
                        onClick={() => {
                          addHabitMinutes(2);
                          setActivePlayerItem(item);
                        }}
                      >
                        {renderUniformThumb(item, `${pct}% +`, "WIDESCREEN_16_9")}
                        <div className="card-body">
                          <div className="card-title">{item.name}</div>
                          <div className="card-meta">
                            {item.releaseYear} • {item.language} • ★ {item.ratingScore.toFixed(1)}
                          </div>
                        </div>
                      </div>
                    );
                  })}
                </div>
              </section>
            )}

            {/* Step 4: Latest Movie & Series Releases Radar (uniform 2:3 posters) */}
            {radarItems.length > 0 && (
              <section>
                <div className="section-header">
                  <h2 style={{ margin: 0, fontSize: 19 }}>Latest Movie & Series Release Radar</h2>
                  <div style={{ display: "flex", gap: 6 }}>
                    {(["ALL", "MOVIE", "SERIES"] as const).map((k) => (
                      <button
                        key={k}
                        type="button"
                        className={`pill-btn compact ${radarKindFilter === k ? "primary" : ""}`}
                        onClick={() => setRadarKindFilter(k)}
                      >
                        {k === "ALL" ? "All" : k === "MOVIE" ? "Movies" : "Series"}
                      </button>
                    ))}
                  </div>
                </div>
                <div className="rail-scroll">
                  {radarItems
                    .filter((r) => radarKindFilter === "ALL" || r.mediaKind === radarKindFilter)
                    .slice(0, 16)
                    .map((radar) => {
                      return (
                        <div key={radar.id} className="media-card">
                          <div
                            className="thumb-wrap ratio-poster"
                            onClick={() => {
                              const linked = radar.playableStreamId
                                ? catalogById.get(radar.playableStreamId)
                                : undefined;
                              if (linked) {
                                setActivePlayerItem(linked);
                              } else {
                                window.open(radar.trailerSearchUrl, "_blank", "noopener,noreferrer");
                              }
                            }}
                          >
                            <SmartMediaImage
                              src={radar.posterUrl}
                              alt={radar.title}
                              category={radar.platformTag}
                              aspectClass="POSTER_2_3"
                            />
                            <span className="badge verified" style={{ position: "absolute", top: 8, left: 8, zIndex: 2 }}>
                              {radar.positiveConsensusPct}%
                            </span>
                            <span className="badge quality" style={{ position: "absolute", top: 8, right: 8, zIndex: 2 }}>
                              {radar.mediaKind}
                            </span>
                          </div>
                          <div style={{ padding: 12, display: "grid", gap: 6 }}>
                            <div
                              style={{
                                fontWeight: 700,
                                fontSize: 14,
                                overflow: "hidden",
                                textOverflow: "ellipsis",
                                whiteSpace: "nowrap",
                              }}
                            >
                              {radar.title}
                            </div>
                            <div style={{ fontSize: 11, color: "var(--accent-soft)" }}>
                              {radar.platformTag} • {radar.countdownLabel}
                            </div>
                            <div style={{ display: "flex", gap: 6 }}>
                              <a
                                href={radar.trailerSearchUrl}
                                target="_blank"
                                rel="noopener noreferrer"
                                className="pill-btn"
                                style={{ fontSize: 11, padding: "4px 8px", textDecoration: "none" }}
                              >
                                <Play size={11} /> Trailer
                              </a>
                              <a
                                href={radar.watchProviderUrl}
                                target="_blank"
                                rel="noopener noreferrer"
                                className="pill-btn"
                                style={{ fontSize: 11, padding: "4px 8px", textDecoration: "none" }}
                              >
                                <ExternalLink size={11} /> Watch
                              </a>
                            </div>
                          </div>
                        </div>
                      );
                    })}
                </div>
              </section>
            )}

            {/* Step 5: Study Groups & Open Courses */}
            {(mergedStudyRooms.length > 0 || openStudyCourses.length > 0) && (
              <section>
                <div className="section-header">
                  <h2 style={{ margin: 0, fontSize: 19 }}>
                    Study Groups & Open University Courses (MIT • NPTEL • NASA+)
                  </h2>
                  <button type="button" className="pill-btn" onClick={() => setActiveTab("STUDY")}>
                    Open Lounge
                  </button>
                </div>
                <div className="rail-scroll wide-rail">
                  {mergedStudyRooms.slice(0, 4).map((room) => (
                    <div
                      key={room.id}
                      className="media-card"
                      style={{ padding: 14, gap: 8 }}
                      onClick={() => {
                        setSelectedStudyGroupId(room.id);
                        setActiveTab("STUDY");
                      }}
                    >
                      <span className="badge verified">
                        {room.subjectArea} • {room.focusDurationMin}m Sprint
                      </span>
                      <div style={{ fontWeight: 700, fontSize: 15 }}>{room.title}</div>
                      <div style={{ fontSize: 12, color: "var(--text-muted)" }}>
                        {room.memberCount} learners active • {room.description}
                      </div>
                    </div>
                  ))}
                  {openStudyCourses.slice(0, 8).map((course) => (
                    <div
                      key={course.id}
                      className="media-card"
                      onClick={() => {
                        addHabitMinutes(3);
                        setActivePlayerItem(course);
                      }}
                    >
                      {renderUniformThumb(course, course.sourceOrigin.slice(0, 14))}
                      <div style={{ padding: 12 }}>
                        <div
                          style={{
                            fontWeight: 700,
                            fontSize: 14,
                            overflow: "hidden",
                            textOverflow: "ellipsis",
                            whiteSpace: "nowrap",
                          }}
                        >
                          {course.name}
                        </div>
                        <div style={{ fontSize: 12, color: "var(--text-muted)", marginTop: 4 }}>
                          {course.durationLabel} • Free Open Edu
                        </div>
                      </div>
                    </div>
                  ))}
                </div>
              </section>
            )}

            {/* Step 6: Live TV (16:9 Stage Plates) & FM Radio (1:1 Square Tiles) */}
            {renderMediaRail("Verified Live TV Broadcasts", liveTvItems, "LIVE_TV", "wide")}
            {renderMediaRail("Live FM Radio Stations", radioStations, "AUDIO_STORIES", "square")}

            {/* Step 7: Trending Community Reviews Preview */}
            {mergedReviews.length > 0 && (
              <section>
                <div className="section-header">
                  <h2 style={{ margin: 0, fontSize: 19 }}>Trending Community Reviews</h2>
                  <button type="button" className="pill-btn" onClick={() => setActiveTab("REVIEWS")}>
                    Write Review
                  </button>
                </div>
                <div className="rail-scroll wide-rail">
                  {mergedReviews.slice(0, 8).map((rev) => (
                    <div
                      key={`hrev_${rev.id}_${rev.streamId}`}
                      className="media-card"
                      style={{ padding: 14, gap: 8 }}
                      onClick={() => setActiveTab("REVIEWS")}
                    >
                      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
                        <strong style={{ fontSize: 13 }}>{rev.streamTitle}</strong>
                        <span className="badge verified">
                          <Star size={11} /> {rev.starRating}
                        </span>
                      </div>
                      <div style={{ fontWeight: 600, fontSize: 13 }}>{rev.headline}</div>
                      <div style={{ fontSize: 12, color: "var(--text-muted)" }}>
                        {rev.containsSpoilers ? "Tap to reveal in Reviews Hub" : rev.reviewText}
                      </div>
                      <div style={{ display: "flex", justifyContent: "space-between", fontSize: 11, color: "var(--accent-soft)", marginTop: "auto" }}>
                        <span>{rev.authorName}</span>
                        <span>
                          <ThumbsUp size={11} /> {rev.helpfulCount}
                        </span>
                      </div>
                    </div>
                  ))}
                </div>
              </section>
            )}

            {/* Step 8: Series, Sports & Kids */}
            {renderMediaRail("Top Rated Cinema & Trending", cinemaItems, "CINEMA", "default")}
            {renderMediaRail("Binge Series & Classic Shows", seriesItems, "CINEMA", "default")}
            {renderMediaRail("Sports & Partner Portals", sportsItems, "LIVE_TV", "wide")}
            {renderMediaRail("Kids & Family Cartoons", kidsItems, "KIDS", "wide")}
          </div>
        )}

        {activeTab === "LIVE_TV" && (
          <div className="page-container">
            <div className="section-header" style={{ marginTop: 4 }}>
              <div>
                <h1 style={{ margin: 0, fontSize: 26 }}>Live TV & Global Broadcasts</h1>
                <div style={{ fontSize: 13, color: "var(--text-muted)", marginTop: 4 }}>
                  Showing {Math.min(liveVisibleLimit, filteredLiveChannels.length)} of{" "}
                  {filteredLiveChannels.length} live channels across Nepal, India, US, UK & World
                </div>
              </div>
              <div className="segmented-control" role="group" aria-label="Region filter">
                {(
                  [
                    ["ALL", "All"],
                    ["NP", "Nepal"],
                    ["IN", "India"],
                    ["US", "USA"],
                    ["GB", "UK"],
                    ["GL", "Global"],
                  ] as const
                ).map(([code, label]) => (
                  <button
                    key={code}
                    type="button"
                    className={`seg-btn ${liveRegionFilter === code ? "active" : ""}`}
                    onClick={() => setLiveRegionFilter(code)}
                  >
                    {label}
                  </button>
                ))}
              </div>
            </div>

            <div style={{ display: "flex", gap: 6, flexWrap: "wrap", marginBottom: 18 }}>
              {[
                "ALL",
                "News",
                "Sports",
                "Entertainment",
                "Movies",
                "Music",
                "Devotional",
                "Kids",
                "Comedy",
                "Infotainment",
              ].map((cat) => (
                <button
                  key={cat}
                  type="button"
                  className={`pill-btn compact ${liveCategoryFilter === cat ? "primary" : ""}`}
                  onClick={() => setLiveCategoryFilter(cat)}
                >
                  {cat}
                </button>
              ))}
            </div>

            {filteredLiveChannels.length === 0 ? (
              <div
                style={{
                  padding: 36,
                  textAlign: "center",
                  background: "var(--surface)",
                  border: "1px solid var(--border)",
                  borderRadius: 16,
                  color: "var(--text-muted)",
                }}
              >
                No live channels match this filter yet. Try switching region or category to All.
              </div>
            ) : (
              <>
                <div className="media-grid wide-grid">
                  {filteredLiveChannels.slice(0, liveVisibleLimit).map((ch) => (
                    <div key={ch.id} className="media-card" onClick={() => setActivePlayerItem(ch)}>
                      {renderUniformThumb(ch, "LIVE", "WIDESCREEN_16_9")}
                      <div className="card-body">
                        <div className="card-title">{ch.name}</div>
                        <div className="card-meta">
                          {ch.flagEmoji} {ch.countryName} • {ch.category}
                        </div>
                      </div>
                    </div>
                  ))}
                </div>
                {liveVisibleLimit < filteredLiveChannels.length && (
                  <div style={{ display: "flex", justifyContent: "center", marginTop: 22 }}>
                    <button
                      type="button"
                      className="pill-btn primary"
                      onClick={() => setLiveVisibleLimit((n) => n + 96)}
                    >
                      Load More Channels ({filteredLiveChannels.length - liveVisibleLimit} remaining)
                    </button>
                  </div>
                )}
              </>
            )}
          </div>
        )}

        {activeTab === "GUIDE" && (
          <LiveGuideView
            channels={visibleCatalog}
            programs={epgPrograms}
            reminders={reminders}
            onPlayChannel={setActivePlayerItem}
            onToggleReminder={(ch, prog) => void handleToggleReminder(ch, prog)}
          />
        )}

        {activeTab === "CINEMA" && (
          <div className="page-container">
            <div className="section-header" style={{ marginTop: 4 }}>
              <div>
                <h1 style={{ margin: 0, fontSize: 26 }}>Cinema, Series & Top 420 Rankings</h1>
                <div style={{ fontSize: 13, color: "var(--text-muted)", marginTop: 4 }}>
                  Curated films, series & documentaries only — university lectures live in Study Lounge.
                </div>
              </div>
              <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
                {(["ALL", "2020s", "2010s", "CLASSIC"] as const).map((era) => (
                  <button
                    key={era}
                    type="button"
                    className={`pill-btn compact ${cinemaEraFilter === era ? "primary" : ""}`}
                    onClick={() => setCinemaEraFilter(era)}
                  >
                    {era}
                  </button>
                ))}
              </div>
            </div>

            <div style={{ display: "flex", gap: 8, flexWrap: "wrap", marginBottom: 18, alignItems: "center" }}>
              <div className="segmented-control" role="tablist" aria-label="Cinema categories">
                {(
                  [
                    ["ALL", "All Cinema"],
                    ["MOVIES", "Movies"],
                    ["SERIES", "Series"],
                    ["DOCUMENTARIES", "Documentaries"],
                    ["CLASSIC", "Classics"],
                    ["RANKINGS", "Top 420 Rankings"],
                  ] as Array<[CinemaSubTab, string]>
                ).map(([tabId, label]) => (
                  <button
                    key={tabId}
                    type="button"
                    role="tab"
                    aria-selected={cinemaSubTab === tabId}
                    className={`seg-btn ${cinemaSubTab === tabId ? "active" : ""}`}
                    onClick={() => setCinemaSubTab(tabId)}
                  >
                    {label}
                  </button>
                ))}
              </div>
              <button
                type="button"
                className="pill-btn compact"
                onClick={() => setActiveTab("STUDY")}
              >
                <GraduationCap size={13} /> Looking for MIT / NPTEL Lectures? Open Study Lounge
              </button>
            </div>

            {cinemaSubTab === "RANKINGS" ? (
              <div className="media-grid">
                {curatedRankings.map((r) => (
                  <div
                    key={r.id}
                    className="media-card"
                    style={{ padding: 14, gap: 6 }}
                    onClick={() => {
                      setSearchQuery(r.title);
                      setActiveTab("EXPLORE");
                    }}
                  >
                    <span className="badge verified" style={{ alignSelf: "flex-start" }}>
                      #{r.bestRank} {r.primaryGenre}
                    </span>
                    <div className="card-title">{r.title} ({r.year})</div>
                    <div className="card-meta">
                      {r.languageBucket} • IMDb {r.imdbRating.toFixed(1)}
                    </div>
                  </div>
                ))}
              </div>
            ) : cinemaItems.length === 0 ? (
              <div
                style={{
                  padding: 36,
                  textAlign: "center",
                  background: "var(--surface)",
                  border: "1px solid var(--border)",
                  borderRadius: 16,
                  color: "var(--text-muted)",
                }}
              >
                No titles match this category & era combination. Try choosing All Cinema or ALL eras.
              </div>
            ) : (
              <div className="media-grid wide-grid">
                {cinemaItems.slice(0, 96).map((item) => (
                  <div key={item.id} className="media-card" onClick={() => setActivePlayerItem(item)}>
                    {renderUniformThumb(
                      item,
                      `${item.releaseYear > 0 ? `${item.releaseYear} • ` : ""}${item.qualityLabel}`,
                      "WIDESCREEN_16_9"
                    )}
                    <div className="card-body">
                      <div className="card-title">{item.name}</div>
                      <div className="card-meta">
                        {item.language} • {buildCategoryLabel(item)} • ★ {item.ratingScore.toFixed(1)}
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            )}

            {cinemaSubTab !== "RANKINGS" && curatedRankings.length > 0 && (
              <div style={{ marginTop: 32 }}>
                <div className="section-header">
                  <h2 style={{ margin: 0, fontSize: 20 }}>
                    Critically Acclaimed Cinema Directory ({curatedRankings.length})
                  </h2>
                  <button
                    type="button"
                    className="pill-btn compact"
                    onClick={() => setCinemaSubTab("RANKINGS")}
                  >
                    Expand All
                  </button>
                </div>
                <div className="rail-scroll">
                  {curatedRankings.slice(0, 24).map((r) => (
                    <div
                      key={r.id}
                      className="media-card"
                      style={{ padding: 14, gap: 6 }}
                      onClick={() => {
                        setSearchQuery(r.title);
                        setActiveTab("EXPLORE");
                      }}
                    >
                      <span className="badge verified" style={{ alignSelf: "flex-start" }}>
                        #{r.bestRank} {r.primaryGenre}
                      </span>
                      <div className="card-title">{r.title} ({r.year})</div>
                      <div className="card-meta">
                        {r.languageBucket} • IMDb {r.imdbRating.toFixed(1)}
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            )}
          </div>
        )}

        {activeTab === "REVIEWS" && (
          <ReviewsHubView
            recentPositiveMovies={recentPositiveMovies}
            allPlayableMovies={allPlayableCinemaMovies}
            radarItems={radarItems}
            reviews={mergedReviews}
            aggregates={reviewAggregates}
            userRatings={userRatings}
            onPlayItem={setActivePlayerItem}
            onSubmitReview={async (input) => {
              const author = currentUser?.displayName || currentUser?.email?.split("@")[0] || "SauraTV Viewer";
              const optimistic: MediaReviewEntry = {
                id: `rev_${Date.now()}`,
                userId: currentUser?.uid || "guest_web",
                authorName: author,
                streamId: input.streamId,
                streamTitle: input.streamTitle,
                posterUrl: input.posterUrl,
                starRating: input.starRating,
                headline: input.headline,
                reviewText: input.reviewText,
                containsSpoilers: input.containsSpoilers,
                verdictTag: input.verdictTag,
                watchedDateIso: todayIsoDate(),
                helpfulCount: 1,
              };
              setLocalReviews((prev) => [
                optimistic,
                ...prev.filter((r) => !(r.streamId === input.streamId && r.userId === optimistic.userId)),
              ]);
              addHabitMinutes(2);
              if (currentUser) {
                await submitCommunityReviewCloud(currentUser, input);
              }
              showToast(`Published review for ${input.streamTitle}`);
            }}
            onVoteHelpful={(streamId, ownerUid) => {
              setLocalReviews((prev) =>
                prev.map((r) =>
                  r.streamId === streamId && r.userId === ownerUid
                    ? { ...r, helpfulCount: r.helpfulCount + 1 }
                    : r
                )
              );
              if (currentUser) {
                void voteHelpfulReviewCloud(currentUser.uid, streamId, ownerUid).catch(() => {});
              }
            }}
          />
        )}

        {activeTab === "STUDY" && (
          <StudyGroupsView
            rooms={mergedStudyRooms}
            selectedRoomId={selectedStudyGroupId}
            members={studyMembers}
            notes={mergedStudyNotes}
            openCourses={openStudyCourses}
            onSelectRoom={setSelectedStudyGroupId}
            onCreateRoom={async (input) => {
              const nowMs = Date.now();
              const optimistic: StudyGroupRoom = {
                id: `grp_${nowMs % 1_000_000}`,
                hostUid: currentUser?.uid || "guest_web",
                hostName: currentUser?.displayName || "SauraTV Scholar",
                title: input.title,
                subjectArea: input.subjectArea,
                description: input.description,
                visibility: "PUBLIC",
                activeStreamId: input.activeStreamId,
                activeStreamTitle: input.activeStreamTitle,
                playlistStreamIds: input.activeStreamId ? [input.activeStreamId] : [],
                focusPhase: "FOCUS",
                focusDurationMin: input.focusDurationMin,
                breakDurationMin: input.breakDurationMin,
                phaseStartedAtMs: nowMs,
                phaseEndsAtMs: nowMs + input.focusDurationMin * 60_000,
                memberCount: 1,
              };
              setLocalStudyRooms((prev) => [optimistic, ...prev]);
              setSelectedStudyGroupId(optimistic.id);
              if (currentUser) {
                const realId = await createStudyGroupCloud(currentUser, input);
                setSelectedStudyGroupId(realId);
              }
              showToast(`Launched Study Room: ${input.title}`);
            }}
            onTogglePhase={async (room) => {
              const nextPhase = room.focusPhase === "FOCUS" ? "BREAK" : "FOCUS";
              const mins = nextPhase === "FOCUS" ? room.focusDurationMin : room.breakDurationMin;
              const nowMs = Date.now();
              setLocalStudyRooms((prev) =>
                prev.map((r) =>
                  r.id === room.id
                    ? { ...r, focusPhase: nextPhase, phaseStartedAtMs: nowMs, phaseEndsAtMs: nowMs + mins * 60_000 }
                    : r
                )
              );
              addHabitMinutes(nextPhase === "BREAK" ? room.focusDurationMin : 1);
              if (currentUser) {
                await togglePomodoroPhaseCloud(room.id, nextPhase, mins).catch(() => {});
              }
            }}
            onPostNote={async (room, timestampLabel, noteText) => {
              const optimistic: StudyGroupNote = {
                id: `note_${Date.now()}`,
                userId: currentUser?.uid || "guest_web",
                authorName: currentUser?.displayName || "Learner",
                streamId: room.id,
                timestampLabel,
                noteText,
                roomVisibility: room.visibility,
              };
              setLocalStudyNotes((prev) => [optimistic, ...prev]);
              if (currentUser) {
                await postStudyNoteCloud(room.id, currentUser, {
                  timestampLabel,
                  noteText,
                  streamId: room.activeStreamId,
                });
              }
            }}
            onPlayCourse={(course) => {
              addHabitMinutes(3);
              setActivePlayerItem(course);
            }}
          />
        )}

        {activeTab === "SHORTS" && (
          <ShortsFeedView shorts={shortsItems} onOpenPlayer={setActivePlayerItem} />
        )}

        {activeTab === "AUDIO_STORIES" && (
          <AudioAndStoriesHub
            radioStations={radioStations}
            podcasts={podcasts}
            activeAudio={activeAudioItem}
            onPlayAudio={handlePlayAudio}
            onOpenWatchPlayer={setActivePlayerItem}
            initialSubTab={audioInitialSubTab}
          />
        )}

        {activeTab === "KIDS" && (
          <KidsCornerView
            kidsItems={kidsItems}
            prefs={prefs}
            onUnlockAdults={() => {
              setKidsModeLocked(false);
              setActiveTab("HOME");
              showToast("Kids lock unlocked");
            }}
            onPlayItem={setActivePlayerItem}
          />
        )}

        {activeTab === "EXPLORE" && (
          <ExploreAndAiView catalog={visibleCatalog} onPlayItem={setActivePlayerItem} />
        )}

        {activeTab === "WATCHLIST" && (
          <div className="page-container">
            <h1 style={{ margin: "0 0 16px", fontSize: 26 }}>My Watchlist & Synced Library</h1>
            <div style={{ display: "flex", gap: 8, marginBottom: 20, flexWrap: "wrap" }}>
              <input
                type="text"
                value={newWatchlistName}
                onChange={(e) => setNewWatchlistName(e.target.value)}
                placeholder="New watchlist name..."
                style={{
                  padding: "9px 14px",
                  borderRadius: 10,
                  border: "1px solid var(--border)",
                  background: "var(--surface)",
                  color: "var(--text)",
                }}
              />
              <button
                type="button"
                className="pill-btn primary"
                onClick={() => {
                  if (!newWatchlistName.trim()) return;
                  const created: WatchlistCollection = {
                    id: `wl_${Date.now()}`,
                    name: newWatchlistName.trim(),
                    description: "",
                    streamIds: Array.from(favoriteIds).slice(0, 20),
                  };
                  setWatchlists((prev) => [...prev, created]);
                  if (currentUser) void saveWatchlistCloud(currentUser.uid, created);
                  setNewWatchlistName("");
                  showToast("Watchlist created");
                }}
              >
                <Plus size={14} /> Create Watchlist
              </button>
            </div>

            <h2 style={{ fontSize: 18 }}>Favorites ({favoriteIds.size})</h2>
            <div className="media-grid wide-grid">
              {Array.from(favoriteIds)
                .map((id) => catalogById.get(id))
                .filter((x): x is CatalogItem => Boolean(x))
                .map((item) => (
                  <div key={item.id} className="media-card" onClick={() => setActivePlayerItem(item)}>
                    {renderUniformThumb(item, undefined, "WIDESCREEN_16_9")}
                    <div className="card-body">
                      <div className="card-title">{item.name}</div>
                      <div className="card-meta">
                        {item.language} • {buildCategoryLabel(item)}
                      </div>
                    </div>
                  </div>
                ))}
            </div>
          </div>
        )}

        {activeTab === "STUDIO" && (
          <StudioView
            isSignedIn={Boolean(currentUser)}
            isAdmin={isAdmin}
            allCatalog={allCatalog}
            personalStreams={personalStreams}
            onPlayItem={setActivePlayerItem}
            onBatchImportWorldVaults={async () => {
              let imported = 0;
              if (!isStaticPagesHost()) {
                const [vaultRes, radarRes] = await Promise.all([
                  fetch(apiUrl("/api/free-vaults")).catch(() => null),
                  fetch(apiUrl("/api/releases/radar")).catch(() => null),
                ]);
                if (vaultRes && isJsonResponse(vaultRes)) {
                  const v = (await vaultRes.json()) as { items: CatalogItem[] };
                  setFreeVaultItems(v.items || []);
                  imported += (v.items || []).length;
                }
                if (radarRes && isJsonResponse(radarRes)) {
                  const r = (await radarRes.json()) as { items: ReleaseRadarItem[] };
                  setRadarItems(r.items || []);
                }
              }
              if (imported === 0) {
                const snapRes = await fetch("./static-catalog.json").catch(() => null);
                if (snapRes && isJsonResponse(snapRes)) {
                  const snap = (await snapRes.json()) as {
                    freeVaults?: CatalogItem[];
                    radar?: ReleaseRadarItem[];
                  };
                  setFreeVaultItems(snap.freeVaults || []);
                  setRadarItems(snap.radar || []);
                  imported = (snap.freeVaults || []).length;
                }
              }
              return imported;
            }}
            onQuarantineBroken={() => {
              const broken = allCatalog.filter(
                (c) => c.verificationStatus === "UNVERIFIED" || !c.streamUrl.startsWith("http")
              );
              setQuarantinedIds((prev) => {
                const next = new Set(prev);
                broken.forEach((b) => next.add(b.id));
                return next;
              });
              return broken.length;
            }}
            onSaveStream={async (item, target) => {
              if (!currentUser) {
                setPersonalStreams((prev) => {
                  const next = [item, ...prev.filter((p) => p.id !== item.id)];
                  localStorage.setItem(STORAGE_KEYS.personal, JSON.stringify(next));
                  return next;
                });
                return;
              }
              await savePersonalOrManagedStreamCloud(currentUser.uid, item, target);
            }}
          />
        )}

        {activeTab === "SETTINGS" && (
          <div className="page-container" style={{ maxWidth: 740 }}>
            <h1 style={{ margin: "0 0 18px", fontSize: 26 }}>SauraTV Settings & Sync</h1>

            <div
              style={{
                background: "var(--surface)",
                border: "1px solid var(--border)",
                borderRadius: 16,
                padding: 20,
                display: "grid",
                gap: 18,
              }}
            >
              <div>
                <div style={{ fontWeight: 700, marginBottom: 8 }}>Theme Palette</div>
                <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
                  {(
                    [
                      ["BROADCAST_DARK", "Broadcast Dark"],
                      ["VIBRANT_NEON", "Vibrant Neon"],
                      ["CLEAN_MINIMALIST", "Clean Minimalist"],
                    ] as Array<[SauraThemePalette, string]>
                  ).map(([code, label]) => (
                    <button
                      key={code}
                      type="button"
                      className={`pill-btn ${prefs.themePalette === code ? "primary" : ""}`}
                      onClick={() => void handleSavePrefs({ themePalette: code })}
                    >
                      {label}
                    </button>
                  ))}
                </div>
              </div>

              <label style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
                <span>Low-Latency Live TV Mode</span>
                <input
                  type="checkbox"
                  checked={prefs.lowLatencyEnabled}
                  onChange={(e) => void handleSavePrefs({ lowLatencyEnabled: e.target.checked })}
                />
              </label>

              <label style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
                <span>Verified Streams Only</span>
                <input
                  type="checkbox"
                  checked={prefs.verifiedOnly}
                  onChange={(e) => void handleSavePrefs({ verifiedOnly: e.target.checked })}
                />
              </label>

              <label style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
                <span>Parental Safe Filter (Hide PG-13 / TV-14)</span>
                <input
                  type="checkbox"
                  checked={prefs.parentalLockEnabled}
                  onChange={(e) => void handleSavePrefs({ parentalLockEnabled: e.target.checked })}
                />
              </label>

              <div style={{ borderTop: "1px solid var(--border)", paddingTop: 14, fontSize: 13, color: "var(--text-muted)" }}>
                <strong>Firebase Cross-Device Sync Status: </strong>
                {isFirebaseWebConfigured
                  ? currentUser
                    ? `Signed in as ${currentUser.email} — syncing in real time with SauraTV Android.`
                    : "Configured — click Sign in at top-right to sync with your Android device."
                  : "Running in Guest Mode. Populate VITE_FIREBASE_API_KEY and VITE_FIREBASE_APP_ID in .env to enable Google Sign-In cloud sync."}
              </div>
            </div>
          </div>
        )}
      </main>

      {/* Mobile Bottom Nav */}
      <nav className="bottom-nav-mobile" aria-label="Mobile navigation">
        {flatNavItems.slice(0, 5).map((nav) => {
          const Icon = nav.icon;
          return (
            <button
              key={nav.id}
              type="button"
              onClick={() => setActiveTab(nav.id)}
              style={{
                background: "transparent",
                border: "none",
                color: activeTab === nav.id ? "var(--accent)" : "var(--text-muted)",
                display: "flex",
                flexDirection: "column",
                alignItems: "center",
                gap: 3,
                fontSize: 11,
                cursor: "pointer",
              }}
            >
              <Icon size={18} />
              <span>{nav.label.split(" ")[0]}</span>
            </button>
          );
        })}
      </nav>

      {/* Persistent Sticky Radio / Podcast Mini-Player */}
      <audio ref={miniAudioRef} />
      {activeAudioItem && (
        <div className="mini-player-bar">
          <div style={{ display: "flex", alignItems: "center", gap: 10, minWidth: 0 }}>
            <Volume2 size={18} color="#05CBFD" />
            <div style={{ minWidth: 0 }}>
              <div style={{ fontWeight: 700, fontSize: 13 }}>{activeAudioItem.name}</div>
              <div style={{ fontSize: 11, color: "var(--text-muted)" }}>
                {activeAudioItem.sourceType} • {activeAudioItem.language}
              </div>
            </div>
          </div>
          <div style={{ display: "flex", gap: 8 }}>
            <button
              type="button"
              className="pill-btn"
              onClick={() => setActivePlayerItem(activeAudioItem)}
            >
              <Sparkles size={13} /> Open
            </button>
            <button
              type="button"
              className="pill-btn"
              aria-label="Stop Radio"
              onClick={() => {
                miniAudioRef.current?.pause();
                setActiveAudioItem(null);
              }}
            >
              <X size={14} />
            </button>
          </div>
        </div>
      )}

      {/* Unified Theater Player */}
      {activePlayerItem && (
        <UnifiedPlayer
          item={activePlayerItem}
          resumePositionMs={watchHistory[activePlayerItem.id]?.positionMs ?? 0}
          lowLatencyEnabled={prefs.lowLatencyEnabled}
          isFavorite={favoriteIds.has(activePlayerItem.id)}
          userRating={userRatings[activePlayerItem.id]}
          nextEpisode={activePlayerNextEpisode}
          similarItems={activePlayerSimilar}
          onClose={() => setActivePlayerItem(null)}
          onToggleFavorite={(item) => void handleToggleFavorite(item)}
          onSaveProgress={handleSaveProgress}
          onPlayItem={setActivePlayerItem}
          onRateItem={(item, score) => void handleRateItem(item, score)}
        />
      )}

      {/* Toast Banner */}
      {toastMsg && (
        <div
          role="status"
          style={{
            position: "fixed",
            top: 72,
            right: 24,
            zIndex: 80,
            background: "var(--surface-elevated)",
            border: "1px solid var(--accent)",
            color: "var(--text)",
            padding: "10px 16px",
            borderRadius: 12,
            fontSize: 13,
            fontWeight: 600,
          }}
        >
          {toastMsg}
        </div>
      )}
    </div>
  );
}
export default App;
