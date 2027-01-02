export type ContentSourceType =
  | "LIVE_TV"
  | "YOUTUBE"
  | "VOD"
  | "TIKTOK"
  | "RADIO_FM"
  | "PODCAST";

export type MaturityRating = "G" | "PG" | "PG-13" | "TV-14";

export type SauraThemePalette =
  | "BROADCAST_DARK"
  | "VIBRANT_NEON"
  | "CLEAN_MINIMALIST"
  | "EMERALD_CINEMA"
  | "ROYAL_AMETHYST"
  | "SUNSET_AMBER"
  | "SOLARIZED_PAPER";

export type NavTab =
  | "HOME"
  | "LIVE_TV"
  | "SPORTS_NEWS"
  | "GUIDE"
  | "CINEMA"
  | "REVIEWS"
  | "STUDY"
  | "SHORTS"
  | "AUDIO_STORIES"
  | "KIDS"
  | "EXPLORE"
  | "WATCHLIST"
  | "PROFILE"
  | "STUDIO"
  | "SETTINGS"
  | "SPIRITUAL";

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
  publishedAtIso?: string;
  regionPillar?: RegionPillar;
  valueScore?: number;
  downloadsCount?: number;
  latencyMs?: number;
  isFreshDrop?: boolean;
}

export type RegionPillar = "NEPAL" | "INDIA" | "WEST" | "GLOBAL";
export type SortMode =
  | "VALUE_DESC"
  | "NEWEST"
  | "OLDEST"
  | "RATING"
  | "POPULAR"
  | "TITLE_ASC"
  | "TITLE_DESC";
export type RegionFilterMode = "BALANCED_QUOTA" | RegionPillar;

export interface CriticReviewFeedItem {
  id: string;
  sourceName: string;
  sourceKind: "CRITIC" | "REGIONAL_PRESS" | "REDDIT" | "ARCHIVE_USER";
  title: string;
  summary: string;
  url: string;
  publishedAtIso: string;
  language: string;
  regionPillar: RegionPillar;
  sentiment: "POSITIVE" | "MIXED" | "DISCUSSION";
  starRating?: number;
  imageUrl?: string;
  matchedStreamId?: string;
  upvotes?: number;
}

export type SeriesKind =
  | "DEVOTIONAL_EPIC"
  | "CRIME_ANTHOLOGY"
  | "HORROR_ANTHOLOGY"
  | "KIDS_SERIES"
  | "DRAMA_SERIES"
  | "DOCUMENTARY_SERIES"
  | "EARLY_CINEMA_DOC"
  | "LEARNING_TRACK"
  | "CLASSIC_COMEDY";

export interface SeriesShowGroup {
  seriesId: string;
  title: string;
  posterUrl: string;
  backdropUrl?: string;
  language: string;
  regionPillar: RegionPillar;
  category: string;
  genresCsv: string;
  ratingScore: number;
  valueScore: number;
  releaseYear: number;
  episodeCount: number;
  seasonCount: number;
  description: string;
  seriesKind?: SeriesKind;
  seasonLabels?: Record<string, string>;
  episodes: CatalogItem[];
}

export interface PodcastEpisode {
  id: string;
  title: string;
  audioUrl: string;
  publishedAtIso: string;
  durationLabel: string;
  description: string;
  isNew: boolean;
}

export interface PodcastShow {
  id: string;
  title: string;
  author: string;
  category: string;
  language: string;
  regionPillar: RegionPillar;
  countryCode: string;
  artworkUrl: string;
  feedUrl: string;
  description: string;
  valueScore: number;
  latestEpisodeAtIso: string;
  episodes: PodcastEpisode[];
}

export interface CatalogSourceStatus {
  source: string;
  ok: boolean;
  count: number;
  note?: string;
}

export interface CatalogMeta {
  generatedAt: string;
  counts: {
    live: number;
    cinema: number;
    seriesShows: number;
    seriesEpisodes: number;
    podcastsShows: number;
    podcastEpisodes: number;
    radio: number;
    reviews: number;
    radar: number;
    study: number;
    shorts: number;
    kids: number;
    freshDrops: number;
  };
  byRegion: Record<RegionPillar, number>;
  byLanguage: Record<string, number>;
  scoreStats: {
    min: number;
    max: number;
    avg: number;
    uniqueBuckets: number;
  };
  sourceHealth: CatalogSourceStatus[];
}

export interface HomeShard {
  generatedAt: string;
  hero: CatalogItem[];
  freshDrops: CatalogItem[];
  acclaimedMovies: CatalogItem[];
  topSeries: SeriesShowGroup[];
  liveBroadcasts: CatalogItem[];
  topPodcasts: PodcastShow[];
  topRadio: CatalogItem[];
  topReviews: CriticReviewFeedItem[];
  radar: ReleaseRadarItem[];
  studyPicks: CatalogItem[];
  kidsPicks: CatalogItem[];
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
  regionPillar?: RegionPillar;
  valueScore?: number;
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
  customPrimaryHex?: string;
  customAccentHex?: string;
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

export interface ViewerProfile {
  id: string;
  displayName: string;
  handle: string;
  bio: string;
  avatarEmoji: string;
  avatarColor: string;
  homeCountryCode: string;
  homeCountryName: string;
  preferredLanguage: string;
  favoriteGenres: string[];
  isKidsProfile: boolean;
  createdAtMs: number;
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

export type SportKind =
  | "CRICKET"
  | "FOOTBALL"
  | "BASKETBALL"
  | "AMERICAN_FOOTBALL"
  | "HOCKEY"
  | "BASEBALL"
  | "MOTORSPORT"
  | "TENNIS";
export type MatchStatusState = "LIVE" | "UPCOMING" | "FINAL";

export interface LiveMatchEvent {
  id: string;
  sport: SportKind;
  league: string;
  title: string;
  homeTeam: string;
  awayTeam: string;
  homeScore: string;
  awayScore: string;
  homeAbbr: string;
  awayAbbr: string;
  statusState: MatchStatusState;
  statusDetail: string;
  startTimeIso: string;
  regionPillar: RegionPillar;
  venue?: string;
  sourceName: string;
  recommendedChannelQuery: string;
}

export interface BreakingHeadlineItem {
  id: string;
  title: string;
  summary: string;
  sourceName: string;
  url: string;
  publishedAtIso: string;
  regionPillar: RegionPillar;
  categoryTag: string;
  imageUrl?: string;
  recommendedChannelQuery: string;
}

export interface SportsNewsShard {
  generatedAt: string;
  matches: LiveMatchEvent[];
  headlines: BreakingHeadlineItem[];
}

export interface AiMoodPick {
  streamId: string;
  whyItFits: string;
}

export interface EpisodeRecapData {
  itemId: string;
  title: string;
  sourceMode: "gemini" | "catalog-recap";
  spoilerSafeSummary: string;
  keyHighlights: string[];
  resumeContextNote: string;
  generatedAtIso: string;
}

