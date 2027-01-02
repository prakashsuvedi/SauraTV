import { Suspense, lazy, useCallback, useEffect, useMemo, useRef, useState } from "react";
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
  Home,
  LogIn,
  LogOut,
  MessageSquare,
  Mic,
  Moon,
  Newspaper,
  PanelLeftClose,
  PanelLeftOpen,
  Pause,
  Play,
  Plus,
  Radio,
  RotateCcw,
  RotateCw,
  Search,
  Settings as SettingsIcon,
  Share2,
  Shuffle,
  SkipBack,
  SkipForward,
  Sliders,
  Sparkles,
  Star,
  Sun,
  ThumbsUp,
  Trophy,
  Tv,
  User as UserIcon,
  Volume2,
  X,
  Zap,
} from "lucide-react";
import type {
  AudioProgressEntry,
  RealAudioStoryEpisode,
  RealAudioStoryShow,
} from "./components/RealAudioStoriesPanel";
import {
  deleteOfflineAudio,
  downloadAudioOffline,
  loadOfflineAudioIndex,
  resolveOfflineAudioObjectUrl,
  type OfflineAudioEntry,
} from "./services/offlineAudio";
import { ComedyVaultView } from "./components/ComedyVaultView";
import { CinemaRailRow } from "./components/CinemaRailRow";
import { FlagBadge } from "./components/FlagBadge";
import { GlobalCommandModal } from "./components/GlobalCommandModal";
import { MoodPickerPanel } from "./components/MoodPickerPanel";
import { SeriesDrawerModal } from "./components/SeriesDrawerModal";
import { GridSkeleton, HeroSkeleton, PageSkeleton } from "./components/Skeletons";
import { SmartMediaImage } from "./components/SmartMediaImage";
import { SportsAndNewsView } from "./components/SportsAndNewsView";
import { ThemeStudioPanel } from "./components/ThemeStudioPanel";
import { UnifiedPlayer } from "./components/UnifiedPlayer";
import { CLASSIC_DISNEY_PUBLIC_DOMAIN } from "./data/classicDisneyCatalog";
import { applyThemeToDocument } from "./data/themePresets";
import { fetchSportsAndNewsFeed } from "./services/sportsNewsClient";
import {
  buildCategoryLabel,
  compareLiveTvLogical,
  isAudioContent,
  DOCUMENTARY_PILLAR_LABELS,
  getDocumentaryPillar,
  isCinemaMovieContent,
  isComedyContent,
  isKidsContent,
  isKidsSeriesShow,
  isLiveTvContent,
  isNightStoryContent,
  isNonCinemaJunkOrPromo,
  isRecentPositiveMovie,
  isShortsContent,
  isSpiritualContent,
  isSportsContent,
  isStudyContent,
  isYogaWellnessContent,
  LIVE_TV_CATEGORY_ORDER,
  matchesCinemaSubTab,
  resolveLiveTvLogicalCategory,
  type CinemaSubTab,
  type DocumentaryPillar,
} from "./services/contentClassifier";
import {
  createStudyGroupCloud,
  deleteCommunityReviewAdminCloud,
  deleteManagedOrPersonalStreamCloud,
  deleteStudyGroupAdminCloud,
  isFirebaseWebConfigured,
  isLightThemePalette,
  mergeGuestDataToCloud,
  postStudyNoteCloud,
  saveFavoriteCloud,
  savePersonalOrManagedStreamCloud,
  savePreferencesCloud,
  saveUserRatingCloud,
  saveWatchHistoryCloud,
  saveWatchlistCloud,
  toggleManagedStreamFlagCloud,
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
import {
  fetchLiveRadioBrowser,
  formatRelativeTime,
  getDaypartGreeting,
  loadBootShards,
  loadShard,
  regionFlagCode,
  regionLabel,
  sortCatalogItems,
  type CinemaShard,
  type ItemsShard,
  type LiveShard,
  type PodcastsShard,
  type RadarShard,
  type ReviewsShard,
  type SeriesShard,
} from "./services/shardClient";
import type {
  CatalogItem,
  CriticReviewFeedItem,
  CuratedMovieRanking,
  DailyHabitStats,
  EpgProgram,
  HomeShard,
  MediaAspectClass,
  MediaReviewAggregate,
  MediaReviewEntry,
  NavTab,
  PodcastEpisode,
  PodcastShow,
  RegionFilterMode,
  ReleaseRadarItem,
  ReminderItem,
  SeriesShowGroup,
  SortMode,
  StudyGroupMember,
  StudyGroupNote,
  StudyGroupRoom,
  UserPreferences,
  UserRating,
  ViewerProfile,
  WatchHistoryEntry,
  WatchlistCollection,
} from "./types";

const AudioAndStoriesHub = lazy(() =>
  import("./components/AudioAndStoriesHub").then((m) => ({ default: m.AudioAndStoriesHub }))
);
const LiveGuideView = lazy(() =>
  import("./components/GuideAndShorts").then((m) => ({ default: m.LiveGuideView }))
);
const ShortsFeedView = lazy(() =>
  import("./components/GuideAndShorts").then((m) => ({ default: m.ShortsFeedView }))
);
const ExploreAndAiView = lazy(() =>
  import("./components/KidsAndStudio").then((m) => ({ default: m.ExploreAndAiView }))
);
const KidsCornerView = lazy(() =>
  import("./components/KidsAndStudio").then((m) => ({ default: m.KidsCornerView }))
);
const SuperadminCmsConsole = lazy(() =>
  import("./components/SuperadminCmsConsole").then((m) => ({
    default: m.SuperadminCmsConsole,
  }))
);
const ReviewsHubView = lazy(() =>
  import("./components/ReviewsHubView").then((m) => ({ default: m.ReviewsHubView }))
);
const StudyGroupsView = lazy(() =>
  import("./components/StudyGroupsView").then((m) => ({ default: m.StudyGroupsView }))
);
const SpiritualAndYogaView = lazy(() =>
  import("./components/SpiritualAndYogaView").then((m) => ({ default: m.SpiritualAndYogaView }))
);
const ProfileView = lazy(() =>
  import("./components/ProfileView").then((m) => ({ default: m.ProfileView }))
);

const STORAGE_KEYS = {
  favorites: "sauratv_guest_favorites",
  history: "sauratv_guest_history",
  watchlists: "sauratv_guest_watchlists",
  ratings: "sauratv_guest_ratings",
  personal: "sauratv_guest_personal",
  prefs: "sauratv_user_prefs",
  profiles: "sauratv_profiles",
  activeProfileId: "sauratv_active_profile_id",
  reminders: "sauratv_reminders",
  habit: "sauratv_daily_habit",
  sidebarCollapsed: "sauratv_sidebar_collapsed",
  follows: "sauratv_followed_ids",
  lastVisit: "sauratv_last_visit_ms",
  quickVotes: "sauratv_quick_votes",
  studyRooms: "sauratv_guest_study_rooms",
  audioProgress: "sauratv_audio_progress",
};

function formatAudioClock(sec: number): string {
  if (!Number.isFinite(sec) || sec <= 0) return "0:00";
  const s = Math.floor(sec);
  const h = Math.floor(s / 3600);
  const m = Math.floor((s % 3600) / 60);
  const rem = s % 60;
  if (h > 0) return `${h}:${String(m).padStart(2, "0")}:${String(rem).padStart(2, "0")}`;
  return `${m}:${String(rem).padStart(2, "0")}`;
}

function formatHeroGreeting(
  user: User | null,
  profileDisplayName: string,
  daypartMood: "MORNING" | "AFTERNOON" | "EVENING" | "NIGHT",
  daypartTitle: string,
  daypartSubtitle: string
): { salutation: string; eyebrow: string; subtitle: string } {
  const timeWord =
    daypartMood === "MORNING"
      ? "Good morning"
      : daypartMood === "AFTERNOON"
      ? "Good afternoon"
      : "Good evening";

  const googleName = (user?.displayName || "").trim();
  const emailLocal = (user?.email?.split("@")[0] || "").trim();
  const emailFirst = (emailLocal.split(/[._-]+/).filter(Boolean)[0] || "").replace(/\d+$/g, "");
  const cleanProfile =
    profileDisplayName && !/^(my profile|guest|viewer)$/i.test(profileDisplayName.trim())
      ? profileDisplayName.trim()
      : "";

  const candidate =
    (googleName && !/^(account|guest|user)$/i.test(googleName) ? googleName : "") ||
    cleanProfile ||
    emailFirst;

  const capitalize = (s: string) => (s ? s.charAt(0).toUpperCase() + s.slice(1) : "");
  let formattedName = "";
  if (candidate) {
    const honorific = candidate.match(/^(Mr\.?|Ms\.?|Mrs\.?|Dr\.?)\s+([A-Za-zÀ-ÿ]+)/i);
    if (honorific) {
      formattedName = `${honorific[1].replace(/\.?$/, ".")} ${capitalize(honorific[2])}`;
    } else {
      const firstToken = candidate.split(/\s+/)[0] || "";
      if (firstToken) {
        formattedName = `Mr. ${capitalize(firstToken)}`;
      }
    }
  }

  return {
    salutation: formattedName ? `${timeWord}, ${formattedName}` : `${timeWord}, Welcome to SauraTV`,
    eyebrow: `${daypartTitle} • Curated Spotlight`,
    subtitle: daypartSubtitle,
  };
}

const DEFAULT_PROFILE: ViewerProfile = {
  id: "prof_main",
  displayName: "My Profile",
  handle: "@viewer",
  bio: "",
  avatarEmoji: "🎬",
  avatarColor: "#015ded",
  homeCountryCode: "np",
  homeCountryName: "Nepal",
  preferredLanguage: "All",
  favoriteGenres: ["Movies", "Live TV", "News"],
  isKidsProfile: false,
  createdAtMs: 0,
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

// Real community reviews & study rooms load from Firestore; no mock starter arrays.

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
  const [docPillarFilter, setDocPillarFilter] = useState<"ALL" | DocumentaryPillar>("ALL");
  const [regionMode, setRegionMode] = useState<RegionFilterMode>("BALANCED_QUOTA");
  const [sortMode, setSortMode] = useState<SortMode>("VALUE_DESC");
  const [liveCategoryFilter, setLiveCategoryFilter] = useState<string>("ALL");
  const [liveVisibleLimit, setLiveVisibleLimit] = useState<number>(96);
  const [audioInitialSubTab, setAudioInitialSubTab] = useState<"RADIO" | "PODCASTS" | "STORIES">("RADIO");
  const [radarKindFilter, setRadarKindFilter] = useState<"ALL" | "MOVIE" | "SERIES">("ALL");

  const [homeShard, setHomeShard] = useState<HomeShard | null>(null);
  const [baseCatalog, setBaseCatalog] = useState<CatalogItem[]>([]);
  const [freeVaultItems, setFreeVaultItems] = useState<CatalogItem[]>([]);
  const [radarItems, setRadarItems] = useState<ReleaseRadarItem[]>([]);
  const [curatedRankings, setCuratedRankings] = useState<CuratedMovieRanking[]>([]);
  const [radioApiStations, setRadioApiStations] = useState<CatalogItem[]>([]);
  const [podcastApiItems, setPodcastApiItems] = useState<CatalogItem[]>([]);
  const [seriesShows, setSeriesShows] = useState<SeriesShowGroup[]>([]);
  const [podcastShows, setPodcastShows] = useState<PodcastShow[]>([]);
  const [criticFeed, setCriticFeed] = useState<CriticReviewFeedItem[]>([]);
  const [epgPrograms, setEpgPrograms] = useState<EpgProgram[]>([]);
  const [catalogLoading, setCatalogLoading] = useState(true);
  const [liveRadioRefreshing, setLiveRadioRefreshing] = useState(false);

  const [commandOpen, setCommandOpen] = useState(false);
  const [selectedSeriesShow, setSelectedSeriesShow] = useState<SeriesShowGroup | null>(null);
  const [selectedPodcastShow, setSelectedPodcastShow] = useState<PodcastShow | null>(null);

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
  const [profiles, setProfiles] = useState<ViewerProfile[]>(() => {
    const stored = readStorage<ViewerProfile[]>(STORAGE_KEYS.profiles, []);
    return stored.length > 0 ? stored : [DEFAULT_PROFILE];
  });
  const [activeProfileId, setActiveProfileId] = useState<string>(() =>
    readStorage<string>(STORAGE_KEYS.activeProfileId, DEFAULT_PROFILE.id)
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
  const [localReviews, setLocalReviews] = useState<MediaReviewEntry[]>([]);
  const [reviewAggregates, setReviewAggregates] = useState<Record<string, MediaReviewAggregate>>({});
  const [cloudStudyRooms, setCloudStudyRooms] = useState<StudyGroupRoom[]>([]);
  const [localStudyRooms, setLocalStudyRooms] = useState<StudyGroupRoom[]>(() =>
    readStorage<StudyGroupRoom[]>(STORAGE_KEYS.studyRooms, [])
  );
  const [selectedStudyGroupId, setSelectedStudyGroupId] = useState<string>("");
  const [studyMembers, setStudyMembers] = useState<StudyGroupMember[]>([]);
  const [cloudStudyNotes, setCloudStudyNotes] = useState<StudyGroupNote[]>([]);
  const [localStudyNotes, setLocalStudyNotes] = useState<StudyGroupNote[]>([]);
  const [quarantinedIds, setQuarantinedIds] = useState<Set<string>>(() => {
    try {
      const raw = localStorage.getItem("sauratv_quarantined_ids");
      return raw ? new Set(JSON.parse(raw) as string[]) : new Set();
    } catch {
      return new Set();
    }
  });
  const [cmsOverrides, setCmsOverrides] = useState<Record<string, Partial<CatalogItem>>>(() => {
    try {
      const raw = localStorage.getItem("sauratv_cms_overrides");
      return raw ? (JSON.parse(raw) as Record<string, Partial<CatalogItem>>) : {};
    } catch {
      return {};
    }
  });
  const [announcementBanner, setAnnouncementBanner] = useState<string>(() => {
    try {
      return localStorage.getItem("sauratv_announcement_banner") || "";
    } catch {
      return "";
    }
  });
  const [followedIds, setFollowedIds] = useState<Set<string>>(
    () => new Set(readStorage<string[]>(STORAGE_KEYS.follows, []))
  );
  const [lastVisitMs] = useState<number>(() =>
    readStorage<number>(STORAGE_KEYS.lastVisit, Date.now() - 24 * 60 * 60 * 1000)
  );
  const [quickVotes, setQuickVotes] = useState<Record<string, "UP" | "DOWN">>(() =>
    readStorage<Record<string, "UP" | "DOWN">>(STORAGE_KEYS.quickVotes, {})
  );

  const [activePlayerItem, setActivePlayerItem] = useState<CatalogItem | null>(null);
  const [playerFailoverNotice, setPlayerFailoverNotice] = useState<string | null>(null);
  const [activeAudioItem, setActiveAudioItem] = useState<CatalogItem | null>(null);
  const [audioQueue, setAudioQueue] = useState<CatalogItem[]>([]);
  const [audioHistory, setAudioHistory] = useState<CatalogItem[]>([]);
  const [audioProgress, setAudioProgress] = useState<Record<string, AudioProgressEntry>>(() =>
    readStorage<Record<string, AudioProgressEntry>>(STORAGE_KEYS.audioProgress, {})
  );
  const [audioCurrentSec, setAudioCurrentSec] = useState(0);
  const [audioDurationSec, setAudioDurationSec] = useState(0);
  const [audioIsPlaying, setAudioIsPlaying] = useState(false);
  const [playbackRate, setPlaybackRate] = useState<number>(1);
  const [audioSleepPresetMin, setAudioSleepPresetMin] = useState<number | null>(null);
  const [audioSleepEndOfEpisode, setAudioSleepEndOfEpisode] = useState(false);
  const [audioSleepRemainingSec, setAudioSleepRemainingSec] = useState<number | null>(null);
  const [offlineAudioMap, setOfflineAudioMap] = useState<Record<string, OfflineAudioEntry>>(() =>
    loadOfflineAudioIndex()
  );
  const [downloadingAudioMap, setDownloadingAudioMap] = useState<Record<string, number>>({});
  const [heroIndex, setHeroIndex] = useState(0);
  const [toastMsg, setToastMsg] = useState<string | null>(null);
  const [kidsModeLocked, setKidsModeLocked] = useState(false);
  const [newWatchlistName, setNewWatchlistName] = useState("");

  const miniAudioRef = useRef<HTMLAudioElement | null>(null);
  const offlineBlobUrlRef = useRef<string | null>(null);
  const autoFailoverHopRef = useRef<number>(0);
  const failedStreamIdsRef = useRef<Set<string>>(new Set());
  const lastAudioSaveMsRef = useRef<number>(0);
  const pendingAudioResumeIdRef = useRef<string | null>(null);
  const mergedForUidRef = useRef<string | null>(null);
  const deepLinkAppliedRef = useRef(false);
  const loadedShardsRef = useRef<Set<string>>(new Set());

  const showToast = useCallback((msg: string) => {
    setToastMsg(msg);
    window.setTimeout(() => setToastMsg((cur) => (cur === msg ? null : cur)), 3400);
  }, []);

  // Apply theme presets + live custom primary/accent colors
  useEffect(() => {
    applyThemeToDocument(prefs);
    localStorage.setItem(STORAGE_KEYS.prefs, JSON.stringify(prefs));
  }, [prefs]);

  // Persist viewer profiles & active profile selection
  useEffect(() => {
    localStorage.setItem(STORAGE_KEYS.profiles, JSON.stringify(profiles));
  }, [profiles]);

  useEffect(() => {
    localStorage.setItem(STORAGE_KEYS.activeProfileId, JSON.stringify(activeProfileId));
  }, [activeProfileId]);

  const activeProfile = useMemo(
    () => profiles.find((p) => p.id === activeProfileId) || profiles[0] || DEFAULT_PROFILE,
    [profiles, activeProfileId]
  );

  // Sync signed-in Google account display name into default profile once if still generic
  useEffect(() => {
    if (!currentUser?.displayName) return;
    setProfiles((prev) =>
      prev.map((p) =>
        p.id === DEFAULT_PROFILE.id && p.displayName === "My Profile"
          ? {
              ...p,
              displayName: currentUser.displayName || p.displayName,
              handle: `@${(currentUser.email?.split("@")[0] || "viewer").slice(0, 20)}`,
            }
          : p
      )
    );
  }, [currentUser]);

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
  }, [regionMode, liveCategoryFilter, selectedLangFilter, searchQuery, sortMode]);

  // Persist follows, quick votes, guest study rooms & last visit timestamp
  useEffect(() => {
    localStorage.setItem(STORAGE_KEYS.follows, JSON.stringify(Array.from(followedIds)));
  }, [followedIds]);

  useEffect(() => {
    localStorage.setItem(STORAGE_KEYS.quickVotes, JSON.stringify(quickVotes));
  }, [quickVotes]);

  useEffect(() => {
    localStorage.setItem(STORAGE_KEYS.studyRooms, JSON.stringify(localStudyRooms));
  }, [localStudyRooms]);

  useEffect(() => {
    localStorage.setItem(STORAGE_KEYS.lastVisit, JSON.stringify(Date.now()));
  }, []);

  // Global keyboard shortcut: Ctrl+K / Cmd+K or "/" opens Command Search
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      const target = e.target as HTMLElement | null;
      const isTyping =
        target &&
        (target.tagName === "INPUT" ||
          target.tagName === "TEXTAREA" ||
          target.tagName === "SELECT" ||
          target.isContentEditable);
      if ((e.metaKey || e.ctrlKey) && e.key.toLowerCase() === "k") {
        e.preventDefault();
        setCommandOpen((o) => !o);
      } else if (e.key === "/" && !isTyping) {
        e.preventDefault();
        setCommandOpen(true);
      }
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, []);

  // Sync audio playback rate to <audio> element
  useEffect(() => {
    if (miniAudioRef.current) {
      miniAudioRef.current.playbackRate = playbackRate;
    }
  }, [playbackRate, activeAudioItem]);

  const mergeItemsIntoBase = useCallback((incoming: CatalogItem[]) => {
    if (incoming.length === 0) return;
    setBaseCatalog((prev) => {
      const m = new Map<string, CatalogItem>();
      for (const it of prev) m.set(it.id, it);
      for (const it of incoming) m.set(it.id, it);
      return Array.from(m.values());
    });
  }, []);

  const ensureShardLoaded = useCallback(
    async (name: string) => {
      if (loadedShardsRef.current.has(name)) return;
      loadedShardsRef.current.add(name);
      switch (name) {
        case "live": {
          const s = await loadShard<LiveShard>("live");
          if (s) {
            mergeItemsIntoBase(s.items || []);
            setEpgPrograms((prev) => (prev.length > 0 ? prev : s.epg || []));
          }
          break;
        }
        case "cinema": {
          const s = await loadShard<CinemaShard>("cinema");
          if (s) {
            mergeItemsIntoBase(s.items || []);
            setCuratedRankings((prev) => (prev.length > 0 ? prev : s.rankings || []));
          }
          break;
        }
        case "series": {
          const s = await loadShard<SeriesShard>("series");
          if (s?.shows) {
            setSeriesShows(s.shows);
            mergeItemsIntoBase(s.shows.flatMap((sh) => sh.episodes || []));
          }
          break;
        }
        case "podcasts": {
          const s = await loadShard<PodcastsShard>("podcasts");
          if (s?.shows) {
            setPodcastShows(s.shows);
          }
          break;
        }
        case "radio": {
          const s = await loadShard<ItemsShard>("radio");
          if (s?.items) setRadioApiStations(s.items);
          break;
        }
        case "reviews": {
          const s = await loadShard<ReviewsShard>("reviews");
          if (s?.items) setCriticFeed(s.items);
          break;
        }
        case "radar": {
          const s = await loadShard<RadarShard>("radar");
          if (s?.items) setRadarItems(s.items);
          break;
        }
        case "study":
        case "shorts":
        case "kids": {
          const s = await loadShard<ItemsShard>(name);
          if (s?.items) mergeItemsIntoBase(s.items);
          break;
        }
        default:
          break;
      }
    },
    [mergeItemsIntoBase]
  );

  // Fast sharded boot loader (~250 KB initial Home payload), then lazy prefetch remaining shards.
  useEffect(() => {
    let active = true;

    async function load() {
      try {
        // 1) Always load lightweight meta + home shards immediately for fast First Paint.
        const { home } = await loadBootShards();
        if (!active) return;
        if (home) {
          setHomeShard(home);
          const bootItems: CatalogItem[] = [
            ...(home.hero || []),
            ...(home.freshDrops || []),
            ...(home.liveBroadcasts || []),
            ...(home.acclaimedMovies || []),
            ...(home.studyPicks || []),
            ...(home.kidsPicks || []),
          ];
          mergeItemsIntoBase(bootItems);
          if (home.topSeries?.length) setSeriesShows(home.topSeries);
          if (home.topPodcasts?.length) setPodcastShows(home.topPodcasts);
          if (home.topRadio?.length) setRadioApiStations(home.topRadio);
          if (home.topReviews?.length) setCriticFeed(home.topReviews);
          if (home.radar?.length) setRadarItems(home.radar);
          setCatalogLoading(false);
        }

        // 2) If backend proxy is running (non-GitHub-Pages), enrich from live API.
        if (!isStaticPagesHost()) {
          const catRes = await fetch(apiUrl("/api/catalog")).catch(() => null);
          if (active && catRes && isJsonResponse(catRes)) {
            setBackendProxyAvailable(true);
            const data = (await catRes.json()) as {
              items: CatalogItem[];
              rankings: CuratedMovieRanking[];
            };
            mergeItemsIntoBase(data.items || []);
            if (data.rankings?.length) setCuratedRankings(data.rankings);
            const [epgRes, radarRes] = await Promise.all([
              fetch(apiUrl("/api/epg")).catch(() => null),
              fetch(apiUrl("/api/releases/radar")).catch(() => null),
            ]);
            if (active && epgRes && isJsonResponse(epgRes)) {
              const epg = (await epgRes.json()) as { programs: EpgProgram[] };
              if (epg.programs?.length) setEpgPrograms(epg.programs);
            }
            if (active && radarRes && isJsonResponse(radarRes)) {
              const rr = (await radarRes.json()) as { items: ReleaseRadarItem[] };
              if (rr.items?.length) setRadarItems(rr.items);
            }
          } else {
            setBackendProxyAvailable(false);
          }
        } else {
          setBackendProxyAvailable(false);
        }

        // 3) Legacy fallback if shards are absent on disk.
        if (!home && active) {
          const snapRes = await fetch("./static-catalog.json").catch(() => null);
          if (active && snapRes && isJsonResponse(snapRes)) {
            const snap = (await snapRes.json()) as {
              items?: CatalogItem[];
              freeVaults?: CatalogItem[];
              rankings?: CuratedMovieRanking[];
              radar?: ReleaseRadarItem[];
              epg?: EpgProgram[];
            };
            setBaseCatalog(snap.items || []);
            setCuratedRankings(snap.rankings || []);
            setEpgPrograms(snap.epg || []);
            setFreeVaultItems(snap.freeVaults || []);
            setRadarItems(snap.radar || []);
            setRadioApiStations((snap.items || []).filter((i) => i.sourceType === "RADIO_FM"));
            setPodcastApiItems((snap.items || []).filter((i) => i.sourceType === "PODCAST"));
          }
        }
      } finally {
        if (active) setCatalogLoading(false);
      }
      // 4) Quietly warm secondary shards after Home paints so Ctrl+K search & tabs feel instant.
      if (active) {
        window.setTimeout(() => {
          ["live", "cinema", "series", "podcasts", "radio", "reviews", "radar", "study", "shorts", "kids"].forEach(
            (shard) => void ensureShardLoaded(shard)
          );
        }, 450);
      }
    }
    void load();
    return () => {
      active = false;
    };
  }, [ensureShardLoaded, mergeItemsIntoBase]);

  // Lazy-ensure shard when user switches to a specific tab quickly
  useEffect(() => {
    if (activeTab === "LIVE_TV" || activeTab === "GUIDE" || activeTab === "SPORTS_NEWS") {
      void ensureShardLoaded("live");
    }
    if (activeTab === "CINEMA") {
      void ensureShardLoaded("cinema");
      void ensureShardLoaded("series");
    }
    if (activeTab === "REVIEWS") void ensureShardLoaded("reviews");
    if (activeTab === "AUDIO_STORIES") {
      void ensureShardLoaded("radio");
      void ensureShardLoaded("podcasts");
    }
    if (activeTab === "STUDY") void ensureShardLoaded("study");
    if (activeTab === "SPIRITUAL") void ensureShardLoaded("series");
    if (activeTab === "SHORTS") void ensureShardLoaded("shorts");
    if (activeTab === "KIDS") void ensureShardLoaded("kids");
    if (activeTab === "EXPLORE") {
      void ensureShardLoaded("live");
      void ensureShardLoaded("cinema");
      void ensureShardLoaded("series");
    }
  }, [activeTab, ensureShardLoaded]);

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

  // Full merged catalog (applying public-domain Disney classics, CMS overrides & quarantine filter)
  const allCatalog = useMemo(() => {
    const map = new Map<string, CatalogItem>();
    for (const item of CLASSIC_DISNEY_PUBLIC_DOMAIN) map.set(item.id, item);
    for (const item of baseCatalog) map.set(item.id, item);
    for (const item of freeVaultItems) if (!map.has(item.id)) map.set(item.id, item);
    for (const item of radioApiStations) if (!map.has(item.id)) map.set(item.id, item);
    for (const item of podcastApiItems) if (!map.has(item.id)) map.set(item.id, item);
    for (const item of cloudStreams) map.set(item.id, item);
    for (const item of personalStreams) map.set(item.id, item);
    return Array.from(map.values()).map((it) => {
      const override = cmsOverrides[it.id];
      const merged = override ? { ...it, ...override } : it;
      return quarantinedIds.has(it.id)
        ? { ...merged, healthStatus: "QUARANTINED" as const }
        : merged;
    });
  }, [baseCatalog, freeVaultItems, radioApiStations, podcastApiItems, cloudStreams, personalStreams, quarantinedIds, cmsOverrides]);

  const catalogById = useMemo(() => {
    const m = new Map<string, CatalogItem>();
    for (const item of allCatalog) m.set(item.id, item);
    return m;
  }, [allCatalog]);

  // Apply ?play=<id> deep-link once catalog loads
  useEffect(() => {
    if (deepLinkAppliedRef.current || allCatalog.length === 0) return;
    const params = new URLSearchParams(window.location.search);
    const playId = params.get("play");
    if (!playId) return;
    const target = catalogById.get(playId);
    if (target) {
      deepLinkAppliedRef.current = true;
      setActivePlayerItem(target);
      return;
    }
    const showMatch = seriesShows.find((s) => s.seriesId === playId);
    if (showMatch) {
      deepLinkAppliedRef.current = true;
      setSelectedSeriesShow(showMatch);
      return;
    }
    const podMatch = podcastShows.find((p) => p.id === playId);
    if (podMatch) {
      deepLinkAppliedRef.current = true;
      setAudioInitialSubTab("PODCASTS");
      setSelectedPodcastShow(podMatch);
      setActiveTab("AUDIO_STORIES");
    }
  }, [allCatalog.length, catalogById, seriesShows, podcastShows]);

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
        setPrefs((prev) => {
          const samePolarity =
            !cloudPrefs.themePalette ||
            isLightThemePalette(prev.themePalette) === isLightThemePalette(cloudPrefs.themePalette);
          return {
            ...prev,
            ...cloudPrefs,
            themePalette: samePolarity ? prev.themePalette : (cloudPrefs.themePalette || prev.themePalette),
            customPrimaryHex: prev.customPrimaryHex,
            customAccentHex: prev.customAccentHex,
          };
        }),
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

  useEffect(() => {
    localStorage.setItem(STORAGE_KEYS.audioProgress, JSON.stringify(audioProgress));
  }, [audioProgress]);

  // Merge cloud-synced PODCAST watchHistory timestamps (e.g., from SauraTV Android) into audioProgress
  const effectiveAudioProgress = useMemo(() => {
    const merged: Record<string, AudioProgressEntry> = { ...audioProgress };
    for (const [id, entry] of Object.entries(watchHistory)) {
      if (entry.sourceType !== "PODCAST" || entry.completed) continue;
      const cloudPosSec = entry.positionMs / 1000;
      const cloudDurSec = entry.durationMs / 1000;
      if (cloudPosSec < 10) continue;
      const existing = merged[id];
      if (!existing || entry.watchedAtMs > existing.updatedAtMs) {
        merged[id] = { posSec: cloudPosSec, durSec: cloudDurSec, updatedAtMs: entry.watchedAtMs };
      }
    }
    return merged;
  }, [audioProgress, watchHistory]);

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
    const heroNoiseRe = /\b(news|nasa|artemis|trailer|teaser|promo|coming up|episode|ep\s*\d+|lecture|tutorial|bootcamp|webinar|moomin|ben\s*10|tom\s*(?:&|and)\s*jerry|kantipur|aaj\s*tak|bbc|cnn|bloomberg)\b/i;
    const isCleanHeroMovie = (c: CatalogItem) =>
      (c.sourceType === "VOD" || c.sourceType === "YOUTUBE") &&
      !isStudyContent(c) &&
      !isAudioContent(c) &&
      !isShortsContent(c) &&
      !c.id.startsWith("short_") &&
      !c.seriesId &&
      !heroNoiseRe.test(`${c.name} ${c.category || ""} ${c.groupTitle || ""}`);

    const visibleById = new Map(visibleCatalog.map((c) => [c.id, c]));
    const curatedHero = (homeShard?.hero || [])
      .map((item) => visibleById.get(item.id) || (selectedLangFilter === "ALL" && !searchQuery.trim() ? item : null))
      .filter((c): c is CatalogItem => Boolean(c) && isCleanHeroMovie(c!));

    if (curatedHero.length >= 3) {
      return curatedHero.slice(0, 6);
    }

    const fallback = visibleCatalog
      .filter((c) => c.isFeatured && isCleanHeroMovie(c))
      .sort((a, b) => b.ratingScore - a.ratingScore);
    return (curatedHero.length > 0 ? [...curatedHero, ...fallback.filter((f) => !curatedHero.some((h) => h.id === f.id))] : fallback).slice(0, 6);
  }, [homeShard, visibleCatalog, selectedLangFilter, searchQuery]);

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
    const combined = [...liveTvItems, ...sportsItems].filter((ch) => {
      if (regionMode !== "BALANCED_QUOTA" && ch.regionPillar && ch.regionPillar !== regionMode) {
        return false;
      }
      if (liveCategoryFilter !== "ALL") {
        const logicalCat = resolveLiveTvLogicalCategory(ch.category).toLowerCase();
        const cat = `${logicalCat} ${ch.category} ${ch.genresCsv}`.toLowerCase();
        if (!cat.includes(liveCategoryFilter.toLowerCase())) return false;
      }
      return true;
    });
    if (sortMode === "VALUE_DESC") {
      return [...combined].sort(compareLiveTvLogical);
    }
    return sortCatalogItems(combined, sortMode, regionMode);
  }, [liveTvItems, sportsItems, regionMode, sortMode, liveCategoryFilter]);

  const allPlayableCinemaMovies = useMemo(() => {
    return sortCatalogItems(
      visibleCatalog.filter((c) => isCinemaMovieContent(c)),
      "VALUE_DESC",
      "BALANCED_QUOTA"
    );
  }, [visibleCatalog]);

  const cinemaItems = useMemo(() => {
    const baseList =
      cinemaSubTab === "RANKINGS"
        ? allPlayableCinemaMovies
        : visibleCatalog.filter((c) => matchesCinemaSubTab(c, cinemaSubTab));
    const eraFiltered = baseList.filter((c) => {
      if (cinemaEraFilter === "2020s") return c.releaseYear >= 2020;
      if (cinemaEraFilter === "2010s") return c.releaseYear >= 2010 && c.releaseYear < 2020;
      if (cinemaEraFilter === "CLASSIC") return c.releaseYear > 0 && c.releaseYear < 2010;
      return true;
    });
    if (cinemaSubTab === "HISTORY") {
      return [...eraFiltered].sort((a, b) => {
        const ya = a.releaseYear > 0 ? a.releaseYear : 9999;
        const yb = b.releaseYear > 0 ? b.releaseYear : 9999;
        if (ya !== yb) return ya - yb;
        return a.name.localeCompare(b.name);
      });
    }
    if (cinemaSubTab === "DOCUMENTARIES" && docPillarFilter !== "ALL") {
      return sortCatalogItems(
        eraFiltered.filter((c) => getDocumentaryPillar(c) === docPillarFilter),
        sortMode,
        regionMode
      );
    }
    return sortCatalogItems(eraFiltered, sortMode, regionMode);
  }, [visibleCatalog, allPlayableCinemaMovies, cinemaSubTab, cinemaEraFilter, docPillarFilter, sortMode, regionMode]);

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

  const spiritualAndYogaCatalog = useMemo(() => {
    return visibleCatalog.filter(
      (c) => c.healthStatus !== "QUARANTINED" && (isSpiritualContent(c) || isYogaWellnessContent(c))
    );
  }, [visibleCatalog]);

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

  const freshDropItems = useMemo(() => {
    const raw = homeShard?.freshDrops?.length
      ? homeShard.freshDrops
      : sortCatalogItems(
          visibleCatalog.filter((c) => c.isFreshDrop),
          "VALUE_DESC",
          "BALANCED_QUOTA"
        );
    return raw.filter((c) => !isKidsContent(c) && !isNightStoryContent(c) && !isNonCinemaJunkOrPromo(c));
  }, [homeShard, visibleCatalog]);

  const newSinceLastVisitCount = useMemo(() => {
    const mediaNew = allCatalog.filter((i) => {
      const ts = i.publishedAtIso ? Date.parse(i.publishedAtIso) : 0;
      return ts > lastVisitMs && i.isFreshDrop;
    }).length;
    const revNew = criticFeed.filter((r) => Date.parse(r.publishedAtIso) > lastVisitMs).length;
    return mediaNew + revNew;
  }, [allCatalog, criticFeed, lastVisitMs]);

  const daypart = useMemo(() => getDaypartGreeting(), []);
  const heroGreeting = useMemo(
    () =>
      formatHeroGreeting(
        currentUser,
        activeProfile.displayName,
        daypart.mood,
        daypart.title,
        daypart.subtitle
      ),
    [currentUser, activeProfile.displayName, daypart.mood, daypart.title, daypart.subtitle]
  );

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

  const handleToggleEpisodeComplete = useCallback(
    (item: CatalogItem, completed: boolean) => {
      const existing = watchHistory[item.id];
      const durationMs = existing?.durationMs || 1000;
      const entry: WatchHistoryEntry = {
        streamId: item.id,
        title: item.name,
        sourceType: item.sourceType,
        thumbnailUrl: item.posterUrl || item.logoUrl,
        category: item.category,
        durationLabel: item.durationLabel,
        positionMs: completed ? durationMs : 0,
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
      showToast(completed ? `Marked "${item.name}" complete` : `Marked "${item.name}" incomplete`);
    },
    [currentUser, watchHistory, showToast]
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

  const handleToggleFollow = useCallback(
    (id: string, label: string) => {
      setFollowedIds((prev) => {
        const next = new Set(prev);
        const nowFollowing = !next.has(id);
        if (nowFollowing) next.add(id);
        else next.delete(id);
        showToast(nowFollowing ? `Following ${label}` : `Unfollowed ${label}`);
        return next;
      });
    },
    [showToast]
  );

  const handleShareLink = useCallback(
    (title: string, id: string) => {
      const url = `${window.location.origin}${window.location.pathname}?play=${encodeURIComponent(id)}`;
      if (navigator.clipboard?.writeText) {
        void navigator.clipboard.writeText(url).catch(() => {});
      }
      showToast(`Share link copied for ${title}`);
    },
    [showToast]
  );

  const handleQuickVote = useCallback(
    (id: string, vote: "UP" | "DOWN") => {
      setQuickVotes((prev) => ({ ...prev, [id]: vote }));
      showToast(vote === "UP" ? "Marked Worth Watching" : "Got it — showing fewer like this");
    },
    [showToast]
  );

  const handleLaunchPlayerItem = useCallback((item: CatalogItem) => {
    autoFailoverHopRef.current = 0;
    setPlayerFailoverNotice(null);
    setActivePlayerItem(item);
  }, []);

  const handleReportDeadStream = useCallback(
    (dead: CatalogItem) => {
      failedStreamIdsRef.current.add(dead.id);
      setQuarantinedIds((prev) => {
        const next = new Set(prev);
        next.add(dead.id);
        return next;
      });
      const replacement = allCatalog.find(
        (c) =>
          c.id !== dead.id &&
          !quarantinedIds.has(c.id) &&
          !failedStreamIdsRef.current.has(c.id) &&
          c.healthStatus !== "QUARANTINED" &&
          c.sourceType === dead.sourceType &&
          (c.category === dead.category || c.regionPillar === dead.regionPillar)
      );
      if (replacement) {
        setPlayerFailoverNotice(`Switched from ${dead.name}`);
        setActivePlayerItem(replacement);
        showToast(`Reported ${dead.name} — switched to ${replacement.name}`);
      } else {
        setActivePlayerItem(null);
        showToast(`Reported & quarantined ${dead.name}`);
      }
    },
    [allCatalog, quarantinedIds, showToast]
  );

  const handleAutoFailoverStream = useCallback(
    (failedItem: CatalogItem): boolean => {
      failedStreamIdsRef.current.add(failedItem.id);
      if (autoFailoverHopRef.current >= 3) {
        return false;
      }
      const candidates = allCatalog.filter(
        (c) =>
          c.id !== failedItem.id &&
          !quarantinedIds.has(c.id) &&
          !failedStreamIdsRef.current.has(c.id) &&
          c.healthStatus !== "QUARANTINED" &&
          c.sourceType === failedItem.sourceType &&
          c.streamUrl &&
          c.streamUrl !== failedItem.streamUrl
      );
      if (candidates.length === 0) return false;
      const scored = candidates
        .map((c) => {
          let score = c.valueScore || 50;
          if (c.category.toLowerCase() === failedItem.category.toLowerCase()) {
            score += 45;
          }
          if (c.language.toLowerCase() === failedItem.language.toLowerCase()) {
            score += 30;
          }
          if (c.regionPillar === failedItem.regionPillar) {
            score += 20;
          }
          if (c.verificationStatus === "VERIFIED") {
            score += 25;
          }
          return { item: c, score };
        })
        .sort((a, b) => b.score - a.score);
      const best = scored[0]?.item;
      if (!best) return false;
      autoFailoverHopRef.current += 1;
      setPlayerFailoverNotice(`Auto backup from ${failedItem.name}`);
      setActivePlayerItem(best);
      showToast(`Stream unavailable — auto-switched to ${best.name}`);
      return true;
    },
    [allCatalog, quarantinedIds, showToast]
  );

  const persistAudioProgress = useCallback(
    (item: CatalogItem, posSec: number, durSec: number, completed = false) => {
      if (item.sourceType !== "PODCAST") return;
      const now = Date.now();
      setAudioProgress((prev) => {
        const next = { ...prev };
        if (completed) {
          delete next[item.id];
        } else if (posSec >= 5) {
          next[item.id] = { posSec, durSec: Number.isFinite(durSec) ? durSec : 0, updatedAtMs: now };
        }
        return next;
      });
      if (durSec > 0 && (posSec >= 10 || completed)) {
        const entry: WatchHistoryEntry = {
          streamId: item.id,
          title: item.name,
          sourceType: "PODCAST",
          thumbnailUrl: item.logoUrl || item.posterUrl || "",
          category: item.category,
          durationLabel: item.durationLabel || formatAudioClock(durSec),
          positionMs: Math.round(posSec * 1000),
          durationMs: Math.round(durSec * 1000),
          completed,
          watchedAtMs: now,
        };
        setWatchHistory((prev) => ({ ...prev, [item.id]: entry }));
        if (currentUser) {
          void saveWatchHistoryCloud(currentUser.uid, entry).catch(() => {});
        }
      }
    },
    [currentUser]
  );

  const handleSetAudioSleepTimerMinutes = useCallback(
    (minutes: number) => {
      setAudioSleepEndOfEpisode(false);
      if (minutes <= 0) {
        setAudioSleepPresetMin(null);
        setAudioSleepRemainingSec(null);
        if (miniAudioRef.current) miniAudioRef.current.volume = 1;
        return;
      }
      setAudioSleepPresetMin(minutes);
      setAudioSleepRemainingSec(minutes * 60);
      if (miniAudioRef.current) miniAudioRef.current.volume = 1;
      showToast(`Sleep timer set for ${minutes} min (8s gentle fade-out)`);
    },
    [showToast]
  );

  const handleSetAudioSleepTimerEndOfEpisode = useCallback(
    (enabled: boolean) => {
      setAudioSleepPresetMin(null);
      setAudioSleepRemainingSec(null);
      if (miniAudioRef.current) miniAudioRef.current.volume = 1;
      setAudioSleepEndOfEpisode(enabled);
      if (enabled) {
        showToast("Will pause cleanly at end of current episode");
      }
    },
    [showToast]
  );

  // Smooth volume fade-out & auto-pause for Audio Sleep Timer
  useEffect(() => {
    if (audioSleepRemainingSec === null) return;
    if (!audioIsPlaying) return;
    const id = window.setInterval(() => {
      setAudioSleepRemainingSec((prev) => {
        if (prev === null) return null;
        const next = prev - 1;
        const el = miniAudioRef.current;
        if (el) {
          if (next <= 8 && next > 0) {
            el.volume = Math.max(0.06, Math.min(1, next / 8));
          } else if (next > 8 && el.volume < 0.99) {
            el.volume = 1;
          }
        }
        if (next <= 0) {
          if (el) {
            if (activeAudioItem) {
              persistAudioProgress(activeAudioItem, el.currentTime || 0, el.duration || 0, false);
            }
            el.pause();
            el.volume = 1;
          }
          setAudioSleepPresetMin(null);
          showToast("Sleep timer paused audio cleanly — position saved");
          return null;
        }
        return next;
      });
    }, 1000);
    return () => window.clearInterval(id);
  }, [audioSleepRemainingSec !== null, audioIsPlaying, activeAudioItem, persistAudioProgress, showToast]);

  const handleDownloadOfflineEpisode = useCallback(
    async (show: RealAudioStoryShow, ep: RealAudioStoryEpisode) => {
      if (downloadingAudioMap[ep.id] !== undefined) return;
      setDownloadingAudioMap((prev) => ({ ...prev, [ep.id]: 1 }));
      try {
        const saved = await downloadAudioOffline(
          {
            episodeId: ep.id,
            showId: show.id,
            showTitle: show.title,
            title: ep.title,
            author: show.author,
            artworkUrl: show.artworkUrl,
            language: show.language,
            genre: show.genre,
            durationLabel: ep.durationLabel,
            audioUrl: ep.audioUrl,
          },
          (raw) => (isBackendProxyLikelyAvailable() ? apiUrl(`/api/proxy/stream?url=${encodeURIComponent(raw)}`) : null),
          (pct) => {
            setDownloadingAudioMap((prev) => ({ ...prev, [ep.id]: pct }));
          }
        );
        setOfflineAudioMap((prev) => ({ ...prev, [saved.episodeId]: saved }));
        showToast(`Saved "${ep.title.slice(0, 32)}" for offline listening`);
      } catch {
        showToast("Offline download blocked by remote host CORS or network error");
      } finally {
        setDownloadingAudioMap((prev) => {
          const next = { ...prev };
          delete next[ep.id];
          return next;
        });
      }
    },
    [downloadingAudioMap, showToast]
  );

  const handleDeleteOfflineEpisode = useCallback(
    async (episodeId: string, audioUrl: string) => {
      const next = await deleteOfflineAudio(episodeId, audioUrl);
      setOfflineAudioMap(next);
      showToast("Removed offline audio download");
    },
    [showToast]
  );

  const handlePlayAudio = useCallback(
    (item: CatalogItem, pushHistory = true) => {
      if (activeAudioItem && activeAudioItem.id !== item.id && miniAudioRef.current) {
        const el = miniAudioRef.current;
        if (el.currentTime >= 5) {
          persistAudioProgress(activeAudioItem, el.currentTime, el.duration || 0, false);
        }
        if (pushHistory) {
          setAudioHistory((prev) => [...prev.slice(-19), activeAudioItem]);
        }
      }
      pendingAudioResumeIdRef.current = item.sourceType === "PODCAST" ? item.id : null;
      setActiveAudioItem(item);
      setAudioCurrentSec(0);
      setAudioDurationSec(0);
      lastAudioSaveMsRef.current = Date.now();

      const startElement = (resolvedSrc: string, usingOfflineBlob = false) => {
        const el = miniAudioRef.current;
        if (!el) return;
        if (offlineBlobUrlRef.current && offlineBlobUrlRef.current !== resolvedSrc) {
          URL.revokeObjectURL(offlineBlobUrlRef.current);
          offlineBlobUrlRef.current = null;
        }
        if (usingOfflineBlob) {
          offlineBlobUrlRef.current = resolvedSrc;
        }
        el.volume = 1;
        el.src = resolvedSrc;
        el.playbackRate = playbackRate;
        el.play().catch(() => {});
      };

      void resolveOfflineAudioObjectUrl(item.streamUrl).then((blobUrl) => {
        if (blobUrl) {
          startElement(blobUrl, true);
          return;
        }
        const isDirectAudio = /\.(mp3|m4a|aac|ogg|wav)(\?|$)/i.test(item.streamUrl);
        const networkUrl =
          !isDirectAudio && isBackendProxyLikelyAvailable()
            ? apiUrl(`/api/proxy/stream?url=${encodeURIComponent(item.streamUrl)}`)
            : item.streamUrl;
        startElement(networkUrl, false);
      });
    },
    [activeAudioItem, persistAudioProgress, playbackRate]
  );

  const handlePlayAudioWithQueue = useCallback(
    (item: CatalogItem, queue: CatalogItem[]) => {
      setAudioQueue(queue);
      handlePlayAudio(item, true);
    },
    [handlePlayAudio]
  );

  const toAudioCatalogItem = (show: PodcastShow, ep: PodcastEpisode): CatalogItem => ({
    id: ep.id,
    name: `${ep.title} — ${show.title}`,
    countryCode: show.regionPillar === "NEPAL" ? "np" : show.regionPillar === "INDIA" ? "in" : "us",
    countryName: regionLabel(show.regionPillar),
    flagEmoji: "🎙️",
    category: show.category,
    streamUrl: ep.audioUrl,
    logoUrl: show.artworkUrl,
    posterUrl: show.artworkUrl,
    language: show.language,
    audioLanguages: show.language,
    maturityRating: "G",
    isFeatured: false,
    sourceOrigin: show.author,
    sourceType: "PODCAST",
    durationLabel: ep.durationLabel,
    creatorHandle: show.author,
    description: ep.description,
    qualityLabel: "AUDIO",
    ratingScore: 4.5,
    releaseYear: new Date(ep.publishedAtIso).getUTCFullYear() || 2025,
    genresCsv: `Podcast,${show.category}`,
    hasCaptions: false,
    probeSummary: `${show.title} • ${ep.durationLabel}`,
    reviewCount: 0,
    curatedRank: 0,
    acclaimBadge: show.category,
    verificationStatus: "VERIFIED",
    healthStatus: "PASS",
    regionPillar: show.regionPillar,
    publishedAtIso: ep.publishedAtIso,
  });

  const handlePlayPodcastEpisode = useCallback(
    (show: PodcastShow, ep: PodcastEpisode) => {
      handlePlayAudio(toAudioCatalogItem(show, ep));
    },
    [handlePlayAudio]
  );

  const handleEnqueueEpisode = useCallback(
    (show: PodcastShow, ep: PodcastEpisode) => {
      const item = toAudioCatalogItem(show, ep);
      setAudioQueue((prev) => [...prev.filter((x) => x.id !== item.id), item]);
      showToast(`Queued: ${ep.title.slice(0, 32)}`);
    },
    [showToast]
  );

  const handleSkipQueue = useCallback(() => {
    setAudioQueue((prev) => {
      if (prev.length === 0) return prev;
      const [next, ...rest] = prev;
      showToast(`Up next: ${next.name.split(" — ")[0].slice(0, 38)}`);
      handlePlayAudio(next, true);
      return rest;
    });
  }, [handlePlayAudio, showToast]);

  const handlePrevAudio = useCallback(() => {
    setAudioHistory((prev) => {
      if (prev.length === 0) return prev;
      const previous = prev[prev.length - 1];
      if (activeAudioItem) {
        setAudioQueue((q) => [activeAudioItem, ...q]);
      }
      handlePlayAudio(previous, false);
      return prev.slice(0, -1);
    });
  }, [activeAudioItem, handlePlayAudio]);

  const handleRefreshLiveRadio = useCallback(async () => {
    setLiveRadioRefreshing(true);
    const country = regionMode === "NEPAL" ? "NP" : regionMode === "INDIA" ? "IN" : regionMode === "WEST" ? "US" : "";
    const fresh = await fetchLiveRadioBrowser(country);
    if (fresh.length > 0) {
      setRadioApiStations((prev) => {
        const m = new Map<string, CatalogItem>();
        for (const s of fresh) m.set(s.id, s);
        for (const s of prev) if (!m.has(s.id)) m.set(s.id, s);
        return Array.from(m.values());
      });
      showToast(`Refreshed ${fresh.length} live FM stations`);
    } else {
      showToast("Live radio directory temporarily unreachable");
    }
    setLiveRadioRefreshing(false);
  }, [regionMode, showToast]);

  const handleSelectMood = useCallback(
    (mood: string) => {
      if (mood === "15m") {
        setActiveTab("SHORTS");
      } else if (mood === "date_night") {
        setCinemaSubTab("MOVIES");
        setSortMode("RATING");
        setActiveTab("CINEMA");
      } else if (mood === "late_night") {
        setAudioInitialSubTab("STORIES");
        setActiveTab("AUDIO_STORIES");
      } else if (mood === "learn") {
        setActiveTab("STUDY");
      } else if (mood === "news") {
        setLiveCategoryFilter("News");
        setActiveTab("LIVE_TV");
      } else if (mood === "family") {
        setActiveTab("KIDS");
      }
    },
    []
  );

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
    const candidate = resume || freshDropItems[0] || recentPositiveMovies[0] || liveTvItems[0] || visibleCatalog[0];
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
        <div className="thumb-vignette" />
        <div className="thumb-play-overlay" aria-hidden="true">
          <div className="thumb-play-circle">
            <Play size={18} fill="currentColor" />
          </div>
        </div>
        <span
          className={`card-micro-badge ${
            item.sourceType === "LIVE_TV" ? "live" : item.isFreshDrop ? "verified" : ""
          }`}
        >
          {item.sourceType === "LIVE_TV"
            ? "LIVE"
            : item.isFreshDrop
            ? "NEW"
            : label}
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
      <CinemaRailRow
        title={title}
        actionLabel={seeAllTab ? "Explore All" : undefined}
        onActionClick={seeAllTab ? () => setActiveTab(seeAllTab) : undefined}
        railClassName={railClass}
      >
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
              <div className="card-meta" style={{ display: "flex", alignItems: "center", gap: 5 }}>
                <FlagBadge code={item.countryCode} countryName={item.countryName} size={11} />
                <span>
                  {item.language} • ★ {item.ratingScore.toFixed(1)}
                </span>
              </div>
            </div>
          </div>
        ))}
      </CinemaRailRow>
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
            { id: "CINEMA", label: "Cinema & Series", icon: Film },
            { id: "LIVE_TV", label: "Live TV", icon: Tv },
            { id: "SPORTS_NEWS", label: "Sports & News", icon: Trophy },
            { id: "SPIRITUAL", label: "Spiritual & Yoga", icon: Sparkles },
            { id: "GUIDE", label: "Live Guide", icon: Calendar },
            ...(shortsItems.length >= 12
              ? [{ id: "SHORTS" as NavTab, label: "Reels", icon: Flame }]
              : []),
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
            { id: "PROFILE", label: "My Profile", icon: UserIcon },
            { id: "STUDIO", label: "Studio", icon: Sliders },
            { id: "SETTINGS", label: "Settings", icon: SettingsIcon },
          ],
        },
      ];

  const flatNavItems = useMemo(
    () => navGroups.flatMap((g) => g.items),
    [kidsModeLocked, shortsItems.length]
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
          <div
            className="brand-logo-frame"
            onClick={() => setActiveTab(kidsModeLocked ? "KIDS" : "HOME")}
            role="button"
            tabIndex={0}
            aria-label="Go to SauraTV Home"
            onKeyDown={(e) => {
              if (e.key === "Enter" || e.key === " ") {
                e.preventDefault();
                setActiveTab(kidsModeLocked ? "KIDS" : "HOME");
              }
            }}
          >
            <img
              src="./sauratv-logo.png"
              alt="SauraTV Logo"
              className="brand-logo"
            />
          </div>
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
        <header className={`top-bar ${activeTab === "HOME" ? "home-over-hero" : ""}`}>
          <div className="search-box" onClick={() => setCommandOpen(true)} style={{ cursor: "pointer" }}>
            <Search size={16} color="var(--text-muted)" />
            <input
              type="search"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              onClick={(e) => e.stopPropagation()}
              placeholder="Search movies, series, Live TV, podcasts, reviews..."
              aria-label="Search SauraTV catalog"
            />
            <span className="search-kbd" aria-hidden="true">Ctrl+K</span>
          </div>

          <div className="top-bar-actions">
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

            <button
              type="button"
              className="profile-avatar-btn"
              onClick={() => setActiveTab("PROFILE")}
              title={`Active profile: ${activeProfile.displayName} — click to customize profile & theme`}
              aria-label={`Open profile ${activeProfile.displayName}`}
            >
              <span className="profile-avatar-dot" style={{ background: activeProfile.avatarColor }}>
                {activeProfile.avatarEmoji}
              </span>
              <FlagBadge code={activeProfile.homeCountryCode} countryName={activeProfile.homeCountryName} size={12} />
              <span>{activeProfile.displayName.split(" ")[0]}</span>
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
          <div className="home-page-flow">
            {catalogLoading && !activeHero ? (
              <div className="page-container">
                <HeroSkeleton />
              </div>
            ) : activeHero ? (
              <section className="hero-banner" aria-label="Featured spotlight">
                <div className="hero-media">
                  <SmartMediaImage
                    src={activeHero.backdropUrl || activeHero.posterUrl || activeHero.logoUrl}
                    alt={activeHero.name}
                    category={buildCategoryLabel(activeHero)}
                    aspectClass="WIDESCREEN_16_9"
                    loading="eager"
                  />
                </div>
                <div className="hero-content">
                  <div className="hero-spotlight-body">
                    <div className="hero-greeting-eyebrow">
                      <span className="hero-greeting-dot" aria-hidden="true" />
                      <span>
                        {heroGreeting.salutation} • {activeHero.sourceType === "LIVE_TV" ? "LIVE NOW" : "FEATURED TONIGHT"}
                      </span>
                      {heroItems.length > 1 && (
                        <span style={{ opacity: 0.7 }}>
                          {(heroIndex % heroItems.length) + 1}/{heroItems.length}
                        </span>
                      )}
                    </div>
                    <h1 className="hero-title-display display-font">{activeHero.name}</h1>
                    <div className="hero-meta-strip">
                      <span className="hero-match-pill">
                        {Math.min(99, Math.max(78, Math.round(activeHero.valueScore || activeHero.ratingScore * 19)))}% Match
                      </span>
                      {activeHero.releaseYear > 0 && <span>{activeHero.releaseYear}</span>}
                      <span className="hero-meta-outline">
                        {activeHero.qualityLabel || (activeHero.sourceType === "LIVE_TV" ? "LIVE" : "HD")}
                      </span>
                      <span className="hero-meta-outline">{activeHero.maturityRating || "PG"}</span>
                      <FlagBadge code={activeHero.countryCode} countryName={activeHero.countryName} size={13} />
                      <span>
                        {activeHero.language} • {activeHero.category}
                      </span>
                    </div>
                    <p className="hero-synopsis">
                      {activeHero.description || activeHero.probeSummary || heroGreeting.subtitle}
                    </p>
                    <div className="hero-cta-row">
                      <button
                        type="button"
                        className="hero-play-btn"
                        onClick={() => {
                          addHabitMinutes(2);
                          handleLaunchPlayerItem(activeHero);
                        }}
                      >
                        <Play size={18} fill="currentColor" /> Play
                      </button>
                      <button
                        type="button"
                        className="hero-glass-btn"
                        onClick={() => void handleToggleFavorite(activeHero)}
                      >
                        {favoriteIds.has(activeHero.id) ? <CheckCircle2 size={17} /> : <Plus size={18} />}
                        {favoriteIds.has(activeHero.id) ? "In My List" : "My List"}
                      </button>
                      <button
                        type="button"
                        className="hero-icon-btn"
                        onClick={() => handleQuickVote(activeHero.id, "UP")}
                        aria-label="Worth Watching"
                        title="Worth Watching"
                      >
                        <ThumbsUp
                          size={17}
                          color={quickVotes[activeHero.id] === "UP" ? "#4ade80" : undefined}
                        />
                      </button>
                      <button
                        type="button"
                        className="hero-icon-btn"
                        onClick={() => handleShareLink(activeHero.name, activeHero.id)}
                        aria-label="Share"
                        title="Share"
                      >
                        <Share2 size={17} />
                      </button>
                    </div>
                  </div>
                </div>
                {heroItems.length > 1 && (
                  <div className="hero-dots-bar" aria-label="Featured slides">
                    {heroItems.map((slide, idx) => {
                      const isActive = idx === heroIndex % heroItems.length;
                      return (
                        <button
                          key={slide.id}
                          type="button"
                          className={`hero-dot-btn ${isActive ? "active" : ""}`}
                          onClick={() => setHeroIndex(idx)}
                          aria-label={`Show featured slide ${idx + 1}: ${slide.name}`}
                        />
                      );
                    })}
                  </div>
                )}
              </section>
            ) : null}

            <div className="home-rails-container">
              {announcementBanner && (
                <div
                  className="glass-panel"
                  style={{
                    marginBottom: 14,
                    padding: "10px 16px",
                    borderRadius: 12,
                    fontSize: 13,
                    display: "flex",
                    alignItems: "center",
                    justifyContent: "space-between",
                    gap: 10,
                    borderColor: "color-mix(in srgb, var(--accent) 45%, var(--border))",
                  }}
                >
                  <span>{announcementBanner}</span>
                  <span className="badge quality">Notice</span>
                </div>
              )}
              {catalogLoading && freshDropItems.length === 0 && (
                <GridSkeleton count={6} ratio="ratio-wide" />
              )}

              {continueWatchingItems.length > 0 && (
                <CinemaRailRow
                  title="Continue Watching"
                  railClassName="rail-scroll wide-rail"
                >
                  {continueWatchingItems.map(({ history, item }) => {
                    const pct =
                      history.durationMs > 0
                        ? Math.min(100, Math.round((history.positionMs / history.durationMs) * 100))
                        : 15;
                    return (
                      <div
                        key={item.id}
                        className="media-card"
                        onClick={() => handleLaunchPlayerItem(item)}
                      >
                        <div className="thumb-wrap ratio-wide">
                          <SmartMediaImage
                            src={item.posterUrl || item.logoUrl}
                            alt={item.name}
                            category={buildCategoryLabel(item)}
                            aspectClass="WIDESCREEN_16_9"
                          />
                          <div className="thumb-vignette" />
                          <div className="thumb-play-overlay" aria-hidden="true">
                            <div className="thumb-play-circle">
                              <Play size={18} fill="currentColor" />
                            </div>
                          </div>
                          <div
                            className="progress-bar-track"
                            style={{ position: "absolute", left: 0, right: 0, bottom: 0, zIndex: 3, height: 3 }}
                          >
                            <div className="progress-bar-fill" style={{ width: `${pct}%` }} />
                          </div>
                        </div>
                        <div className="card-body">
                          <div className="card-title">{item.name}</div>
                          <div className="card-meta" style={{ color: "var(--accent-soft)" }}>
                            {pct}% watched • Resume
                          </div>
                        </div>
                      </div>
                    );
                  })}
                </CinemaRailRow>
              )}

              {/* Slim One-Line Quick Hub & Streak Ribbon */}
              <section className="concierge-ribbon" style={{ marginTop: 14 }}>
                <div style={{ display: "flex", alignItems: "center", gap: 10, flexWrap: "wrap" }}>
                  <span className="badge verified">🔥 {habitStats.currentStreakDays}d Streak</span>
                  <span style={{ fontSize: 12.5, fontWeight: 700, color: "var(--text-muted)" }}>
                    {habitStats.dailyActiveMinutes}/15m daily goal
                  </span>
                </div>
                <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
                  <button type="button" className="pill-btn compact" onClick={() => setActiveTab("LIVE_TV")}>
                    <Tv size={13} /> Live TV
                  </button>
                  <button type="button" className="pill-btn compact" onClick={() => setActiveTab("CINEMA")}>
                    Movies
                  </button>
                  <button type="button" className="pill-btn compact" onClick={() => setActiveTab("KIDS")}>
                    Kids Corner
                  </button>
                  <button
                    type="button"
                    className="pill-btn compact"
                    onClick={() => {
                      setAudioInitialSubTab("STORIES");
                      setActiveTab("AUDIO_STORIES");
                    }}
                  >
                    <Moon size={13} /> Night Stories
                  </button>
                  <button type="button" className="pill-btn compact" onClick={() => setActiveTab("STUDY")}>
                    Study Lounge
                  </button>
                  <button type="button" className="pill-btn compact" onClick={() => setActiveTab("REVIEWS")}>
                    <Newspaper size={13} /> Reviews
                  </button>
                </div>
              </section>

              {/* Top 10 Movies Today (strictly deduplicated against Hero) */}
              {(() => {
                const heroIdSet = new Set(heroItems.map((h) => h.id));
                const top10Movies = (recentPositiveMovies.length >= 6 ? recentPositiveMovies : freshDropItems)
                  .filter((item) => !heroIdSet.has(item.id) && item.sourceType !== "LIVE_TV" && !item.id.startsWith("short_"))
                  .slice(0, 10);
                if (top10Movies.length < 3) return null;
                return (
                  <CinemaRailRow
                    title="Top 10 Movies Today"
                    actionLabel="All Movies"
                    onActionClick={() => setActiveTab("CINEMA")}
                    railClassName="rail-scroll top10-rail"
                  >
                    {top10Movies.map((item, idx) => (
                      <div
                        key={`top10_${item.id}`}
                        className="top10-item"
                        onClick={() => {
                          addHabitMinutes(2);
                          handleLaunchPlayerItem(item);
                        }}
                        role="button"
                        tabIndex={0}
                        onKeyDown={(e) => {
                          if (e.key === "Enter") handleLaunchPlayerItem(item);
                        }}
                        title={`${idx + 1}. ${item.name}`}
                      >
                        <span className="top10-rank-num" aria-hidden="true">
                          {idx + 1}
                        </span>
                        <div className="top10-card-body">
                          <div className="top10-poster">
                            <SmartMediaImage
                              src={item.backdropUrl || item.posterUrl || item.logoUrl}
                              alt={item.name}
                              category={buildCategoryLabel(item)}
                              aspectClass="WIDESCREEN_16_9"
                            />
                            <div className="thumb-vignette" />
                          </div>
                          <div className="top10-meta">
                            <span className="top10-title">{item.name}</span>
                            <span className="top10-sub">
                              <strong style={{ color: "var(--emerald)" }}>★ {item.ratingScore.toFixed(1)}</strong>
                              {item.releaseYear > 0 ? ` • ${item.releaseYear}` : ""}
                              {item.language ? ` • ${item.language}` : ""}
                            </span>
                          </div>
                        </div>
                      </div>
                    ))}
                  </CinemaRailRow>
                );
              })()}

              {/* ONE unified Live TV Now shelf (balanced NP / IN / West / Global) */}
              {renderMediaRail("Live TV Now (NP • IN • Global)", liveTvItems.slice(0, 14), "LIVE_TV", "wide")}

              {/* ONE unified Series & Playlists shelf (1 card per show, never raw episode spam) */}
              {seriesShows.filter((s) => !isKidsSeriesShow(s) && s.seriesKind !== "LEARNING_TRACK").length > 0 && (
                <section>
                  <div className="section-header">
                    <h2 style={{ margin: 0, fontSize: 19 }}>Series &amp; Playlists</h2>
                    <button
                      type="button"
                      className="pill-btn compact"
                      onClick={() => {
                        setCinemaSubTab("SERIES");
                        setActiveTab("CINEMA");
                      }}
                    >
                      All Series ({seriesShows.length})
                    </button>
                  </div>
                  <div className="rail-scroll wide-rail">
                    {seriesShows
                      .filter((s) => !isKidsSeriesShow(s) && s.seriesKind !== "LEARNING_TRACK")
                      .slice(0, 14)
                      .map((show) => (
                        <div
                          key={show.seriesId}
                          className="media-card"
                          onClick={() => {
                            void ensureShardLoaded("series").then(() => {
                              setSelectedSeriesShow(show);
                            });
                            setSelectedSeriesShow(show);
                          }}
                        >
                          <div className="thumb-wrap ratio-wide">
                            <SmartMediaImage
                              src={show.posterUrl || show.backdropUrl}
                              alt={show.title}
                              category={show.category}
                              aspectClass="WIDESCREEN_16_9"
                            />
                            <div className="thumb-vignette" />
                            <span className="card-micro-badge">
                              {show.seasonCount}S • {show.episodeCount} EP
                            </span>
                          </div>
                          <div className="card-body">
                            <div className="card-title">{show.title}</div>
                            <div className="card-meta" style={{ display: "flex", alignItems: "center", gap: 5 }}>
                              <FlagBadge
                                code={show.episodes?.[0]?.countryCode || regionFlagCode(show.regionPillar)}
                                countryName={show.episodes?.[0]?.countryName || regionLabel(show.regionPillar)}
                                size={12}
                              />
                              <span>{show.category} • {show.language}</span>
                            </div>
                          </div>
                        </div>
                      ))}
                  </div>
                </section>
              )}

              {/* Short Films • 7–35 min (strictly separate from 60s Reels & full movies) */}
              {freshDropItems.filter((i) => i.id.startsWith("short_")).length > 0 &&
                renderMediaRail(
                  "Short Films • 7–35 min",
                  freshDropItems.filter((i) => i.id.startsWith("short_")),
                  "CINEMA",
                  "wide"
                )}

              {/* Kids Corner • 1 clean card per official show/channel (no episode suffixes on Home) */}
              {(() => {
                const seenKids = new Set<string>();
                const cleanKidsRow = [...kidsItems, ...CLASSIC_DISNEY_PUBLIC_DOMAIN]
                  .filter((item) => {
                    const key = item.seriesId || item.name.toLowerCase().replace(/[^a-z0-9]+/g, "").slice(0, 18);
                    if (seenKids.has(key)) return false;
                    seenKids.add(key);
                    return true;
                  })
                  .map((item) => {
                    if (item.seriesId && /ep\.?\s*\d+|episode|s\d+\s*e\d+|—|\|/i.test(item.name)) {
                      const cleanName = (item as CatalogItem & { seriesTitle?: string }).seriesTitle ||
                        item.name.split(/\s*[—|]\s*/)[0].trim();
                      return { ...item, name: cleanName };
                    }
                    return item;
                  });
                return renderMediaRail("Kids Corner • Official Shows", cleanKidsRow.slice(0, 12), "KIDS", "wide");
              })()}

              {/* Step-Wise Learning Tracks (1 card per track) */}
              {seriesShows.filter((s) => s.seriesKind === "LEARNING_TRACK").length > 0 && (
                <section>
                  <div className="section-header">
                    <h2 style={{ margin: 0, fontSize: 19 }}>Step-Wise Learning Tracks</h2>
                    <button type="button" className="pill-btn compact" onClick={() => setActiveTab("STUDY")}>
                      Study Lounge
                    </button>
                  </div>
                  <div className="rail-scroll wide-rail">
                    {seriesShows
                      .filter((s) => s.seriesKind === "LEARNING_TRACK")
                      .map((show) => (
                        <div
                          key={show.seriesId}
                          className="media-card"
                          onClick={() => {
                            void ensureShardLoaded("series").then(() => {
                              setSelectedSeriesShow(show);
                            });
                            setSelectedSeriesShow(show);
                          }}
                        >
                          <div className="thumb-wrap ratio-wide">
                            <SmartMediaImage
                              src={show.posterUrl || show.backdropUrl}
                              alt={show.title}
                              category={show.category}
                              aspectClass="WIDESCREEN_16_9"
                            />
                            <div className="thumb-vignette" />
                            <span className="card-micro-badge verified">{show.episodeCount} Steps</span>
                          </div>
                          <div className="card-body">
                            <div className="card-title">{show.title}</div>
                            <div className="card-meta">{show.language} • Structured Track</div>
                          </div>
                        </div>
                      ))}
                  </div>
                </section>
              )}
            </div>
          </div>
        )}

        {activeTab === "SPORTS_NEWS" && (
          <div className="page-container">
            <SportsAndNewsView
              liveChannels={liveTvItems}
              onPlayChannel={(item) => handleLaunchPlayerItem(item)}
              onStatusToast={showToast}
            />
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
              <div style={{ display: "flex", gap: 8, flexWrap: "wrap", alignItems: "center" }}>
                <div className="segmented-control" role="group" aria-label="Region quota filter">
                  {(
                    [
                      ["BALANCED_QUOTA", "Balanced", ""],
                      ["NEPAL", "Nepal", "np"],
                      ["INDIA", "India", "in"],
                      ["WEST", "West", "us"],
                      ["GLOBAL", "Global", ""],
                    ] as Array<[RegionFilterMode, string, string]>
                  ).map(([code, label, flagCode]) => (
                    <button
                      key={code}
                      type="button"
                      className={`seg-btn ${regionMode === code ? "active" : ""}`}
                      onClick={() => setRegionMode(code)}
                      style={{ display: "inline-flex", alignItems: "center", gap: 5 }}
                    >
                      {code !== "BALANCED_QUOTA" && <FlagBadge code={flagCode} countryName={label} size={13} />}
                      <span>{label}</span>
                    </button>
                  ))}
                </div>
                <select
                  className="sort-select"
                  aria-label="Sort channels"
                  value={sortMode}
                  onChange={(e) => setSortMode(e.target.value as SortMode)}
                >
                  <option value="VALUE_DESC">Value Score</option>
                  <option value="RATING">Top Rated</option>
                  <option value="POPULAR">Most Popular</option>
                  <option value="NEWEST">Newest → Oldest</option>
                  <option value="OLDEST">Oldest → Newest</option>
                  <option value="TITLE_ASC">Title A → Z</option>
                  <option value="TITLE_DESC">Title Z → A</option>
                </select>
              </div>
            </div>

            <div style={{ display: "flex", gap: 6, flexWrap: "wrap", marginBottom: 18 }}>
              {["ALL", ...LIVE_TV_CATEGORY_ORDER.filter((c) => c !== "Other")].map((cat) => (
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
              (() => {
                const countryOrder = ["np", "in", "us", "gb", "pk"];
                const countryGroups = new Map<string, { code: string; name: string; channels: CatalogItem[] }>();
                for (const ch of filteredLiveChannels) {
                  const rawCode = (ch.countryCode || "gl").toLowerCase();
                  const bucketKey = countryOrder.includes(rawCode) ? rawCode : "global";
                  const existing = countryGroups.get(bucketKey) || {
                    code: bucketKey === "global" ? "gl" : bucketKey,
                    name:
                      bucketKey === "np"
                        ? "Nepal"
                        : bucketKey === "in"
                          ? "India"
                          : bucketKey === "us"
                            ? "United States"
                            : bucketKey === "gb"
                              ? "United Kingdom"
                              : bucketKey === "pk"
                                ? "Pakistan"
                                : "Global & International",
                    channels: [],
                  };
                  existing.channels.push(ch);
                  countryGroups.set(bucketKey, existing);
                }
                const orderedGroups = [...countryOrder, "global"]
                  .map((k) => countryGroups.get(k))
                  .filter((g): g is { code: string; name: string; channels: CatalogItem[] } => Boolean(g && g.channels.length > 0));

                return (
                  <div style={{ display: "grid", gap: 28 }}>
                    {orderedGroups.map((group) => {
                      const byCat = new Map<string, CatalogItem[]>();
                      for (const ch of group.channels) {
                        const catName = resolveLiveTvLogicalCategory(ch.category);
                        const list = byCat.get(catName) || [];
                        list.push(ch);
                        byCat.set(catName, list);
                      }
                      const activeCats = LIVE_TV_CATEGORY_ORDER.filter((c) => (byCat.get(c)?.length || 0) > 0);
                      return (
                        <section key={group.code} style={{ display: "grid", gap: 14 }}>
                          <div
                            style={{
                              display: "flex",
                              alignItems: "center",
                              gap: 10,
                              borderBottom: "1px solid var(--border)",
                              paddingBottom: 8,
                            }}
                          >
                            <FlagBadge code={group.code} countryName={group.name} size={18} />
                            <h2 style={{ margin: 0, fontSize: 20, fontWeight: 800 }}>{group.name}</h2>
                            <span className="badge quality">{group.channels.length} live</span>
                          </div>
                          {activeCats.map((catName) => {
                            const catList = byCat.get(catName) || [];
                            const showLimit = liveCategoryFilter === "ALL" ? 12 : 48;
                            return (
                              <div key={`${group.code}_${catName}`} style={{ display: "grid", gap: 8 }}>
                                <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", gap: 8, flexWrap: "wrap" }}>
                                  <div style={{ display: "flex", alignItems: "center", gap: 8 }}>
                                    <h3 style={{ margin: 0, fontSize: 14, fontWeight: 700, color: "var(--accent-soft)" }}>
                                      {catName}
                                    </h3>
                                    <span style={{ fontSize: 11.5, color: "var(--text-muted)" }}>
                                      {catList.length} channels
                                    </span>
                                  </div>
                                  {catList.length > showLimit && (
                                    <button
                                      type="button"
                                      className="pill-btn compact"
                                      onClick={() => {
                                        setLiveCategoryFilter(catName);
                                        if (group.code === "np") setRegionMode("NEPAL");
                                        else if (group.code === "in") setRegionMode("INDIA");
                                        else if (group.code === "us" || group.code === "gb") setRegionMode("WEST");
                                        else setRegionMode("GLOBAL");
                                      }}
                                    >
                                      View all {catList.length} →
                                    </button>
                                  )}
                                </div>
                                <div className="media-grid wide-grid">
                                  {catList.slice(0, showLimit).map((ch) => (
                                    <div key={ch.id} className="media-card" onClick={() => setActivePlayerItem(ch)}>
                                      {renderUniformThumb(ch, "LIVE", "WIDESCREEN_16_9")}
                                      <div className="card-body">
                                        <div className="card-title">{ch.name}</div>
                                        <div className="card-meta" style={{ display: "flex", alignItems: "center", gap: 5 }}>
                                          <FlagBadge code={ch.countryCode} countryName={ch.countryName} size={12} />
                                          <span>{ch.countryName} • {catName}</span>
                                        </div>
                                      </div>
                                    </div>
                                  ))}
                                </div>
                              </div>
                            );
                          })}
                        </section>
                      );
                    })}
                  </div>
                );
              })()
            )}
          </div>
        )}

        {activeTab === "GUIDE" && (
          <Suspense fallback={<PageSkeleton />}>
            <LiveGuideView
              channels={visibleCatalog}
              programs={epgPrograms}
              reminders={reminders}
              onPlayChannel={setActivePlayerItem}
              onToggleReminder={(ch, prog) => void handleToggleReminder(ch, prog)}
            />
          </Suspense>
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
              <div style={{ display: "flex", gap: 8, flexWrap: "wrap", alignItems: "center" }}>
                <div className="segmented-control" role="group" aria-label="Cinema region quota filter">
                  {(
                    [
                      ["BALANCED_QUOTA", "Balanced", ""],
                      ["NEPAL", "Nepal", "np"],
                      ["INDIA", "India", "in"],
                      ["WEST", "West", "us"],
                      ["GLOBAL", "Global", ""],
                    ] as Array<[RegionFilterMode, string, string]>
                  ).map(([code, label, flagCode]) => (
                    <button
                      key={code}
                      type="button"
                      className={`seg-btn ${regionMode === code ? "active" : ""}`}
                      onClick={() => setRegionMode(code)}
                      style={{ display: "inline-flex", alignItems: "center", gap: 5 }}
                    >
                      {code !== "BALANCED_QUOTA" && <FlagBadge code={flagCode} countryName={label} size={13} />}
                      <span>{label}</span>
                    </button>
                  ))}
                </div>
                <select
                  className="sort-select"
                  aria-label="Sort cinema"
                  value={sortMode}
                  onChange={(e) => setSortMode(e.target.value as SortMode)}
                >
                  <option value="VALUE_DESC">Value Score</option>
                  <option value="NEWEST">Newest → Oldest</option>
                  <option value="OLDEST">Oldest → Newest</option>
                  <option value="TITLE_ASC">Title A → Z</option>
                  <option value="TITLE_DESC">Title Z → A</option>
                  <option value="RATING">Top Rated</option>
                  <option value="POPULAR">Most Popular</option>
                </select>
                {cinemaItems.length > 0 && (
                  <button
                    type="button"
                    className="pill-btn compact"
                    title="Play a random movie from current view"
                    onClick={() => {
                      const pick = cinemaItems[Math.floor(Math.random() * cinemaItems.length)];
                      if (pick) {
                        setActivePlayerItem(pick);
                        showToast(`Surprise pick: ${pick.name.slice(0, 42)}`);
                      }
                    }}
                  >
                    <Shuffle size={13} /> Surprise Me
                  </button>
                )}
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
              <div className="segmented-control" role="tablist" aria-label="Cinema categories" style={{ flexWrap: "wrap" }}>
                {(
                  [
                    ["ALL", "All Cinema"],
                    ["MOVIES", "Movies (40m+)"],
                    ["SHORT_FILMS", "Short Films (7–35m)"],
                    ["HISTORY", "History Timeline"],
                    ["DOCUMENTARIES", "Documentaries"],
                    ["SERIES", "Series Playlists"],
                    ["CRIME_SERIES", "Crime Year-Wise"],
                    ["HORROR_SERIES", "Horror Series"],
                    ["COMEDY", "Comedy Vault"],
                    ["SOUTH_DUB", "South Hindi Dub"],
                    ["PAK_DRAMA", "Pakistani Drama"],
                    ["K_DRAMA", "K-Drama"],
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

            {cinemaSubTab === "K_DRAMA" && (
              <div
                className="glass-panel"
                style={{
                  padding: "12px 16px",
                  marginBottom: 16,
                  display: "flex",
                  alignItems: "center",
                  justifyContent: "space-between",
                  gap: 12,
                  flexWrap: "wrap",
                  fontSize: 12.5,
                  color: "var(--text-muted)",
                }}
              >
                <span>
                  <strong style={{ color: "var(--text)" }}>Official Free K-Dramas:</strong> Full episodes below stream legally from <strong>KBS WORLD TV</strong> with English/multi subtitles (unofficial Hindi-dub reuploads are excluded for safety). For licensed Hindi-dubbed K-Dramas, check official partners:
                </span>
                <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
                  <a
                    href="https://www.viki.com/categories/hindi-sub"
                    target="_blank"
                    rel="noopener noreferrer"
                    className="pill-btn compact"
                    style={{ textDecoration: "none" }}
                  >
                    <ExternalLink size={12} /> Rakuten Viki
                  </a>
                  <a
                    href="https://www.youtube.com/@playflixofficial"
                    target="_blank"
                    rel="noopener noreferrer"
                    className="pill-btn compact"
                    style={{ textDecoration: "none" }}
                  >
                    <ExternalLink size={12} /> PlayFlix Official
                  </a>
                </div>
              </div>
            )}

            {cinemaSubTab === "COMEDY" ? (
              <ComedyVaultView
                comedyMovies={allPlayableCinemaMovies.filter((m) => isComedyContent(m))}
                seriesShows={seriesShows}
                onPlayItem={setActivePlayerItem}
                onOpenSeries={setSelectedSeriesShow}
                onSurpriseMe={(pick) => {
                  setActivePlayerItem(pick);
                  showToast(`Comedy pick: ${pick.name.slice(0, 42)}`);
                }}
              />
            ) : (cinemaSubTab === "SERIES" || cinemaSubTab === "CRIME_SERIES" || cinemaSubTab === "HORROR_SERIES" || cinemaSubTab === "PAK_DRAMA" || cinemaSubTab === "K_DRAMA") && seriesShows.length > 0 ? (
              (() => {
                const scoped = seriesShows.filter((s) => {
                  if (cinemaSubTab === "CRIME_SERIES") return s.seriesKind === "CRIME_ANTHOLOGY" || /crime_patrol|savdhaan|byomkesh/i.test(s.seriesId);
                  if (cinemaSubTab === "HORROR_SERIES") return s.seriesKind === "HORROR_ANTHOLOGY" || /zee_horror|aahat/i.test(s.seriesId);
                  if (cinemaSubTab === "PAK_DRAMA") return s.category === "Pakistani Drama";
                  if (cinemaSubTab === "K_DRAMA") return s.category === "K-Drama";
                  if (s.seriesKind === "LEARNING_TRACK") return false;
                  return regionMode === "BALANCED_QUOTA" || s.regionPillar === regionMode || s.seriesKind === "DEVOTIONAL_EPIC" || s.seriesKind === "CRIME_ANTHOLOGY" || s.seriesKind === "HORROR_ANTHOLOGY" || s.seriesKind === "KIDS_SERIES";
                });
                const shelves: Array<{ key: string; title: string; subtitle: string; items: SeriesShowGroup[] }> =
                  cinemaSubTab === "SERIES"
                    ? [
                        { key: "DEVOTIONAL_EPIC", title: "🕉️ Devotional Epics — Episode-Wise Playlists", subtitle: "Ramayan, Mahabharat & Shri Krishna from official Tilak & Pen Bhakti channels", items: scoped.filter((s) => s.seriesKind === "DEVOTIONAL_EPIC") },
                        { key: "CLASSIC_COMEDY", title: "🎭 Comedy Series & Classics (Episode-Wise)", subtitle: "Taarak Mehta Ka Ooltah Chashmah (TMKOC), Charlie Chaplin, Buster Keaton & Three Stooges", items: scoped.filter((s) => s.seriesKind === "CLASSIC_COMEDY") },
                        { key: "CRIME_ANTHOLOGY", title: "🕵️ Crime & Investigation — Year & Episode-Wise", subtitle: "Crime Patrol & Savdhaan India organized by year season and sequential episode", items: scoped.filter((s) => s.seriesKind === "CRIME_ANTHOLOGY") },
                        { key: "HORROR_ANTHOLOGY", title: "👻 Horror Anthologies (Episode-Wise)", subtitle: "The Zee Horror Show & Aahat from official Zee TV & SET India channels", items: scoped.filter((s) => s.seriesKind === "HORROR_ANTHOLOGY") },
                        { key: "KIDS_SERIES", title: "🧸 Kids Cartoon Series (Episode-Wise)", subtitle: "Moomin 90s, Tom & Jerry Classic & Ben 10 official full episodes & marathons", items: scoped.filter((s) => s.seriesKind === "KIDS_SERIES" || isKidsSeriesShow(s)) },
                        { key: "DRAMA_SERIES", title: "🎬 Acclaimed Dramas & Regional Sagas", subtitle: "TVF Originals, Pakistani Dramas & Official KBS K-Dramas", items: scoped.filter((s) => (!s.seriesKind || s.seriesKind === "DRAMA_SERIES") && !isKidsSeriesShow(s)) },
                        { key: "EARLY_CINEMA_DOC", title: "🎞️ World's First Movies & Early Cinema (1896–1903)", subtitle: "Lumière Brothers, A Trip to the Moon & The Great Train Robbery in exact chronological order", items: scoped.filter((s) => s.seriesKind === "EARLY_CINEMA_DOC") },
                        { key: "DOCUMENTARY_SERIES", title: "🌍 Documentary Series: Civilizations, Inventions & Space", subtitle: "Ancient Civilizations, Inventions That Changed the World, DW, NatGeo & NASA Missions", items: scoped.filter((s) => s.seriesKind === "DOCUMENTARY_SERIES") },
                      ].filter((sh) => sh.items.length > 0)
                    : [
                        {
                          key: "SCOPED",
                          title:
                            cinemaSubTab === "CRIME_SERIES"
                              ? "🕵️ Crime Patrol & Savdhaan India — Year & Episode-Wise Playlists"
                              : cinemaSubTab === "HORROR_SERIES"
                                ? "👻 The Zee Horror Show & Aahat — Episode-Wise Horror"
                                : cinemaSubTab === "PAK_DRAMA"
                                  ? "Pakistani Drama Series"
                                  : "Official Free K-Dramas",
                          subtitle:
                            cinemaSubTab === "CRIME_SERIES"
                              ? "Select any series to browse year-by-year seasons and sequential full episodes."
                              : "Episode-wise playlists ready to resume anytime.",
                          items: scoped,
                        },
                      ];
                return (
                  <div style={{ display: "grid", gap: 28 }}>
                    {shelves.map((shelf) => (
                      <section key={shelf.key} style={{ display: "grid", gap: 12 }}>
                        <div>
                          <h3 style={{ margin: 0, fontSize: 18, fontWeight: 800 }}>{shelf.title}</h3>
                          <p style={{ margin: "3px 0 0", fontSize: 12.5, color: "var(--text-muted)" }}>{shelf.subtitle}</p>
                        </div>
                        <div className="media-grid wide-grid">
                          {shelf.items.map((show) => {
                            const unit = show.seriesKind === "CRIME_ANTHOLOGY" ? (show.seasonCount === 1 ? "Yr" : "Yrs") : "S";
                            return (
                              <div
                                key={show.seriesId}
                                className="media-card"
                                onClick={() => setSelectedSeriesShow(show)}
                              >
                                <div className="thumb-wrap ratio-wide">
                                  <SmartMediaImage
                                    src={show.posterUrl || show.backdropUrl}
                                    alt={show.title}
                                    category={show.category}
                                    aspectClass="WIDESCREEN_16_9"
                                  />
                                  <div className="thumb-vignette" />
                                  <span className="card-micro-badge">
                                    {show.seasonCount}{unit} • {show.episodeCount} EP
                                  </span>
                                </div>
                                <div className="card-body">
                                  <div className="card-title">{show.title}</div>
                                  <div className="card-meta" style={{ display: "flex", alignItems: "center", gap: 5 }}>
                                    <FlagBadge code={show.episodes?.[0]?.countryCode || regionFlagCode(show.regionPillar)} countryName={show.episodes?.[0]?.countryName || regionLabel(show.regionPillar)} size={12} />
                                    <span>{show.category} • {show.language} • Val {Math.round(show.valueScore)}</span>
                                  </div>
                                </div>
                              </div>
                            );
                          })}
                        </div>
                      </section>
                    ))}
                  </div>
                );
              })()
            ) : cinemaSubTab === "DOCUMENTARIES" ? (
              <div style={{ display: "grid", gap: 22 }}>
                {seriesShows.some((s) => s.seriesKind === "DOCUMENTARY_SERIES" || s.seriesKind === "EARLY_CINEMA_DOC") && (
                  <section style={{ display: "grid", gap: 10 }}>
                    <h3 style={{ margin: 0, fontSize: 17, fontWeight: 800 }}>📚 Documentary Series & Early Cinema Milestones</h3>
                    <div className="media-grid wide-grid">
                      {seriesShows
                        .filter((s) => s.seriesKind === "DOCUMENTARY_SERIES" || s.seriesKind === "EARLY_CINEMA_DOC")
                        .map((show) => (
                          <div key={show.seriesId} className="media-card" onClick={() => setSelectedSeriesShow(show)}>
                            <div className="thumb-wrap ratio-wide">
                              <SmartMediaImage src={show.posterUrl || show.backdropUrl} alt={show.title} category="Documentary" aspectClass="WIDESCREEN_16_9" />
                              <div className="thumb-vignette" />
                              <span className="card-micro-badge">{show.episodeCount} Episodes</span>
                            </div>
                            <div className="card-body">
                              <div className="card-title">{show.title}</div>
                              <div className="card-meta">{show.language} • Playlist • ★ {show.ratingScore.toFixed(1)}</div>
                            </div>
                          </div>
                        ))}
                    </div>
                  </section>
                )}
                <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
                  {(["ALL", "SPACE_SCIENCE", "HISTORY_CIVILIZATIONS", "NATURE_WILDLIFE", "WORLD_AFFAIRS", "TECH_CHRONICLES"] as const).map((pillar) => (
                    <button
                      key={pillar}
                      type="button"
                      className={`pill-btn compact ${docPillarFilter === pillar ? "primary" : ""}`}
                      onClick={() => setDocPillarFilter(pillar)}
                    >
                      {pillar === "ALL" ? "All Documentary Pillars" : DOCUMENTARY_PILLAR_LABELS[pillar]}
                    </button>
                  ))}
                </div>
                <div className="media-grid wide-grid">
                  {cinemaItems.slice(0, 96).map((item) => (
                    <div key={item.id} className="media-card" onClick={() => setActivePlayerItem(item)}>
                      {renderUniformThumb(
                        item,
                        DOCUMENTARY_PILLAR_LABELS[getDocumentaryPillar(item)],
                        "WIDESCREEN_16_9"
                      )}
                      <div className="card-body">
                        <div className="card-title">{item.name}</div>
                        <div className="card-meta">
                          {item.releaseYear > 0 ? `${item.releaseYear} • ` : ""}{item.sourceOrigin} • ★ {item.ratingScore.toFixed(1)}
                        </div>
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            ) : cinemaSubTab === "HISTORY" ? (
              <div style={{ display: "grid", gap: 18 }}>
                <div
                  className="glass-panel"
                  style={{ padding: "12px 16px", fontSize: 13, color: "var(--text-muted)", display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 8 }}
                >
                  <span>
                    <strong style={{ color: "var(--text)" }}>Chronological History Cinema Timeline:</strong> Strictly ordered <strong>Oldest → Latest</strong> so you can step through cinema and world history era by era.
                  </span>
                  <span className="badge quality">{cinemaItems.length} Historical Films</span>
                </div>
                <div className="media-grid wide-grid">
                  {cinemaItems.slice(0, 96).map((item, idx) => (
                    <div key={item.id} className="media-card" onClick={() => setActivePlayerItem(item)}>
                      {renderUniformThumb(
                        item,
                        `#${idx + 1} • ${item.releaseYear > 0 ? item.releaseYear : "Classic"}`,
                        "WIDESCREEN_16_9"
                      )}
                      <div className="card-body">
                        <div className="card-title">{item.name}</div>
                        <div className="card-meta">
                          {item.releaseYear > 0 ? `${item.releaseYear} • ` : ""}{item.durationLabel || "Feature"} • {item.language}
                        </div>
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            ) : cinemaSubTab === "RANKINGS" ? (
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
          <Suspense fallback={<PageSkeleton />}>
            <ReviewsHubView
              recentPositiveMovies={recentPositiveMovies}
              allPlayableMovies={allPlayableCinemaMovies}
              radarItems={radarItems}
              criticFeed={criticFeed}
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
          </Suspense>
        )}

        {activeTab === "STUDY" && (
          <Suspense fallback={<PageSkeleton />}>
            <StudyGroupsView
              rooms={mergedStudyRooms}
              selectedRoomId={selectedStudyGroupId || mergedStudyRooms[0]?.id || ""}
              members={studyMembers}
              notes={mergedStudyNotes}
              openCourses={openStudyCourses}
              learningTracks={seriesShows.filter((s) => s.seriesKind === "LEARNING_TRACK")}
              onOpenSeries={setSelectedSeriesShow}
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
          </Suspense>
        )}

        {activeTab === "SPIRITUAL" && (
          <Suspense fallback={<PageSkeleton />}>
            <SpiritualAndYogaView
              catalog={allCatalog}
              seriesShows={seriesShows}
              onPlayItem={(item) => {
                addHabitMinutes(3);
                handleLaunchPlayerItem(item);
              }}
              onOpenSeries={setSelectedSeriesShow}
              onAddToWatchlist={(item) => void handleToggleWatchlist(item)}
            />
          </Suspense>
        )}

        {activeTab === "SHORTS" && (
          <Suspense fallback={<PageSkeleton />}>
            <ShortsFeedView shorts={shortsItems} onOpenPlayer={setActivePlayerItem} />
          </Suspense>
        )}

        {activeTab === "AUDIO_STORIES" && (
          <Suspense fallback={<PageSkeleton />}>
            <AudioAndStoriesHub
              radioStations={radioStations}
              podcasts={podcasts}
              podcastShows={podcastShows}
              followedIds={followedIds}
              activeAudio={activeAudioItem}
              isAudioPlaying={audioIsPlaying}
              audioCurrentSec={audioCurrentSec}
              audioDurationSec={audioDurationSec}
              audioProgress={effectiveAudioProgress}
              offlineAudioMap={offlineAudioMap}
              downloadingAudioMap={downloadingAudioMap}
              sleepPresetMin={audioSleepPresetMin}
              sleepEndOfEpisode={audioSleepEndOfEpisode}
              sleepRemainingSec={audioSleepRemainingSec}
              onSetSleepTimerMinutes={handleSetAudioSleepTimerMinutes}
              onSetSleepTimerEndOfEpisode={handleSetAudioSleepTimerEndOfEpisode}
              onDownloadOfflineEpisode={(show, ep) => void handleDownloadOfflineEpisode(show, ep)}
              onDeleteOfflineEpisode={(id, url) => void handleDeleteOfflineEpisode(id, url)}
              onPlayAudio={handlePlayAudio}
              onPlayAudioWithQueue={handlePlayAudioWithQueue}
              onToggleAudioPlayPause={() => {
                const el = miniAudioRef.current;
                if (!el) return;
                el.volume = 1;
                if (el.paused) el.play().catch(() => {});
                else el.pause();
              }}
              onSeekAudioRelative={(deltaSec) => {
                const el = miniAudioRef.current;
                if (!el) return;
                const dur = Number.isFinite(el.duration) ? el.duration : Infinity;
                el.currentTime = Math.max(0, Math.min(dur, (el.currentTime || 0) + deltaSec));
              }}
              onOpenWatchPlayer={handleLaunchPlayerItem}
              onToggleFollow={handleToggleFollow}
              onPlayPodcastEpisode={handlePlayPodcastEpisode}
              onEnqueueEpisode={handleEnqueueEpisode}
              onShare={handleShareLink}
              selectedPodcastShow={selectedPodcastShow}
              onSelectPodcastShow={setSelectedPodcastShow}
              onRefreshLiveRadio={() => void handleRefreshLiveRadio()}
              liveRadioRefreshing={liveRadioRefreshing}
              initialSubTab={audioInitialSubTab}
            />
          </Suspense>
        )}

        {activeTab === "KIDS" && (
          <Suspense fallback={<PageSkeleton />}>
            <KidsCornerView
              kidsItems={kidsItems}
              kidsSeries={seriesShows.filter((s) => s.seriesKind === "KIDS_SERIES")}
              onOpenSeries={setSelectedSeriesShow}
              prefs={prefs}
              onUnlockAdults={() => {
                setKidsModeLocked(false);
                setActiveTab("HOME");
                showToast("Kids lock unlocked");
              }}
              onPlayItem={setActivePlayerItem}
            />
          </Suspense>
        )}

        {activeTab === "EXPLORE" && (
          <Suspense fallback={<PageSkeleton />}>
            <ExploreAndAiView catalog={visibleCatalog} onPlayItem={setActivePlayerItem} />
          </Suspense>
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
          <Suspense fallback={<PageSkeleton />}>
            <SuperadminCmsConsole
              isSignedIn={Boolean(currentUser)}
              isAdmin={isAdmin}
              signedInEmail={currentUser?.email}
              allCatalog={allCatalog}
              personalStreams={personalStreams}
              prefs={prefs}
              communityReviews={[...cloudReviews, ...localReviews]}
              studyGroups={[...cloudStudyRooms, ...localStudyRooms]}
              announcementBanner={announcementBanner}
              quarantinedIds={quarantinedIds}
              onPlayItem={setActivePlayerItem}
              onBatchImportWorldVaults={async () => {
                await Promise.all([ensureShardLoaded("live"), ensureShardLoaded("cinema"), ensureShardLoaded("series")]);
                return allCatalog.length;
              }}
              onQuarantineBroken={() => {
                const broken = allCatalog.filter(
                  (c) => c.verificationStatus === "UNVERIFIED" || !c.streamUrl.startsWith("http")
                );
                setQuarantinedIds((prev) => {
                  const next = new Set(prev);
                  broken.forEach((b) => next.add(b.id));
                  localStorage.setItem("sauratv_quarantined_ids", JSON.stringify(Array.from(next)));
                  return next;
                });
                return broken.length;
              }}
              onRestoreAllQuarantined={() => {
                const count = quarantinedIds.size;
                setQuarantinedIds(new Set());
                localStorage.setItem("sauratv_quarantined_ids", "[]");
                return count;
              }}
              onUpdateKidsPin={(newPin) => {
                setPrefs((prev) => {
                  const next = { ...prev, kidsPin: newPin };
                  if (currentUser) void savePreferencesCloud(currentUser.uid, next);
                  return next;
                });
              }}
              onUpdateAnnouncement={(text) => {
                setAnnouncementBanner(text);
                try {
                  localStorage.setItem("sauratv_announcement_banner", text);
                } catch {
                  // ignore quota errors
                }
              }}
              onToggleStreamFlag={async (item, patch) => {
                setCmsOverrides((prev) => {
                  const next = { ...prev, [item.id]: { ...prev[item.id], ...patch } };
                  try {
                    localStorage.setItem("sauratv_cms_overrides", JSON.stringify(next));
                  } catch {
                    // ignore
                  }
                  return next;
                });
                if (patch.healthStatus === "QUARANTINED") {
                  setQuarantinedIds((prev) => {
                    const next = new Set(prev);
                    next.add(item.id);
                    localStorage.setItem("sauratv_quarantined_ids", JSON.stringify(Array.from(next)));
                    return next;
                  });
                } else if (patch.healthStatus === "PASS") {
                  setQuarantinedIds((prev) => {
                    const next = new Set(prev);
                    next.delete(item.id);
                    localStorage.setItem("sauratv_quarantined_ids", JSON.stringify(Array.from(next)));
                    return next;
                  });
                }
                if (currentUser && isAdmin && item.isCloudManaged) {
                  await toggleManagedStreamFlagCloud(item.id, patch);
                }
              }}
              onDeleteStream={async (item) => {
                if (item.isPersonal) {
                  setPersonalStreams((prev) => {
                    const next = prev.filter((p) => p.id !== item.id);
                    localStorage.setItem(STORAGE_KEYS.personal, JSON.stringify(next));
                    return next;
                  });
                } else {
                  setQuarantinedIds((prev) => {
                    const next = new Set(prev);
                    next.add(item.id);
                    localStorage.setItem("sauratv_quarantined_ids", JSON.stringify(Array.from(next)));
                    return next;
                  });
                }
                if (currentUser && (item.isPersonal || (isAdmin && item.isCloudManaged))) {
                  await deleteManagedOrPersonalStreamCloud(
                    currentUser.uid,
                    item.id,
                    item.isCloudManaged ? "managed" : "personal"
                  );
                }
              }}
              onDeleteReview={async (review) => {
                setLocalReviews((prev) => prev.filter((r) => r.id !== review.id));
                if (currentUser && isAdmin) {
                  await deleteCommunityReviewAdminCloud(review.streamId, review.userId);
                }
              }}
              onDeleteStudyGroup={async (group) => {
                setLocalStudyRooms((prev) => prev.filter((r) => r.id !== group.id));
                if (currentUser && isAdmin) {
                  await deleteStudyGroupAdminCloud(group.id);
                }
              }}
              onRefreshSportsNews={async () => {
                const feed = await fetchSportsAndNewsFeed(true);
                return `Refreshed ${feed.matches.length} live multi-sport matches & ${feed.headlines.length} breaking headlines.`;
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
          </Suspense>
        )}

        {activeTab === "PROFILE" && (
          <Suspense fallback={<PageSkeleton />}>
            <ProfileView
              profiles={profiles}
              activeProfileId={activeProfile.id}
              prefs={prefs}
              signedInEmail={currentUser?.email}
              stats={{
                streakDays: habitStats.currentStreakDays,
                favoritesCount: favoriteIds.size,
                ratedCount: Object.keys(userRatings).length,
                watchedCount: Object.keys(watchHistory).length,
              }}
              onSwitchProfile={(id) => {
                const target = profiles.find((p) => p.id === id);
                if (!target) return;
                setActiveProfileId(id);
                setKidsModeLocked(target.isKidsProfile);
                if (target.preferredLanguage && target.preferredLanguage !== "All") {
                  setSelectedLangFilter(target.preferredLanguage);
                } else {
                  setSelectedLangFilter("ALL");
                }
                showToast(`Switched to ${target.displayName}`);
              }}
              onSaveProfile={(saved) => {
                setProfiles((prev) => {
                  const exists = prev.some((p) => p.id === saved.id);
                  return exists ? prev.map((p) => (p.id === saved.id ? saved : p)) : [...prev, saved];
                });
                setActiveProfileId(saved.id);
                setKidsModeLocked(saved.isKidsProfile);
                showToast(`Saved profile ${saved.displayName}`);
              }}
              onDeleteProfile={(id) => {
                if (profiles.length <= 1) return;
                const remaining = profiles.filter((p) => p.id !== id);
                setProfiles(remaining);
                if (activeProfileId === id) {
                  setActiveProfileId(remaining[0].id);
                  setKidsModeLocked(remaining[0].isKidsProfile);
                }
                showToast("Profile removed");
              }}
              onUpdatePrefs={(patch) => void handleSavePrefs(patch)}
            />
          </Suspense>
        )}

        {activeTab === "SETTINGS" && (
          <div className="page-container" style={{ maxWidth: 940 }}>
            <h1 style={{ margin: "0 0 18px", fontSize: 26 }}>SauraTV Settings, Themes &amp; Sync</h1>

            <div
              style={{
                background: "var(--surface)",
                border: "1px solid var(--border)",
                borderRadius: 16,
                padding: 20,
                display: "grid",
                gap: 20,
              }}
            >
              <ThemeStudioPanel
                prefs={prefs}
                onUpdatePrefs={(patch) => void handleSavePrefs(patch)}
                compact
              />

              <div style={{ borderTop: "1px solid var(--border)", paddingTop: 14, display: "grid", gap: 14 }}>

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

              <div style={{ borderTop: "1px solid var(--border)", paddingTop: 16, display: "grid", gap: 10 }}>
                <div style={{ fontWeight: 700, fontSize: 15 }}>Privacy, Legal, DMCA &amp; Data Control</div>
                <div style={{ fontSize: 12.5, color: "var(--text-muted)", lineHeight: 1.55 }}>
                  SauraTV indexes only official, publicly available YouTube embeds, public-domain Archive.org cinema,
                  free-to-air broadcasts, Radio Browser stations, public podcast RSS, and press headlines. Zero pirated
                  video files are hosted on SauraTV servers. Verified copyright/removal requests are processed within
                  48 hours.
                </div>
                <div style={{ display: "flex", gap: 10, flexWrap: "wrap" }}>
                  <a
                    href="./privacy.html"
                    target="_blank"
                    rel="noopener noreferrer"
                    className="pill-btn compact"
                    style={{ textDecoration: "none" }}
                  >
                    Privacy Policy &amp; Terms
                  </a>
                  <a
                    href="mailto:prakashsuvedi@gmail.com?subject=SauraTV%20DMCA%20%2F%20Removal%20Request"
                    className="pill-btn compact"
                    style={{ textDecoration: "none" }}
                  >
                    DMCA / Takedown Email
                  </a>
                  <button
                    type="button"
                    className="pill-btn compact"
                    onClick={() => {
                      if (!window.confirm("Clear all locally saved SauraTV history, watchlists, profiles, and theme settings on this browser?")) {
                        return;
                      }
                      Object.values(STORAGE_KEYS).forEach((k) => localStorage.removeItem(k));
                      showToast("Local browser data cleared. Reloading...");
                      window.setTimeout(() => window.location.reload(), 600);
                    }}
                  >
                    Clear Local App Data
                  </button>
                </div>
              </div>
              </div>
            </div>
          </div>
        )}

        <footer
          style={{
            marginTop: 32,
            padding: "18px 24px 28px",
            borderTop: "1px solid var(--border)",
            display: "flex",
            flexWrap: "wrap",
            justifyContent: "space-between",
            alignItems: "center",
            gap: 12,
            fontSize: 12,
            color: "var(--text-muted)",
          }}
        >
          <span>
            <strong style={{ color: "var(--text)" }}>SauraTV</strong> &bull; Free regional &amp; global hub indexing official public broadcasts, embeds, podcasts &amp; RSS feeds.
          </span>
          <div style={{ display: "flex", gap: 14, flexWrap: "wrap" }}>
            <a href="./privacy.html" target="_blank" rel="noopener noreferrer" style={{ color: "var(--accent)", textDecoration: "none" }}>
              Privacy &amp; Terms
            </a>
            <a href="mailto:prakashsuvedi@gmail.com?subject=SauraTV%20DMCA%20%2F%20Removal%20Request" style={{ color: "var(--accent)", textDecoration: "none" }}>
              DMCA / Removal
            </a>
            <a href="./privacy.html#delete" target="_blank" rel="noopener noreferrer" style={{ color: "var(--accent)", textDecoration: "none" }}>
              Delete Data
            </a>
          </div>
        </footer>
      </main>

      {/* Mobile Bottom Nav */}
      <nav className="bottom-nav-mobile" aria-label="Mobile navigation">
        {[
          { id: "HOME" as NavTab, label: "Home", icon: Home },
          { id: "CINEMA" as NavTab, label: "Movies", icon: Film },
          { id: "LIVE_TV" as NavTab, label: "Live TV", icon: Tv },
          { id: "STUDY" as NavTab, label: "Study", icon: GraduationCap },
          { id: "SPIRITUAL" as NavTab, label: "Spiritual", icon: Sparkles },
        ].map((nav) => {
          const Icon = nav.icon;
          const isActive = activeTab === nav.id;
          return (
            <button
              key={nav.id}
              type="button"
              onClick={() => setActiveTab(nav.id)}
              style={{
                background: isActive ? "color-mix(in srgb, var(--primary) 18%, transparent)" : "transparent",
                border: isActive ? "1px solid var(--border-strong)" : "1px solid transparent",
                borderRadius: 12,
                padding: "6px 10px",
                color: isActive ? "var(--accent)" : "var(--text-muted)",
                display: "flex",
                flexDirection: "column",
                alignItems: "center",
                gap: 3,
                fontSize: 11,
                fontWeight: isActive ? 700 : 600,
                cursor: "pointer",
                transition: "all 0.16s ease",
              }}
            >
              <Icon size={18} />
              <span>{nav.label}</span>
            </button>
          );
        })}
      </nav>

      {/* Persistent Sticky Radio / Podcast Mini-Player with Exact Resume, Scrubber, Queue & Speed */}
      <audio
        ref={miniAudioRef}
        onPlay={() => setAudioIsPlaying(true)}
        onPause={() => {
          setAudioIsPlaying(false);
          if (activeAudioItem && miniAudioRef.current) {
            persistAudioProgress(
              activeAudioItem,
              miniAudioRef.current.currentTime,
              miniAudioRef.current.duration || 0,
              false
            );
          }
        }}
        onLoadedMetadata={(e) => {
          const el = e.currentTarget;
          const dur = Number.isFinite(el.duration) ? el.duration : 0;
          setAudioDurationSec(dur);
          if (activeAudioItem && pendingAudioResumeIdRef.current === activeAudioItem.id) {
            pendingAudioResumeIdRef.current = null;
            const saved = effectiveAudioProgress[activeAudioItem.id];
            if (saved && saved.posSec >= 10 && (dur <= 0 || saved.posSec < dur - 15)) {
              el.currentTime = saved.posSec;
              setAudioCurrentSec(saved.posSec);
              showToast(`Resumed at ${formatAudioClock(saved.posSec)}`);
            }
          }
        }}
        onTimeUpdate={(e) => {
          const el = e.currentTarget;
          const cur = el.currentTime || 0;
          const dur = Number.isFinite(el.duration) ? el.duration : 0;
          setAudioCurrentSec(cur);
          if (dur > 0) setAudioDurationSec(dur);
          const now = Date.now();
          if (activeAudioItem && now - lastAudioSaveMsRef.current >= 5000) {
            lastAudioSaveMsRef.current = now;
            persistAudioProgress(activeAudioItem, cur, dur, false);
          }
        }}
        onSeeked={(e) => {
          const el = e.currentTarget;
          if (activeAudioItem) {
            persistAudioProgress(activeAudioItem, el.currentTime || 0, el.duration || 0, false);
          }
        }}
        onEnded={(e) => {
          const el = e.currentTarget;
          setAudioIsPlaying(false);
          el.volume = 1;
          if (activeAudioItem) {
            persistAudioProgress(activeAudioItem, el.duration || el.currentTime || 0, el.duration || 0, true);
          }
          if (audioSleepEndOfEpisode) {
            setAudioSleepEndOfEpisode(false);
            showToast("Sleep timer paused cleanly at end of episode");
            return;
          }
          handleSkipQueue();
        }}
      />
      {activeAudioItem && (
        <div className="mini-player-bar" style={{ flexDirection: "column", alignItems: "stretch", gap: 6, paddingTop: 8 }}>
          {activeAudioItem.sourceType === "PODCAST" && audioDurationSec > 0 && (
            <div style={{ display: "flex", alignItems: "center", gap: 8 }}>
              <span style={{ fontSize: 10.5, color: "var(--text-muted)", fontVariantNumeric: "tabular-nums", minWidth: 38 }}>
                {formatAudioClock(audioCurrentSec)}
              </span>
              <input
                type="range"
                aria-label="Audio playback progress"
                min={0}
                max={Math.max(1, Math.floor(audioDurationSec))}
                value={Math.min(Math.floor(audioCurrentSec), Math.max(1, Math.floor(audioDurationSec)))}
                onChange={(e) => {
                  const target = Number(e.target.value);
                  setAudioCurrentSec(target);
                  if (miniAudioRef.current) {
                    miniAudioRef.current.currentTime = target;
                  }
                }}
                style={{ flex: 1, accentColor: "var(--accent)", height: 4, cursor: "pointer" }}
              />
              <span style={{ fontSize: 10.5, color: "var(--text-muted)", fontVariantNumeric: "tabular-nums", minWidth: 38, textAlign: "right" }}>
                {formatAudioClock(audioDurationSec)}
              </span>
            </div>
          )}
          <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", gap: 10, width: "100%" }}>
            <div style={{ display: "flex", alignItems: "center", gap: 10, minWidth: 0, flex: 1 }}>
              <Volume2 size={18} color="var(--accent)" />
              <div style={{ minWidth: 0 }}>
                <div style={{ fontWeight: 700, fontSize: 13, overflow: "hidden", textOverflow: "ellipsis", whiteSpace: "nowrap" }}>
                  {activeAudioItem.name}
                </div>
                <div style={{ fontSize: 11, color: "var(--text-muted)" }}>
                  {activeAudioItem.sourceType} • {activeAudioItem.language}
                  {audioQueue.length > 0 ? ` • ${audioQueue.length} up next` : ""}
                </div>
              </div>
            </div>
            <div style={{ display: "flex", gap: 6, flexWrap: "wrap", alignItems: "center" }}>
              {audioHistory.length > 0 && (
                <button type="button" className="audio-speed-btn" onClick={handlePrevAudio} title="Previous episode">
                  <SkipBack size={12} />
                </button>
              )}
              <button
                type="button"
                className="audio-speed-btn"
                title={audioIsPlaying ? "Pause" : "Play"}
                onClick={() => {
                  const el = miniAudioRef.current;
                  if (!el) return;
                  if (el.paused) el.play().catch(() => {});
                  else el.pause();
                }}
              >
                {audioIsPlaying ? <Pause size={12} /> : <Play size={12} />}
              </button>
              <button
                type="button"
                className="audio-speed-btn"
                title="Back 15s"
                onClick={() => {
                  if (miniAudioRef.current) {
                    miniAudioRef.current.currentTime = Math.max(0, miniAudioRef.current.currentTime - 15);
                  }
                }}
              >
                <RotateCcw size={12} />
              </button>
              <button
                type="button"
                className="audio-speed-btn"
                title="Forward 30s"
                onClick={() => {
                  if (miniAudioRef.current) {
                    miniAudioRef.current.currentTime += 30;
                  }
                }}
              >
                <RotateCw size={12} />
              </button>
              <button
                type="button"
                className={`audio-speed-btn ${audioSleepRemainingSec !== null || audioSleepEndOfEpisode ? "active" : ""}`}
                title="Cycle sleep timer (15m / 30m / 60m / End of Ep / Off)"
                onClick={() => {
                  if (audioSleepPresetMin === null && !audioSleepEndOfEpisode) {
                    handleSetAudioSleepTimerMinutes(15);
                  } else if (audioSleepPresetMin === 15) {
                    handleSetAudioSleepTimerMinutes(30);
                  } else if (audioSleepPresetMin === 30) {
                    handleSetAudioSleepTimerMinutes(60);
                  } else if (audioSleepPresetMin === 60) {
                    handleSetAudioSleepTimerEndOfEpisode(true);
                  } else {
                    handleSetAudioSleepTimerMinutes(0);
                    handleSetAudioSleepTimerEndOfEpisode(false);
                  }
                }}
              >
                <Moon size={11} />{" "}
                {audioSleepRemainingSec !== null && audioSleepRemainingSec > 0
                  ? formatAudioClock(audioSleepRemainingSec)
                  : audioSleepEndOfEpisode
                  ? "Ep End"
                  : "Sleep"}
              </button>
              <button
                type="button"
                className="audio-speed-btn"
                title="Cycle playback speed"
                onClick={() => {
                  const speeds = [1, 1.25, 1.5, 2];
                  const idx = speeds.indexOf(playbackRate);
                  setPlaybackRate(speeds[(idx + 1) % speeds.length]);
                }}
              >
                {playbackRate}x
              </button>
              {audioQueue.length > 0 && (
                <button type="button" className="audio-speed-btn" onClick={handleSkipQueue} title="Next episode">
                  <SkipForward size={12} />
                </button>
              )}
              <button
                type="button"
                className="pill-btn compact"
                aria-label="Stop Audio"
                onClick={() => {
                  if (miniAudioRef.current) {
                    persistAudioProgress(
                      activeAudioItem,
                      miniAudioRef.current.currentTime,
                      miniAudioRef.current.duration || 0,
                      false
                    );
                    miniAudioRef.current.pause();
                    miniAudioRef.current.volume = 1;
                  }
                  setAudioSleepPresetMin(null);
                  setAudioSleepRemainingSec(null);
                  setAudioSleepEndOfEpisode(false);
                  setActiveAudioItem(null);
                  setAudioIsPlaying(false);
                }}
              >
                <X size={14} />
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Global Command Search Palette (Ctrl+K / /) */}
      <GlobalCommandModal
        open={commandOpen}
        onClose={() => setCommandOpen(false)}
        items={allCatalog}
        series={seriesShows}
        podcasts={podcastShows}
        reviews={criticFeed}
        onPlayItem={(item) => {
          addHabitMinutes(2);
          setActivePlayerItem(item);
        }}
        onOpenSeries={(show) => setSelectedSeriesShow(show)}
        onOpenPodcast={(pod) => {
          setSelectedPodcastShow(pod);
          setAudioInitialSubTab("PODCASTS");
          setActiveTab("AUDIO_STORIES");
        }}
        onSelectMood={handleSelectMood}
      />

      {/* Series Binge Drawer Modal */}
      <SeriesDrawerModal
        show={selectedSeriesShow}
        watchHistory={watchHistory}
        followedIds={followedIds}
        onClose={() => setSelectedSeriesShow(null)}
        onPlayEpisode={(ep) => {
          addHabitMinutes(2);
          setActivePlayerItem(ep);
        }}
        onToggleEpisodeComplete={handleToggleEpisodeComplete}
        onToggleFollow={handleToggleFollow}
        onShare={handleShareLink}
      />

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
          failoverNotice={playerFailoverNotice}
          onClose={() => {
            setPlayerFailoverNotice(null);
            setActivePlayerItem(null);
          }}
          onToggleFavorite={(item) => void handleToggleFavorite(item)}
          onSaveProgress={handleSaveProgress}
          onPlayItem={handleLaunchPlayerItem}
          onRateItem={(item, score) => void handleRateItem(item, score)}
          onReportDeadStream={handleReportDeadStream}
          onAutoFailover={handleAutoFailoverStream}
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
            background: "color-mix(in srgb, var(--surface-elevated) 94%, transparent)",
            backdropFilter: "blur(16px)",
            border: "1px solid var(--accent)",
            borderLeft: "4px solid var(--accent)",
            boxShadow: "var(--shadow-elevated)",
            color: "var(--text)",
            padding: "10px 16px",
            borderRadius: 14,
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
