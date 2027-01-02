import type { CatalogItem, RegionPillar, SeriesShowGroup } from "../src/types.js";

export const REGION_PILLARS: RegionPillar[] = ["NEPAL", "INDIA", "WEST", "GLOBAL"];

const BAD_ART_RE =
  /lyngsat\.com\/logo\/|images\.icc-cricket\.com|6-4K00Hb1x0|archive\.org\/services\/img\/Charade_1963_restored|default\.jpg$/i;

const FLAGSHIP_BROADCASTERS_RE =
  /\b(bbc|cnn|al\s*jazeera|nhk|dw\b|france\s*24|pbs|nasa|npr|bloomberg|sky\s*news|aaj\s*tak|ndtv|dd\s*news|republic|zee\s*news|wion|india\s*today|colors|star\s*plus|sony|kantipur|nepal\s*television|ntv|image\s*channel|avenues|sagarmatha|himalaya\s*tv|news24\s*nepal|ap1|galaxy\s*4k|osr\s*digital|highlights\s*nepal|rajshri|mosfilm|filmrise)\b/i;

const WEST_COUNTRIES = new Set([
  "us", "gb", "uk", "ca", "au", "nz", "ie", "de", "fr", "it", "es", "nl", "se", "no", "ch",
]);

const COUNTRY_DEFAULT_LANG: Record<string, string> = {
  np: "Nepali",
  in: "Hindi",
  pk: "Urdu",
  bd: "Bengali",
  lk: "Sinhala",
  us: "English",
  gb: "English",
  uk: "English",
  ca: "English",
  au: "English",
  nz: "English",
  ie: "English",
  es: "Spanish",
  mx: "Spanish",
  ar: "Spanish",
  fr: "French",
  de: "German",
  at: "German",
  ch: "German",
  it: "Italian",
  br: "Portuguese",
  pt: "Portuguese",
  ru: "Russian",
  jp: "Japanese",
  kr: "Korean",
  cn: "Chinese",
  tr: "Turkish",
  sa: "Arabic",
  ae: "Arabic",
  eg: "Arabic",
  ro: "Romanian",
  sk: "Slovak",
  pl: "Polish",
  ua: "Ukrainian",
  id: "Indonesian",
  th: "Thai",
  vn: "Vietnamese",
};

const KNOWN_LANGUAGES = [
  "Nepali",
  "Hindi",
  "English",
  "Tamil",
  "Telugu",
  "Punjabi",
  "Kannada",
  "Malayalam",
  "Bengali",
  "Marathi",
  "Gujarati",
  "Urdu",
  "Bhojpuri",
  "Maithili",
  "Spanish",
  "French",
  "German",
  "Russian",
  "Japanese",
  "Korean",
  "Chinese",
  "Arabic",
  "Portuguese",
  "Italian",
  "Turkish",
  "Romanian",
  "Slovak",
  "Polish",
  "Persian",
  "Ukrainian",
  "Indonesian",
  "Thai",
];

export function normalizeLanguage(
  rawLang: string | undefined,
  countryCode: string | undefined,
  title = "",
  genres = ""
): string {
  const cc = (countryCode || "").toLowerCase().trim();
  const raw = (rawLang || "").trim();
  const hay = `${raw} ${title} ${genres}`.toLowerCase();

  // Explicit Nepali detection first (including Maithili/Newari/Kollywood cues)
  if (
    cc === "np" ||
    /\b(nepali|nepal|kollywood|kathmandu|janakpur|pokhara|osr\s*digital|highlights\s*nepal|kantipur|maithili|bhojpuri\s*nepal)\b/i.test(
      hay
    )
  ) {
    return "Nepali";
  }

  // Indian regional languages detection
  for (const lang of ["Tamil", "Telugu", "Kannada", "Malayalam", "Punjabi", "Bengali", "Marathi", "Gujarati", "Bhojpuri", "Urdu"]) {
    if (hay.includes(lang.toLowerCase())) return lang;
  }

  if (/\b(hindi|bollywood|india\s*tv|aaj\s*tak|rajshri|shemaroo|doordarshan|zee\s+|colors\s+|sab\s*tv|bhajan|devotional)\b/i.test(hay)) {
    return "Hindi";
  }

  // Direct match against real languages (never accept "Global" or "Multi" as a language!)
  const firstToken = raw.split(/[/,|]/)[0]?.trim() || "";
  if (firstToken && !/^(global|multi|international|unknown|various|other|indian)$/i.test(firstToken)) {
    const matched = KNOWN_LANGUAGES.find((l) => l.toLowerCase() === firstToken.toLowerCase());
    if (matched) return matched;
    if (firstToken.length >= 3 && firstToken.length <= 18) {
      return firstToken[0].toUpperCase() + firstToken.slice(1).toLowerCase();
    }
  }

  if (cc && COUNTRY_DEFAULT_LANG[cc]) return COUNTRY_DEFAULT_LANG[cc];
  if (/\b(bbc|cnn|sky|nbc|cbs|abc|fox|pbs|npr|espn|bloomberg|dw\s+news|al\s*jazeera\s+english|filmrise|archive|nasa|mit)\b/i.test(hay)) {
    return "English";
  }
  return "English";
}

export function resolveRegionPillar(input: {
  countryCode?: string;
  language?: string;
  name?: string;
  sourceOrigin?: string;
}): RegionPillar {
  const cc = (input.countryCode || "").toLowerCase().trim();
  const lang = (input.language || "").toLowerCase();
  const hay = `${input.name || ""} ${input.sourceOrigin || ""}`.toLowerCase();

  if (
    cc === "np" ||
    lang.includes("nepali") ||
    /\b(nepal|kathmandu|janakpur|pokhara|osr\s*digital|highlights\s*nepal|kantipur|sagarmatha|himalaya\s*tv|avenues|ap1)\b/i.test(hay)
  ) {
    return "NEPAL";
  }
  if (
    cc === "in" ||
    /\b(hindi|tamil|telugu|kannada|malayalam|punjabi|bengali|marathi|gujarati|bhojpuri)\b/i.test(lang) ||
    /\b(bollywood|rajshri|nptel|india|aaj\s*tak|ndtv|shemaroo|doordarshan)\b/i.test(hay)
  ) {
    return "INDIA";
  }
  if (WEST_COUNTRIES.has(cc) || /\b(filmrise|mit\s*ocw|nasa|pbs|bbc|cnn|npr|fox|abc|cbs|nbc)\b/i.test(hay)) {
    return "WEST";
  }
  return "GLOBAL";
}

export function canonicalChannelKey(name: string, countryCode = ""): string {
  const cleaned = name
    .toLowerCase()
    .replace(/\[[^\]]*\]|\([^)]*\)/g, " ")
    .replace(/\b(hd|sd|fhd|uhd|4k|1080p|720p|plus|official|live|stream|tv|channel|network|india|nepal)\b/g, " ")
    .replace(/[^a-z0-9]+/g, " ")
    .trim();
  // Deduplicate adjacent repeated words e.g. "capital capital" -> "capital"
  const tokens: string[] = [];
  for (const t of cleaned.split(/\s+/)) {
    if (!t) continue;
    if (tokens[tokens.length - 1] !== t) tokens.push(t);
  }
  const base = tokens.join(" ") || name.toLowerCase().replace(/[^a-z0-9]/g, "");
  // Keep regional variants distinct when country clearly differs (e.g. BBC NP vs BBC UK)
  const suffix = countryCode && ["np", "in"].includes(countryCode.toLowerCase()) ? `:${countryCode.toLowerCase()}` : "";
  return `${base}${suffix}`;
}

export function scoreChannelCandidate(ch: CatalogItem): number {
  let s = 0;
  if (ch.healthStatus === "PASS") s += 40;
  if (ch.verificationStatus === "VERIFIED") s += 20;
  if (ch.streamUrl.startsWith("https://")) s += 14;
  if (ch.logoUrl && !BAD_ART_RE.test(ch.logoUrl)) s += 18;
  if (/1080|4k|fhd|hd/i.test(`${ch.qualityLabel} ${ch.name}`)) s += 8;
  if (typeof ch.latencyMs === "number" && ch.latencyMs > 0) {
    s += Math.max(0, 12 - Math.floor(ch.latencyMs / 250));
  }
  // Penalize noisy duplicate titles like "Capital TV HD HD"
  if (/\b(hd\s+hd|sd\s+sd)\b/i.test(ch.name)) s -= 15;
  return s;
}

export function cleanDisplayTitle(raw: string): string {
  return raw
    .replace(/\b(HD|SD|FHD)\s+\1\b/gi, "$1")
    .replace(/\bHD\s+SD\b/gi, "HD")
    .replace(/\bSD\s+HD\b/gi, "HD")
    .replace(/\s{2,}/g, " ")
    .trim();
}

export function dedupeLiveChannels(channels: CatalogItem[]): CatalogItem[] {
  const bestByKey = new Map<string, CatalogItem>();
  const seenUrls = new Set<string>();

  for (const raw of channels) {
    const cleanUrl = (raw.streamUrl || "").trim();
    if (!cleanUrl.startsWith("http")) continue;
    const urlNorm = cleanUrl.toLowerCase().replace(/\/+$/, "");
    const cleaned: CatalogItem = { ...raw, name: cleanDisplayTitle(raw.name) };
    const key = canonicalChannelKey(cleaned.name, cleaned.countryCode);

    const existing = bestByKey.get(key);
    if (!existing) {
      if (seenUrls.has(urlNorm)) continue;
      bestByKey.set(key, cleaned);
      seenUrls.add(urlNorm);
    } else if (scoreChannelCandidate(cleaned) > scoreChannelCandidate(existing)) {
      bestByKey.set(key, cleaned);
      seenUrls.add(urlNorm);
    }
  }
  return Array.from(bestByKey.values());
}

function stableHash(str: string): number {
  let h = 2166136261;
  for (let i = 0; i < str.length; i++) {
    h ^= str.charCodeAt(i);
    h = Math.imul(h, 16777619);
  }
  return (h >>> 0) % 1000;
}

/**
 * Deterministic 0–100 Value Score eliminating flat 4.5 ties:
 *  - Stream Health & Playability (25%)
 *  - Real Acclaim / Community Engagement (25%)
 *  - Freshness & Recency (20%)
 *  - Artwork & Metadata Quality (15%)
 *  - Regional & Cultural Flagship Significance (15%)
 */
export function computeValueScore(item: CatalogItem, nowYear = new Date().getUTCFullYear()): number {
  // 1. Stream Health & Playability (0..25)
  let health = 8;
  if (item.healthStatus === "PASS") health += 9;
  else if (item.healthStatus === "QUARANTINED") health -= 8;
  if (item.verificationStatus === "VERIFIED") health += 4;
  if (item.streamUrl.startsWith("https://")) health += 2;
  if (/4k|2160/i.test(item.qualityLabel)) health += 2;
  else if (/1080|fhd/i.test(item.qualityLabel)) health += 1.5;
  else if (/720|hd/i.test(item.qualityLabel)) health += 0.8;
  if (typeof item.latencyMs === "number" && item.latencyMs > 0) {
    health += item.latencyMs < 600 ? 1.5 : item.latencyMs < 1500 ? 0.5 : -1.5;
  }
  health = Math.max(0, Math.min(25, health));

  // 2. Real Acclaim / Engagement (0..25)
  const starNorm = Math.max(0, Math.min(1, ((item.ratingScore || 4.0) - 2.5) / 2.5));
  const consensusNorm =
    typeof item.criticPositivePct === "number" && item.criticPositivePct > 0
      ? Math.max(0, Math.min(1, item.criticPositivePct / 100))
      : starNorm;
  const engagementBase = Math.max(item.reviewCount || 0, item.downloadsCount ? Math.floor(item.downloadsCount / 200) : 0);
  const popNorm = Math.min(1, Math.log10(Math.max(1, engagementBase) + 1) / 3.8);
  const acclaim = Math.max(0, Math.min(25, consensusNorm * 13 + starNorm * 5 + popNorm * 7));

  // 3. Freshness & Recency (0..20)
  let freshness = 9;
  const pubMs = item.publishedAtIso ? Date.parse(item.publishedAtIso) : NaN;
  if (Number.isFinite(pubMs)) {
    const ageDays = Math.max(0, (Date.now() - pubMs) / 86_400_000);
    if (ageDays <= 3) freshness = 20;
    else if (ageDays <= 14) freshness = 18;
    else if (ageDays <= 60) freshness = 15.5;
    else if (ageDays <= 180) freshness = 13;
    else freshness = 10.5;
  } else if (item.sourceType === "LIVE_TV" || item.sourceType === "RADIO_FM") {
    freshness = 16; // Live broadcasts are always "happening now"
  } else if (item.releaseYear > 0) {
    const ageY = Math.max(0, nowYear - item.releaseYear);
    if (ageY <= 1) freshness = 19;
    else if (ageY <= 3) freshness = 16.5;
    else if (ageY <= 7) freshness = 14;
    else if (ageY <= 15) freshness = 11.5;
    else if (item.criticPositivePct && item.criticPositivePct >= 88) freshness = 12.5; // Timeless classic bonus
    else freshness = 8;
  }

  // 4. Artwork & Metadata Quality (0..15)
  let art = 0;
  const bestArt = (item.posterUrl || item.backdropUrl || item.logoUrl || "").trim();
  if (bestArt && !BAD_ART_RE.test(bestArt)) {
    art += 6.5;
    if (/maxresdefault|hqdefault|w1280|w780|w500|original|artworkUrl600/i.test(bestArt)) art += 3.5;
    else if (/\.png|\.webp|\.svg/i.test(bestArt)) art += 2.2;
    else art += 1;
  }
  if ((item.description || "").trim().length >= 35) art += 2.5;
  if (item.hasCaptions) art += 1.5;
  if (item.releaseYear > 1920) art += 1;
  art = Math.max(0, Math.min(15, art));

  // 5. Regional & Cultural Flagship Significance (0..15)
  let sig = 6;
  if (item.isFeatured) sig += 4;
  if (FLAGSHIP_BROADCASTERS_RE.test(`${item.name} ${item.sourceOrigin} ${item.creatorHandle}`)) {
    sig += 4;
  }
  if (item.curatedRank > 0 && item.curatedRank <= 50) sig += 2.5;
  else if (item.curatedRank > 0 && item.curatedRank <= 150) sig += 1.2;
  sig = Math.max(0, Math.min(15, sig));

  // Micro tie-breaker (0..0.99) derived deterministically from id so identical tiers order stably without random jitter
  const micro = stableHash(item.id) / 1000;
  const total = health + acclaim + freshness + art + sig;
  // Scale gently into readable 48–99 range while preserving clear differentiation
  const rounded = Math.round((total + micro) * 10) / 10;
  return Math.max(40, Math.min(99.5, rounded));
}

/**
 * Equal-quota round-robin blender across NEPAL, INDIA, WEST, GLOBAL,
 * keeping each pillar strictly sorted descending by value score.
 */
export function equalQuotaBlend<T>(
  items: T[],
  getPillar: (item: T) => RegionPillar,
  getScore: (item: T) => number,
  maxItems?: number
): T[] {
  const buckets: Record<RegionPillar, T[]> = {
    NEPAL: [],
    INDIA: [],
    WEST: [],
    GLOBAL: [],
  };
  for (const item of items) {
    buckets[getPillar(item)].push(item);
  }
  for (const p of REGION_PILLARS) {
    buckets[p].sort((a, b) => getScore(b) - getScore(a));
  }

  const out: T[] = [];
  const cap = maxItems ?? items.length;
  let round = 0;
  while (out.length < cap) {
    let pushed = false;
    for (const p of REGION_PILLARS) {
      if (round < buckets[p].length) {
        out.push(buckets[p][round]);
        pushed = true;
        if (out.length >= cap) break;
      }
    }
    if (!pushed) break;
    round += 1;
  }
  return out;
}

export function groupSeriesShows(
  items: CatalogItem[],
  opts?: {
    seasonLabelsMap?: Record<string, Record<string, string>>;
    kindOverrides?: Record<string, SeriesShowGroup["seriesKind"]>;
  }
): SeriesShowGroup[] {
  const map = new Map<string, CatalogItem[]>();
  for (const item of items) {
    if (!item.seriesId) continue;
    const list = map.get(item.seriesId) || [];
    list.push(item);
    map.set(item.seriesId, list);
  }

  const inferKind = (seriesId: string, lead: CatalogItem): SeriesShowGroup["seriesKind"] => {
    const override = opts?.kindOverrides?.[seriesId];
    if (override) return override;
    const hay = `${seriesId} ${lead.seriesTitle || ""} ${lead.category}`;
    if (/ramayan|mahabharat|krishna|vishnu|shiv/i.test(hay)) {
      return "DEVOTIONAL_EPIC";
    }
    if (/crime_patrol|savdhaan|byomkesh|detective|crime/i.test(hay)) {
      return "CRIME_ANTHOLOGY";
    }
    if (/horror|aahat|zee_horror|fear\s*files/i.test(hay)) {
      return "HORROR_ANTHOLOGY";
    }
    if (/moomin|tom_and_jerry|ben_10|wowkidz|shemaroo_kids|cartoon|kids/i.test(hay)) {
      return "KIDS_SERIES";
    }
    if (/^track_|learning\s*track|training\s*track/i.test(hay)) {
      return "LEARNING_TRACK";
    }
    if (/first_movies|early_cinema|lumiere/i.test(hay)) {
      return "EARLY_CINEMA_DOC";
    }
    if (/doc_|nasa|dw\s*doc|nat\s*geo|prelinger|civilization|inventions/i.test(hay)) {
      return "DOCUMENTARY_SERIES";
    }
    if (/chaplin|keaton|stooges|slapstick|mr\s*bean|tmkoc|taarak\s*mehta|comedy/i.test(hay)) {
      return "CLASSIC_COMEDY";
    }
    return "DRAMA_SERIES";
  };

  const groups: SeriesShowGroup[] = [];
  for (const [seriesId, eps] of map.entries()) {
    const isClassicChrono =
      seriesId.startsWith("arc_series_") ||
      seriesId === "series_yt_mrbean" ||
      eps.some((e) => /chaplin|keaton|stooges|slapstick|mr\s*bean/i.test(`${e.seriesTitle || ""} ${e.name}`));
    if (isClassicChrono) {
      eps.sort(
        (a, b) =>
          (a.releaseYear || 9999) - (b.releaseYear || 9999) ||
          (a.name || "").localeCompare(b.name || "")
      );
      eps.forEach((ep, idx) => {
        ep.episodeNumber = idx + 1;
      });
    } else {
      eps.sort(
        (a, b) =>
          (a.seasonNumber || 1) - (b.seasonNumber || 1) ||
          (a.episodeNumber || 1) - (b.episodeNumber || 1) ||
          (a.releaseYear || 0) - (b.releaseYear || 0)
      );
    }
    const lead = eps.find((e) => e.posterUrl || e.logoUrl) || eps[0];
    const seasons = new Set(eps.map((e) => e.seasonNumber || 1));
    const maxScore = Math.max(...eps.map((e) => e.valueScore ?? computeValueScore(e)));
    const avgRating = eps.reduce((acc, e) => acc + (e.ratingScore || 4.3), 0) / eps.length;
    const years = eps.map((e) => e.releaseYear || 0).filter((y) => y > 0);
    groups.push({
      seriesId,
      title: lead.seriesTitle || lead.name.replace(/\s*(?:S\d+E\d+|Ep\.?\s*\d+|Episode\s*\d+).*$/i, "").trim(),
      posterUrl: lead.posterUrl || lead.logoUrl || "",
      backdropUrl: lead.backdropUrl || lead.posterUrl || lead.logoUrl || "",
      language: lead.language,
      regionPillar: lead.regionPillar || resolveRegionPillar(lead),
      category: lead.category || "Series",
      genresCsv: lead.genresCsv || "Series",
      ratingScore: Math.round(avgRating * 10) / 10,
      valueScore: Math.round(maxScore * 10) / 10,
      releaseYear: isClassicChrono && years.length > 0 ? Math.min(...years) : Math.max(0, ...years),
      episodeCount: eps.length,
      seasonCount: Math.max(1, seasons.size),
      description: lead.description || `${eps.length} free episodes ready to binge on SauraTV.`,
      seriesKind: inferKind(seriesId, lead),
      seasonLabels: opts?.seasonLabelsMap?.[seriesId],
      episodes: eps,
    });
  }

  return groups.sort((a, b) => b.valueScore - a.valueScore);
}
