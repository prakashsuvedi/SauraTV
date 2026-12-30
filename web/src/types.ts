export type ContentSourceType =
  | "LIVE_TV"
  | "YOUTUBE"
  | "VOD"
  | "TIKTOK"
  | "RADIO_FM"
  | "PODCAST";

export type MaturityRating = "G" | "PG" | "PG-13" | "TV-14";

export type SauraThemePalette = "BROADCAST_DARK" | "VIBRANT_NEON" | "CLEAN_MINIMALIST";

export type NavTab =
  | "HOME"
  | "LIVE_TV"
  | "GUIDE"
  | "CINEMA"
  | "REVIEWS"
  | "STUDY"
  | "SHORTS"
  | "AUDIO_STORIES"
  | "KIDS"
  | "EXPLORE"
  | "WATCHLIST"
  | "STUDIO"
  | "SETTINGS";

export type MediaAspectClass =
  | "POSTER_2_3"
  | "WIDESCREEN_16_9"
  | "SQUARE_1_1"
  | "VERTICAL_9_16";

export type VerdictTag =
  | "MUST_WATCH"
  | "HIDDEN_GEM"
  | "SOLID_WATCH"
  | "MIXED"
  | "SKIP";

export type FocusPhase = "FOCUS" | "BREAK" | "PAUSED";

export interface CatalogItem {
  id: string;
  name: string;
  countryCode: string;
  countryName: string;
  flagEmoji: string;
  category: string;
  streamUrl: string;
  backupStreamUrl?: string;
  lyngsatPageUrl?: string;
  logoUrl: string;
  language: string;
  audioLanguages: string;
  maturityRating: MaturityRating;
  isFeatured: boolean;
  sourceOrigin: string;
  sourceType: ContentSourceType;
  durationLabel: string;
  creatorHandle: string;
  description: string;
  qualityLabel: string;
  ratingScore: number;
  releaseYear: number;
  genresCsv: string;
  hasCaptions: boolean;
  probeSummary: string;
  seriesId?: string;
  seriesTitle?: string;
  seasonNumber?: number;
  episodeNumber?: number;
  reviewCount: number;
  curatedRank: number;
  acclaimBadge: string;
  xmltvChannelId?: string;
  verificationStatus: "VERIFIED" | "UNVERIFIED";
  isCloudManaged?: boolean;
  isPersonal?: boolean;
  published?: boolean;
  criticPositivePct?: number;
  mediaAspectClass?: MediaAspectClass;
  posterUrl?: string;
  backdropUrl?: string;
  availabilityMode?: "PLAYABLE_FREE" | "RADAR_EXTERNAL" | "TRAILER_ONLY";
  watchProvidersCsv?: string;
  editorialSlot?: "NONE" | "HERO" | "RECENT_POSITIVE" | "RELEASE_RADAR" | "STUDY_FEATURED";
  healthStatus?: "PASS" | "UNCHECKED" | "QUARANTINED";
  releaseDateIso?: string;
}

export interface ReleaseRadarItem {
  id: string;
  title: string;
  mediaKind: "MOVIE" | "SERIES";
  platformTag: string;
  releaseDateIso: string;
  countdownLabel: string;
  genresCsv: string;
  language: string;
  positiveConsensusPct: number;
  ratingLabel: string;
  synopsis: string;
  posterUrl: string;
  trailerSearchUrl: string;
  watchProviderUrl: string;
  playableStreamId?: string;
  isPlayableInApp: boolean;
}

export interface MediaReviewAggregate {
  streamId: string;
  streamTitle: string;
  avgRating: number;
  totalReviews: number;
  positivePct: number;
}

export interface MediaReviewEntry {
  id: string;
  userId: string;
  authorName: string;
  streamId: string;
  streamTitle: string;
  posterUrl?: string;
  starRating: number;
  headline: string;
  reviewText: string;
  containsSpoilers: boolean;
  verdictTag: VerdictTag;
  watchedDateIso: string;
  helpfulCount: number;
  updatedAtMs?: number;
}

export interface StudyGroupRoom {
  id: string;
  hostUid: string;
  hostName: string;
  title: string;
  subjectArea: string;
  description?: string;
  visibility: "PUBLIC" | "INVITE";
  inviteCode?: string;
  activeStreamId?: string;
  activeStreamTitle?: string;
  playlistStreamIds: string[];
  focusPhase: FocusPhase;
  focusDurationMin: number;
  breakDurationMin: number;
  phaseStartedAtMs: number;
  phaseEndsAtMs: number;
  memberCount: number;
}

export interface StudyGroupMember {
  userId: string;
  displayName: string;
  goalText: string;
  goalCompleted: boolean;
  streakDays: number;
  studyMinutes: number;
  roomVisibility: "PUBLIC" | "INVITE";
  joinedAtMs: number;
}

export interface StudyGroupNote {
  id: string;
  userId: string;
  authorName: string;
  streamId?: string;
  timestampLabel: string;
  noteText: string;
  roomVisibility: "PUBLIC" | "INVITE";
  createdAtMs?: number;
}

export interface DailyHabitStats {
  currentStreakDays: number;
  longestStreakDays: number;
  lastActiveDateIso: string;
  streakFreezeAvailable: boolean;
  dailyActiveMinutes: number;
}

export interface CuratedMovieRanking {
  id: string;
  title: string;
  year: number;
  genres: string[];
  primaryGenre: string;
  languageBucket: string;
  bestRank: number;
  imdbRating: number;
  hindiDubAvailable: boolean;
  ottPlatforms: string[];
  synopsis: string;
  similarTitles: string[];
}

export interface EpgProgram {
  id: string;
  channelId: string;
  title: string;
  category: string;
  description: string;
  startTimeMillis: number;
  endTimeMillis: number;
}

export interface WatchHistoryEntry {
  streamId: string;
  title: string;
  sourceType: ContentSourceType;
  thumbnailUrl: string;
  category: string;
  durationLabel: string;
  positionMs: number;
  durationMs: number;
  completed: boolean;
  seriesId?: string;
  seasonNumber?: number;
  episodeNumber?: number;
  watchedAtMs: number;
}

export interface WatchlistCollection {
  id: string;
  name: string;
  description: string;
  streamIds: string[];
}

export interface UserRating {
  streamId: string;
  rating: number;
  reviewNote: string;
}

export interface UserPreferences {
  themePalette: SauraThemePalette;
  preferredAudioLanguage: string;
  maxAllowedRating: MaturityRating;
  parentalLockEnabled: boolean;
  kidsPin: string;
  lowLatencyEnabled: boolean;
  verifiedOnly: boolean;
  dataSaverEnabled: boolean;
  hdOnlyVodFilter: boolean;
  preferredGenres: string[];
}

export type StoryLanguage = "HINDI" | "ENGLISH" | "NEPALI";
export type StoryAudience = "KIDS" | "GENERAL" | "DAILY_NIGHT";

export interface StoryEntry {
  id: string;
  title: string;
  subtitle: string;
  language: StoryLanguage;
  audience: StoryAudience;
  readMinutes: number;
  moodTag: string;
  moral: string;
  authorNote: string;
  isFeaturedNight?: boolean;
  paragraphs: string[];
}

export interface ReminderItem {
  programId: string;
  channelId: string;
  channelName: string;
  programTitle: string;
  startTimeMillis: number;
}
