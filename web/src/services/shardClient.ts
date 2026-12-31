import type {
  CatalogItem,
  CatalogMeta,
  CriticReviewFeedItem,
  CuratedMovieRanking,
  EpgProgram,
  HomeShard,
  PodcastShow,
  RegionFilterMode,
  RegionPillar,
  ReleaseRadarItem,
  SeriesShowGroup,
  SortMode,
} from "../types";

const REGION_ORDER: RegionPillar[] = ["NEPAL", "INDIA", "WEST", "GLOBAL"];
const shardCache = new Map<string, Promise<unknown>>();

export async function loadShard<T>(name: string): Promise<T | null> {
  if (shardCache.has(name)) {
    return (await shardCache.get(name)) as T | null;
  }
  const promise = (async () => {
    try {
      const res = await fetch(`./data/${name}.json`, { cache: "no-cache" });
      if (!res.ok) return null;
      const ct = (res.headers.get("content-type") || "").toLowerCase();
      if (!ct.includes("json") && !ct.includes("text/plain")) return null;
      return (await res.json()) as T;
    } catch {
      return null;
    }
  })();
  shardCache.set(name, promise);
  const val = await promise;
  if (val === null) shardCache.delete(name);
  return val;
}

export async function loadBootShards(): Promise<{
  meta: CatalogMeta | null;
  home: HomeShard | null;
}> {
  const [meta, home] = await Promise.all([
    loadShard<CatalogMeta>("meta"),
    loadShard<HomeShard>("home"),
  ]);
  return { meta, home };
}

export type LiveShard = { generatedAt: string; items: CatalogItem[]; epg: EpgProgram[] };
export type CinemaShard = {
  generatedAt: string;
  items: CatalogItem[];
  rankings: CuratedMovieRanking[];
};
export type SeriesShard = { generatedAt: string; shows: SeriesShowGroup[] };
export type PodcastsShard = { generatedAt: string; shows: PodcastShow[] };
export type ItemsShard = { generatedAt: string; items: CatalogItem[] };
export type ReviewsShard = { generatedAt: string; items: CriticReviewFeedItem[] };
export type RadarShard = { generatedAt: string; items: ReleaseRadarItem[] };

/**
 * Direct zero-key CORS live Radio Browser fetch (works even on static GitHub Pages!).
 */
export async function fetchLiveRadioBrowser(countryCode = ""): Promise<CatalogItem[]> {
  try {
    const endpoint = countryCode
      ? `https://de1.api.radio-browser.info/json/stations/bycountrycodeexact/${encodeURIComponent(countryCode.toUpperCase())}?limit=30&order=votes&reverse=true&hidebroken=true`
      : "https://de1.api.radio-browser.info/json/stations/topvote/40?hidebroken=true";
    const res = await fetch(endpoint, { signal: AbortSignal.timeout(7000) });
    if (!res.ok) return [];
    const rows = (await res.json()) as Array<Record<string, unknown>>;
    return rows
      .filter((s) => typeof s.url_resolved === "string" && String(s.url_resolved).startsWith("https://"))
      .map((s) => {
        const cc = String(s.countrycode || "gl").toLowerCase();
        const votes = Number(s.votes || 0);
        const clicks = Number(s.clickcount || 0);
        const region: RegionPillar =
          cc === "np" ? "NEPAL" : cc === "in" ? "INDIA" : ["us", "gb", "ca", "au"].includes(cc) ? "WEST" : "GLOBAL";
        return {
          id: `rb_live_${String(s.stationuuid || "").replace(/[^a-zA-Z0-9_-]/g, "").slice(0, 32)}`,
          name: String(s.name || "FM Radio").slice(0, 90),
          countryCode: cc,
          countryName: String(s.country || "Global"),
          flagEmoji: cc === "np" ? "🇳🇵" : cc === "in" ? "🇮🇳" : cc === "us" ? "🇺🇸" : cc === "gb" ? "🇬🇧" : "📻",
          category: "Radio",
          streamUrl: String(s.url_resolved),
          logoUrl: String(s.favicon || "").startsWith("https://") ? String(s.favicon) : "",
          language: String(s.language || "English").split(",")[0] || "English",
          audioLanguages: String(s.language || "English"),
          maturityRating: "G",
          isFeatured: votes >= 120,
          sourceOrigin: "Radio Browser Live",
          sourceType: "RADIO_FM",
          durationLabel: "LIVE FM",
          creatorHandle: String(s.tags || "FM Broadcast").slice(0, 60),
          description: `${String(s.country || "Global")} • ${String(s.codec || "MP3")} ${String(s.bitrate || 128)}kbps • Live votes: ${votes}`,
          qualityLabel: String(s.codec || "MP3").toUpperCase().slice(0, 6),
          ratingScore: Math.min(4.9, Math.max(4.0, 4.0 + Math.log10(votes + 1) * 0.25)),
          releaseYear: new Date().getUTCFullYear(),
          genresCsv: `Radio,${String(s.tags || "Music").slice(0, 60)}`,
          hasCaptions: false,
          probeSummary: `${votes} live votes`,
          reviewCount: Math.max(votes, Math.floor(clicks / 10)),
          curatedRank: 90,
          acclaimBadge: `${votes} votes`,
          verificationStatus: "VERIFIED",
          healthStatus: "PASS",
          regionPillar: region,
          valueScore: Math.min(96, 66 + Math.round(Math.log10(votes + 1) * 9)),
        };
      });
  } catch {
    return [];
  }
}

/**
 * Direct zero-key CORS iTunes Podcast Search for on-demand discovery.
 */
export async function searchLiveItunesPodcasts(
  query: string,
  country = "US"
): Promise<Array<{ id: string; title: string; author: string; artworkUrl: string; feedUrl: string; genre: string }>> {
  const q = query.trim();
  if (!q) return [];
  try {
    const res = await fetch(
      `https://itunes.apple.com/search?term=${encodeURIComponent(q)}&media=podcast&country=${encodeURIComponent(country)}&limit=12`,
      { signal: AbortSignal.timeout(7000) }
    );
    if (!res.ok) return [];
    const data = (await res.json()) as {
      results?: Array<{
        collectionId?: number;
        collectionName?: string;
        artistName?: string;
        primaryGenreName?: string;
        artworkUrl600?: string;
        artworkUrl100?: string;
        feedUrl?: string;
      }>;
    };
    return (data.results || [])
      .filter((r) => Boolean(r.feedUrl && r.collectionName))
      .map((r) => ({
        id: `it_live_${r.collectionId}`,
        title: String(r.collectionName),
        author: String(r.artistName || "Host"),
        artworkUrl: String(r.artworkUrl600 || r.artworkUrl100 || "").replace(/^http:\/\//i, "https://"),
        feedUrl: String(r.feedUrl),
        genre: String(r.primaryGenreName || "Podcast"),
      }));
  } catch {
    return [];
  }
}

export function sortCatalogItems(
  items: CatalogItem[],
  sortMode: SortMode,
  regionMode: RegionFilterMode
): CatalogItem[] {
  const filtered =
    regionMode === "BALANCED_QUOTA"
      ? items
      : items.filter((i) => (i.regionPillar || "GLOBAL") === regionMode);

  const yearTimestamp = (item: CatalogItem, fallbackYear: number): number => {
    const pub = item.publishedAtIso ? Date.parse(item.publishedAtIso) : 0;
    if (pub > 0 && item.releaseYear <= 0) return pub;
    if (item.releaseYear > 0) return item.releaseYear * 31_536_000_000;
    return pub > 0 ? pub : fallbackYear * 31_536_000_000;
  };

  if (sortMode === "TITLE_ASC") {
    return [...filtered].sort((a, b) => a.name.localeCompare(b.name));
  }
  if (sortMode === "TITLE_DESC") {
    return [...filtered].sort((a, b) => b.name.localeCompare(a.name));
  }
  if (sortMode === "OLDEST") {
    return [...filtered].sort(
      (a, b) => yearTimestamp(a, 9999) - yearTimestamp(b, 9999) || a.name.localeCompare(b.name)
    );
  }
  if (sortMode === "NEWEST") {
    return [...filtered].sort(
      (a, b) => yearTimestamp(b, 1900) - yearTimestamp(a, 1900) || a.name.localeCompare(b.name)
    );
  }

  const scoreFn = (item: CatalogItem): number => {
    switch (sortMode) {
      case "RATING":
        return (item.ratingScore || 0) * 100 + (item.criticPositivePct || 0);
      case "POPULAR":
        return Math.max(item.downloadsCount || 0, (item.reviewCount || 0) * 200);
      case "VALUE_DESC":
      default:
        return item.valueScore ?? (item.ratingScore || 4.0) * 15;
    }
  };

  if (regionMode !== "BALANCED_QUOTA" || sortMode !== "VALUE_DESC") {
    return [...filtered].sort((a, b) => scoreFn(b) - scoreFn(a));
  }

  // Equal-quota round-robin across NEPAL, INDIA, WEST, GLOBAL descending by Value Score
  const buckets: Record<RegionPillar, CatalogItem[]> = {
    NEPAL: [],
    INDIA: [],
    WEST: [],
    GLOBAL: [],
  };
  for (const item of filtered) {
    buckets[item.regionPillar || "GLOBAL"].push(item);
  }
  for (const p of REGION_ORDER) {
    buckets[p].sort((a, b) => scoreFn(b) - scoreFn(a));
  }
  const out: CatalogItem[] = [];
  let r = 0;
  while (out.length < filtered.length) {
    let added = false;
    for (const p of REGION_ORDER) {
      if (r < buckets[p].length) {
        out.push(buckets[p][r]);
        added = true;
      }
    }
    if (!added) break;
    r += 1;
  }
  return out;
}

export function formatRelativeTime(iso?: string): string {
  if (!iso) return "Today";
  const ms = Date.parse(iso);
  if (!Number.isFinite(ms)) return "Today";
  const diffMin = Math.max(0, Math.floor((Date.now() - ms) / 60_000));
  if (diffMin < 2) return "Just now";
  if (diffMin < 60) return `${diffMin}m ago`;
  const diffHr = Math.floor(diffMin / 60);
  if (diffHr < 24) return `${diffHr}h ago`;
  const diffDays = Math.floor(diffHr / 24);
  if (diffDays === 1) return "Yesterday";
  if (diffDays < 30) return `${diffDays}d ago`;
  return new Date(ms).toLocaleDateString([], { month: "short", day: "numeric" });
}

export function getDaypartGreeting(hour = new Date().getHours()): {
  title: string;
  subtitle: string;
  mood: "MORNING" | "AFTERNOON" | "EVENING" | "NIGHT";
} {
  if (hour >= 5 && hour < 12) {
    return {
      title: "Morning Briefing",
      subtitle: "Live news, daily news podcasts, and fresh overnight critic reviews.",
      mood: "MORNING",
    };
  }
  if (hour >= 12 && hour < 17) {
    return {
      title: "Afternoon Picks",
      subtitle: "Top-value free cinema, series episodes, and live global radio.",
      mood: "AFTERNOON",
    };
  }
  if (hour >= 17 && hour < 22) {
    return {
      title: "Prime Evening",
      subtitle: "Highest-consensus films, live broadcasts, and tonight's premieres.",
      mood: "EVENING",
    };
  }
  return {
    title: "Night Wind-Down",
    subtitle: "Sleepy-voice bedtime stories, calm podcasts, and restored classics.",
    mood: "NIGHT",
  };
}

export function regionFlagCode(pillar?: RegionPillar): string {
  switch (pillar) {
    case "NEPAL":
      return "np";
    case "INDIA":
      return "in";
    case "WEST":
      return "us";
    default:
      return "";
  }
}

export function regionLabel(pillar?: RegionPillar): string {
  switch (pillar) {
    case "NEPAL":
      return "Nepal";
    case "INDIA":
      return "India";
    case "WEST":
      return "West";
    default:
      return "Global";
  }
}
