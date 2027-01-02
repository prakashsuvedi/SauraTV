import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";
import {
  CURATED_NEPALI_RECENT_TOP,
  generateRollingEpg,
  loadCuratedCinemaRankings,
  loadVerifiedCatalog,
  type CatalogItem as ServerCatalogItem,
} from "../server/catalogLoader.js";
import {
  curatedRecentAcclaimedMoviesAndSeries,
  starterOpenEducationAndVaults,
} from "../server/globalRadarAndVaults.js";
import {
  getNepalOfficialFallbackLiveChannels,
  getPakistaniAndKDramaSeriesGroups,
  getSouthIndianHindiDubMovies,
} from "../server/regionalCuratedCatalog.js";
import {
  getCuratedLogicalPlaylists,
  SERIES_KIND_OVERRIDES,
  SERIES_SEASON_LABELS,
} from "../server/curatedPlaylists.js";
import type {
  BreakingHeadlineItem,
  CatalogItem,
  CatalogMeta,
  CatalogSourceStatus,
  CriticReviewFeedItem,
  HomeShard,
  LiveMatchEvent,
  PodcastShow,
  RegionPillar,
  ReleaseRadarItem,
} from "../src/types.js";
import {
  crawlArchiveFreeMovies,
  crawlLiveTvExtras,
  crawlPodcastShows,
  crawlRadioBrowserTop,
  crawlRealCriticReviews,
  crawlStudioYouTubeMovies,
  crawlTvMazeRadar,
} from "./crawlSources.js";
import { crawlAudioStories, type AudioStoryShowSeed } from "./audioStoriesCrawler.js";
import { crawlSportsAndBreakingNews } from "../server/sportsNewsFeed.js";
import {
  cleanDisplayTitle,
  computeValueScore,
  dedupeLiveChannels,
  equalQuotaBlend,
  groupSeriesShows,
  normalizeLanguage,
  REGION_PILLARS,
  resolveRegionPillar,
} from "./valueEngine.js";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const publicDir = path.resolve(__dirname, "../public");
const dataDir = path.join(publicDir, "data");

const BAD_LOGO_RE =
  /lyngsat\.com\/logo\/|images\.icc-cricket\.com|6-4K00Hb1x0|archive\.org\/services\/img\/Charade_1963_restored/i;

const STUDY_RE =
  /\b(mit\s+\d|mit\s+ocw|opencourseware|nptel|iit\b|stanford|harvard|coursera|khan\s+academy|ted-ed|lecture|course|tutorial|syllabus|linear\s+algebra|algorithms?|machine\s+learning|calculus|physics\s+lecture|exam\s+prep|study\s*&\s*open\s*courses|study\s+group|classroom|university\s+lecture|professor)\b/i;

const KIDS_RE =
  /\b(kids?|cartoon|cartoons|toon|animation|animated|nursery|rhymes?|motu|patlu|titoo|lullu|boboiboy|wowkidz|wow\s*kidz|shemarookids|shemaroo\s*kids|dadimaa\s*ki\s*kahaniya|anokhi\s*kahaniyan|akbar\s*birbal|mr\.?\s*bean|peppa|chhota\s*bheem|doraemon|shin\s*chan|shinchan|oggy|ninja\s*hattori|ben\s*10|popeye|betty\s*boop|woody\s*woodpecker|walter\s*lantz|fleischer|golden-age\s*cartoons|tom\s*(?:&|and)\s*jerry|disney\s*junior|nick\s*jr|pogo|cartoon\s*network|cartoonito|disney\s*channel|family\s*animation|bal\s*katha|panchatantra|fairy\s*tale|mighty\s*raju|little\s*krishna|cocomelon)\b/i;

const NIGHT_STORY_RE =
  /\b(night\s*story|bedtime\s*story|sleep\s*story|saigrace|nepali\s*story|audiobook|audio\s*story)\b/i;

const PROMO_OR_SCENE_RE =
  /\b(official\s+trailer|teaser\s+trailer|available\s+on\s+dgo|paid\s+content|dd\s+morning\s+show|kashi\s+tamil\s+sangamam|sidbi\s+msme|sahakarita\s+anthem|atal\s+sankalp|fan\s+meet|comedy\s+scene|best\s+scene|jabardast\s+सीन|कॉमेडी\s+सीन|मजेदार\s+कॉमेडी|सीन\s*\||ares\s+quarterly\s+progress\s+report|\.mxf)\b/i;

const SHORTS_RE = /\b(shorts?|reels?|tiktok|clip|teaser|promo|highlights?)\b/i;

function isStudy(item: CatalogItem): boolean {
  if (item.editorialSlot === "STUDY_FEATURED") return true;
  if (/study|education/i.test(item.category)) return true;
  if (
    /\b(nasa\s+sci\s*files|nasa\s+why\?\s*files|nasa\s+ksnn|nasa\s+eclips|computer\s+chronicles|visual\s+programming\s+languages|desktop\s+video\s+1990|home\s+pcs\s+1990|mac\s+clones|windows\s+95|windows\s+enhancements|easy\s+web\s+cams|midi\s+music|os\s*&\s*browser\s+updates|cd-rom|y2k\s*-\s*year\s+2000)\b/i.test(
      `${item.id} ${item.name} ${item.category} ${item.genresCsv} ${item.sourceOrigin}`
    )
  ) {
    return true;
  }
  return STUDY_RE.test(`${item.name} ${item.category} ${item.genresCsv} ${item.sourceOrigin}`);
}

function isNightStory(item: CatalogItem): boolean {
  if (item.id.startsWith("yt_story_")) return true;
  return NIGHT_STORY_RE.test(`${item.id} ${item.name} ${item.category} ${item.sourceOrigin}`);
}

function isPromoOrScene(item: CatalogItem): boolean {
  if (item.id.startsWith("yt_dd_")) return true;
  return PROMO_OR_SCENE_RE.test(`${item.name} ${item.sourceOrigin}`);
}

function isKids(item: CatalogItem): boolean {
  if (isStudy(item) || isNightStory(item) || item.sourceType === "RADIO_FM" || item.sourceType === "PODCAST") return false;
  if (
    item.id.startsWith("yt_wowkidz_") ||
    item.id.startsWith("yt_shemaroo_kids_") ||
    item.id.startsWith("yt_mrbean_") ||
    item.id.startsWith("arc_walter-lantz") ||
    item.id.startsWith("arc_popeye")
  ) {
    return true;
  }
  if (item.maturityRating === "PG-13" || item.maturityRating === "TV-14") return false;
  return KIDS_RE.test(`${item.id} ${item.name} ${item.category} ${item.genresCsv} ${item.sourceOrigin}`);
}

function isShorts(item: CatalogItem): boolean {
  if (isStudy(item) || item.sourceType === "VOD" || item.sourceType === "LIVE_TV" || item.sourceType === "RADIO_FM" || item.sourceType === "PODCAST") {
    return false;
  }
  if (item.sourceType === "TIKTOK") return true;
  const dur = (item.durationLabel || "").toLowerCase();
  if (/full\s+movie|full\s+feature|feature\s+film/i.test(dur)) return false;
  const isShortDur = /^([0-9]|[1-2]\d)\s*(?:s|sec|m|min)\b/.test(dur) && !dur.includes("h");
  const isMovieWord = /\b(full\s+movie|official\s+movie|feature\s+film|classic\s+cinema)\b/i.test(item.name);
  return (
    SHORTS_RE.test(`${item.name} ${item.genresCsv}`) ||
    (item.sourceType === "YOUTUBE" && !item.seriesId && !isMovieWord && (isShortDur || (/comedy|music|clip|highlights|song/i.test(item.category) && !/\bmovies?\b/i.test(item.genresCsv || ""))))
  );
}

function readPreviousJson<T>(filename: string, fallback: T): T {
  try {
    const p = path.join(dataDir, filename);
    if (!fs.existsSync(p)) return fallback;
    return JSON.parse(fs.readFileSync(p, "utf8")) as T;
  } catch {
    return fallback;
  }
}

function writeShard(filename: string, payload: unknown): number {
  const raw = JSON.stringify(payload);
  fs.writeFileSync(path.join(dataDir, filename), raw);
  return Buffer.byteLength(raw, "utf8");
}

function enrichItem(raw: ServerCatalogItem | CatalogItem): CatalogItem {
  const cast = raw as CatalogItem;
  const logo = (cast.logoUrl || "").trim();
  const cleanLogo = logo && !BAD_LOGO_RE.test(logo) ? logo : "";
  const poster = (cast.posterUrl || "").trim();
  const cleanPoster = poster && !BAD_LOGO_RE.test(poster) ? poster : "";
  const cleanName = cleanDisplayTitle(cast.name || "Untitled");
  const normalizedLang = normalizeLanguage(cast.language, cast.countryCode, cleanName, cast.genresCsv);
  const regionPillar = cast.regionPillar || resolveRegionPillar({
    countryCode: cast.countryCode,
    language: normalizedLang,
    name: cleanName,
    sourceOrigin: cast.sourceOrigin,
  });

  const base: CatalogItem = {
    ...cast,
    name: cleanName,
    logoUrl: cleanLogo,
    posterUrl: cleanPoster || undefined,
    language: normalizedLang,
    regionPillar,
  };
  return {
    ...base,
    valueScore: computeValueScore(base),
  };
}

async function main() {
  fs.mkdirSync(dataDir, { recursive: true });
  const generatedAt = new Date().toISOString();
  const sourceHealth: CatalogSourceStatus[] = [];

  console.log("Running SauraTV automated daily crawler...");
  const prevAudioStories = readPreviousJson<{ shows?: AudioStoryShowSeed[] }>("audioStories.json", {}).shows || [];

  const prevSportsNews = readPreviousJson<{
    matches?: LiveMatchEvent[];
    headlines?: BreakingHeadlineItem[];
  }>("sportsNews.json", {});

  const [
    reviewCrawl,
    ytStudioCrawl,
    archiveCrawl,
    tvMazeCrawl,
    podcastCrawl,
    iptvCrawl,
    radioCrawl,
    audioStoryCrawl,
    sportsNewsCrawl,
  ] = await Promise.all([
    crawlRealCriticReviews(),
    crawlStudioYouTubeMovies(),
    crawlArchiveFreeMovies(),
    crawlTvMazeRadar(),
    crawlPodcastShows(),
    crawlLiveTvExtras(),
    crawlRadioBrowserTop(),
    crawlAudioStories(prevAudioStories),
    crawlSportsAndBreakingNews(),
  ]);

  sourceHealth.push(
    ...reviewCrawl.statuses,
    ...ytStudioCrawl.statuses,
    archiveCrawl.status,
    tvMazeCrawl.status,
    ...podcastCrawl.statuses,
    iptvCrawl.status,
    radioCrawl.status,
    {
      source: "AudioStories:RSS",
      ok: audioStoryCrawl.shows.length >= 20,
      count: audioStoryCrawl.shows.reduce((acc, s) => acc + s.episodes.length, 0),
      note: `${audioStoryCrawl.shows.length} shows (${audioStoryCrawl.healthyCount} live, ${audioStoryCrawl.failedFeeds.length} cached/skipped)`,
    },
    ...sportsNewsCrawl.statuses
  );

  // Resilient carry-forward if any upstream feed was temporarily unreachable during build
  const prevReviews = readPreviousJson<{ items?: CriticReviewFeedItem[] }>("reviews.json", {}).items || [];
  const prevPodcasts = readPreviousJson<{ shows?: PodcastShow[] }>("podcasts.json", {}).shows || [];

  const finalReviews: CriticReviewFeedItem[] =
    reviewCrawl.items.length >= 8
      ? reviewCrawl.items
      : [...reviewCrawl.items, ...prevReviews.filter((p) => !reviewCrawl.items.some((n) => n.url === p.url))].slice(0, 65);

  const finalPodcastShows: PodcastShow[] =
    podcastCrawl.shows.length >= 10
      ? podcastCrawl.shows
      : [...podcastCrawl.shows, ...prevPodcasts.filter((p) => !podcastCrawl.shows.some((n) => n.feedUrl === p.feedUrl))].slice(0, 44);

  const finalAudioStoryShows: AudioStoryShowSeed[] =
    audioStoryCrawl.shows.length >= 15 ? audioStoryCrawl.shows : prevAudioStories;

  const finalSportsMatches: LiveMatchEvent[] =
    sportsNewsCrawl.matches.length >= 4 ? sportsNewsCrawl.matches : prevSportsNews.matches || [];
  const finalBreakingHeadlines: BreakingHeadlineItem[] =
    sportsNewsCrawl.headlines.length >= 6 ? sportsNewsCrawl.headlines : prevSportsNews.headlines || [];

  // Merge verified local base + open edu vaults + live crawled items
  const localBase = loadVerifiedCatalog();
  const vaults = starterOpenEducationAndVaults();
  const mergedMap = new Map<string, CatalogItem>();

  for (const item of localBase) {
    const e = enrichItem(item);
    mergedMap.set(e.id, e);
  }
  for (const v of vaults) {
    const e = enrichItem(v);
    mergedMap.set(e.id, e);
  }
  const nepalOfficialLive = getNepalOfficialFallbackLiveChannels();
  const southHindiDubs = getSouthIndianHindiDubMovies();
  const dramaSeriesBundle = getPakistaniAndKDramaSeriesGroups();
  const logicalPlaylists = getCuratedLogicalPlaylists();
  for (const item of [...nepalOfficialLive, ...southHindiDubs, ...dramaSeriesBundle.episodes, ...logicalPlaylists]) {
    const e = enrichItem(item);
    mergedMap.set(e.id, e);
  }
  for (const item of [...ytStudioCrawl.items, ...archiveCrawl.items, ...iptvCrawl.items, ...radioCrawl.items]) {
    const e = enrichItem(item);
    if (!mergedMap.has(e.id)) mergedMap.set(e.id, e);
  }

  const BANNED_RE = /\b(child\s+molester|pedophil|incest|bestiality|snuff|porn|xxx|erotic)\b/i;
  const allItems = Array.from(mergedMap.values()).filter(
    (i) => i.id !== "ia_CHILD" && !BANNED_RE.test(`${i.id} ${i.name} ${i.description || ""}`)
  );

  // 0. LIVE HEALTH GATE: purge dead/no-CORS HLS streams and embed-blocked YouTube videos automatically
  async function runPool<T, R>(list: T[], limit: number, fn: (item: T) => Promise<R>): Promise<R[]> {
    const out = new Array<R>(list.length);
    let cursor = 0;
    async function worker() {
      while (cursor < list.length) {
        const idx = cursor++;
        out[idx] = await fn(list[idx]);
      }
    }
    await Promise.all(Array.from({ length: Math.min(limit, list.length) }, worker));
    return out;
  }

  const uniqueYtUrls = Array.from(
    new Set(allItems.filter((i) => i.sourceType === "YOUTUBE").map((i) => i.streamUrl))
  );
  const ytBadUrls = new Set<string>();
  await runPool(uniqueYtUrls, 20, async (url) => {
    try {
      const r = await fetch(
        `https://www.youtube.com/oembed?format=json&url=${encodeURIComponent(url)}`,
        { signal: AbortSignal.timeout(4000) }
      );
      if (!r.ok) ytBadUrls.add(url);
    } catch {
      // Transient timeout — keep item rather than false-dropping
    }
  });

  // 1. LIVE TV (strictly deduplicated + live CORS health-gated + equal-quota blended)
  const rawLive = allItems.filter((i) => i.sourceType === "LIVE_TV");
  const dedupedLiveRaw = dedupeLiveChannels(rawLive);
  const deadLiveIds = new Set<string>();
  await runPool(
    dedupedLiveRaw.filter((c) => c.streamUrl.includes(".m3u8")),
    28,
    async (ch) => {
      try {
        const r = await fetch(ch.streamUrl, {
          headers: { "User-Agent": "Mozilla/5.0", Origin: "https://prakashsuvedi.github.io" },
          signal: AbortSignal.timeout(4000),
        });
        const acao = r.headers.get("access-control-allow-origin") || "";
        const body = r.ok ? await r.text() : "";
        if (!r.ok || !acao || !body.includes("#EXTM3U")) {
          deadLiveIds.add(ch.id);
        }
      } catch {
        deadLiveIds.add(ch.id);
      }
    }
  );
  sourceHealth.push({
    source: "HealthGate:HLS+YT",
    ok: true,
    count: dedupedLiveRaw.length - deadLiveIds.size + (uniqueYtUrls.length - ytBadUrls.size),
    note: `Pruned ${deadLiveIds.size} dead/no-CORS HLS, ${ytBadUrls.size} dead/embed-blocked YT`,
  });

  const healthyItems = allItems.filter(
    (i) => !deadLiveIds.has(i.id) && !(i.sourceType === "YOUTUBE" && ytBadUrls.has(i.streamUrl))
  );

  const dedupedLive = dedupedLiveRaw
    .filter((c) => !deadLiveIds.has(c.id))
    .map((c) => ({
      ...c,
      valueScore: computeValueScore(c),
    }));
  const liveBlended = equalQuotaBlend(
    dedupedLive,
    (c) => c.regionPillar || "GLOBAL",
    (c) => c.valueScore || 0,
    920
  );

  // 2. STUDY (strictly isolated)
  const studyItems = healthyItems
    .filter((i) => isStudy(i))
    .sort((a, b) => (b.valueScore || 0) - (a.valueScore || 0));

  // 3. SHORTS (strictly isolated)
  const shortsItems = equalQuotaBlend(
    healthyItems.filter((i) => isShorts(i)),
    (c) => c.regionPillar || "GLOBAL",
    (c) => c.valueScore || 0,
    80
  );

  // 4. CINEMA & SERIES (zero teaching/kids/stories/promos/shorts/live/audio leakage!)
  const cinemaPool = healthyItems.filter(
    (i) =>
      (i.sourceType === "VOD" || i.sourceType === "YOUTUBE") &&
      !isStudy(i) &&
      !isKids(i) &&
      !isNightStory(i) &&
      !isShorts(i) &&
      !isPromoOrScene(i)
  );
  const cinemaBlended = equalQuotaBlend(
    cinemaPool,
    (c) => c.regionPillar || "GLOBAL",
    (c) => c.valueScore || 0,
    460
  );

  // 5. SERIES SHOW GROUPS (grouped by show + devotional epics + year-wise crime + documentary playlists!)
  const seriesEpisodesPool = cinemaPool.filter(
    (i) =>
      Boolean(i.seriesId) ||
      /\b(season\s*\d|s\d+\s*e\d+|episode\s*\d|ep\.?\s*\d+|web\s*series|classic\s+tv)\b/i.test(
        `${i.name} ${i.category} ${i.genresCsv}`
      )
  );
  const seriesGroups = groupSeriesShows(seriesEpisodesPool.filter((e) => Boolean(e.seriesId)), {
    seasonLabelsMap: SERIES_SEASON_LABELS,
    kindOverrides: SERIES_KIND_OVERRIDES,
  });
  const seriesBlended = equalQuotaBlend(
    seriesGroups,
    (s) => s.regionPillar,
    (s) => s.valueScore,
    80
  );

  // 6. KIDS (strict G/PG kid-safe)
  const kidsItems = equalQuotaBlend(
    allItems.filter((i) => isKids(i)),
    (c) => c.regionPillar || "GLOBAL",
    (c) => c.valueScore || 0,
    80
  );

  // 7. RADIO FM (prefer fresh Radio Browser top-voted + verified base, deduplicated)
  const radioMap = new Map<string, CatalogItem>();
  for (const r of allItems.filter((i) => i.sourceType === "RADIO_FM")) {
    const key = r.name.toLowerCase().replace(/[^a-z0-9]/g, "");
    const existing = radioMap.get(key);
    if (!existing || (r.valueScore || 0) > (existing.valueScore || 0)) {
      radioMap.set(key, r);
    }
  }
  const radioBlended = equalQuotaBlend(
    Array.from(radioMap.values()),
    (c) => c.regionPillar || "GLOBAL",
    (c) => c.valueScore || 0,
    160
  );

  // 8. RELEASE RADAR (TVmaze live premieres + curated acclaimed global/regional titles)
  const curatedRadar: ReleaseRadarItem[] = curatedRecentAcclaimedMoviesAndSeries().map((r) => {
    const region = resolveRegionPillar({ language: r.language, name: r.title });
    return {
      ...r,
      regionPillar: region,
      valueScore: Math.round((r.positiveConsensusPct * 0.8 + 16) * 10) / 10,
    };
  });
  const seenRadar = new Set<string>();
  const radarCombined: ReleaseRadarItem[] = [];
  for (const r of [...tvMazeCrawl.items, ...curatedRadar]) {
    const k = r.title.toLowerCase();
    if (seenRadar.has(k)) continue;
    seenRadar.add(k);
    radarCombined.push(r);
  }
  const radarBlended = equalQuotaBlend(
    radarCombined,
    (r) => r.regionPillar || "GLOBAL",
    (r) => r.valueScore || r.positiveConsensusPct,
    36
  );

  // Match real critic reviews to playable titles inside SauraTV when titles overlap
  const playableLookup = cinemaBlended.map((c) => ({
    id: c.id,
    key: c.name.toLowerCase().replace(/[^a-z0-9]+/g, " ").trim(),
  }));
  const enrichedReviews: CriticReviewFeedItem[] = finalReviews.map((rev) => {
    const revTitle = rev.title.toLowerCase();
    const hit = playableLookup.find((p) => p.key.length >= 6 && revTitle.includes(p.key));
    return hit ? { ...rev, matchedStreamId: hit.id } : rev;
  });

  // Balanced Podcasts
  const balancedPodcasts = equalQuotaBlend(
    finalPodcastShows,
    (p) => p.regionPillar,
    (p) => p.valueScore,
    48
  );

  // Balanced Reviews
  const balancedReviews = equalQuotaBlend(
    enrichedReviews,
    (r) => r.regionPillar,
    (r) => Date.parse(r.publishedAtIso) + (r.sentiment === "POSITIVE" ? 43_200_000 : 0),
    65
  );

  // Fresh Drops (automatically extracted from last 14 days studio uploads, latest items)
  const freshDrops = equalQuotaBlend(
    cinemaBlended.filter((c) => c.isFreshDrop || c.releaseYear >= new Date().getUTCFullYear() - 1),
    (c) => c.regionPillar || "GLOBAL",
    (c) => c.valueScore || 0,
    20
  );

  // Automatic Hero Spotlight (2 Nepal, 2 India, 2 West, 2 Global highest-value items with valid artwork!)
  const heroCandidates = [...cinemaBlended, ...liveBlended.slice(0, 60)].filter(
    (c) => Boolean(c.posterUrl || c.logoUrl) && !isStudy(c) && !isShorts(c)
  );
  const hero = equalQuotaBlend(
    heroCandidates,
    (c) => c.regionPillar || "GLOBAL",
    (c) => c.valueScore || 0,
    8
  );

  // Rolling EPG for top 140 balanced live channels
  const epg = generateRollingEpg(liveBlended.slice(0, 140));

  // Stats for meta.json
  const catalogForStats = [...liveBlended, ...cinemaBlended, ...radioBlended, ...studyItems, ...kidsItems];
  const byRegion: Record<RegionPillar, number> = { NEPAL: 0, INDIA: 0, WEST: 0, GLOBAL: 0 };
  const byLanguage: Record<string, number> = {};
  let minScore = 100;
  let maxScore = 0;
  let sumScore = 0;
  const bucketSet = new Set<number>();
  for (const item of catalogForStats) {
    const p = item.regionPillar || "GLOBAL";
    byRegion[p] = (byRegion[p] || 0) + 1;
    byLanguage[item.language] = (byLanguage[item.language] || 0) + 1;
    const vs = item.valueScore || 0;
    if (vs < minScore) minScore = vs;
    if (vs > maxScore) maxScore = vs;
    sumScore += vs;
    bucketSet.add(Math.round(vs));
  }

  const totalPodcastEpisodes = balancedPodcasts.reduce((acc, s) => acc + s.episodes.length, 0);

  const meta: CatalogMeta = {
    generatedAt,
    counts: {
      live: liveBlended.length,
      cinema: cinemaBlended.length,
      seriesShows: seriesBlended.length,
      seriesEpisodes: seriesBlended.reduce((acc, s) => acc + s.episodeCount, 0),
      podcastsShows: balancedPodcasts.length,
      podcastEpisodes: totalPodcastEpisodes,
      radio: radioBlended.length,
      reviews: balancedReviews.length,
      radar: radarBlended.length,
      study: studyItems.length,
      shorts: shortsItems.length,
      kids: kidsItems.length,
      freshDrops: freshDrops.length,
    },
    byRegion,
    byLanguage,
    scoreStats: {
      min: Math.round(minScore * 10) / 10,
      max: Math.round(maxScore * 10) / 10,
      avg: catalogForStats.length > 0 ? Math.round((sumScore / catalogForStats.length) * 10) / 10 : 0,
      uniqueBuckets: bucketSet.size,
    },
    sourceHealth,
  };

  // Automatic Homepage Composer — regenerated on every crawl!
  const home: HomeShard = {
    generatedAt,
    hero,
    freshDrops,
    acclaimedMovies: cinemaBlended.slice(0, 24),
    topSeries: seriesBlended.slice(0, 16).map((s) => ({ ...s, episodes: s.episodes.slice(0, 1) })),
    liveBroadcasts: liveBlended.slice(0, 24),
    topPodcasts: balancedPodcasts.slice(0, 16),
    topRadio: radioBlended.slice(0, 20),
    topReviews: balancedReviews.slice(0, 16),
    radar: radarBlended.slice(0, 20),
    studyPicks: studyItems.slice(0, 12),
    kidsPicks: kidsItems.slice(0, 16),
  };

  const rankings = loadCuratedCinemaRankings();

  const sizes: Record<string, number> = {
    "meta.json": writeShard("meta.json", meta),
    "home.json": writeShard("home.json", home),
    "live.json": writeShard("live.json", { generatedAt, items: liveBlended, epg }),
    "cinema.json": writeShard("cinema.json", {
      generatedAt,
      items: cinemaBlended,
      rankings,
      nepaliRecentTop: CURATED_NEPALI_RECENT_TOP,
    }),
    "series.json": writeShard("series.json", { generatedAt, shows: seriesBlended }),
    "podcasts.json": writeShard("podcasts.json", { generatedAt, shows: balancedPodcasts }),
    "radio.json": writeShard("radio.json", { generatedAt, items: radioBlended }),
    "reviews.json": writeShard("reviews.json", { generatedAt, items: balancedReviews }),
    "radar.json": writeShard("radar.json", { generatedAt, items: radarBlended }),
    "study.json": writeShard("study.json", { generatedAt, items: studyItems }),
    "shorts.json": writeShard("shorts.json", { generatedAt, items: shortsItems }),
    "kids.json": writeShard("kids.json", { generatedAt, items: kidsItems }),
    "audioStories.json": writeShard("audioStories.json", { generatedAt, shows: finalAudioStoryShows }),
    "sportsNews.json": writeShard("sportsNews.json", {
      generatedAt,
      matches: finalSportsMatches,
      headlines: finalBreakingHeadlines,
    }),
  };

  // Keep a slim legacy static-catalog.json pointing to the freshest balanced top items for Studio import fallback
  const slimLegacy = {
    generatedAt,
    items: [...hero, ...liveBlended.slice(0, 120), ...cinemaBlended.slice(0, 120), ...studyItems.slice(0, 20)],
    freeVaults: vaults.map(enrichItem),
    rankings,
    nepaliRecentTop: CURATED_NEPALI_RECENT_TOP,
    radar: radarBlended,
    epg: epg.slice(0, 120),
  };
  fs.writeFileSync(path.join(publicDir, "static-catalog.json"), JSON.stringify(slimLegacy));

  console.log("SauraTV Shards Generated Successfully:");
  console.log("  Counts:", JSON.stringify(meta.counts));
  console.log("  Regions:", JSON.stringify(REGION_PILLARS.map((p) => `${p}:${meta.byRegion[p]}`)));
  console.log("  Value Score Spread:", JSON.stringify(meta.scoreStats));
  console.log(
    "  Home Boot Payload:",
    `${Math.round((sizes["meta.json"] + sizes["home.json"]) / 1024)} KB`
  );
  const okCount = sourceHealth.filter((s) => s.ok).length;
  console.log(`  Live Sources Healthy: ${okCount}/${sourceHealth.length}`);
  for (const s of sourceHealth.filter((x) => !x.ok)) {
    console.log(`    [WARN] ${s.source}: ${s.note || "empty"}`);
  }
}

main().catch((err) => {
  console.error("Crawler export failed:", err);
  process.exit(1);
});
