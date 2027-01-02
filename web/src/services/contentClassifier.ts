import type { CatalogItem } from "../types";

const STUDY_REGEX =
  /\b(mit\s+\d|mit\s+ocw|opencourseware|nptel|iit\b|stanford|harvard|coursera|khan\s+academy|ted-ed|lecture|course|tutorial|syllabus|linear\s+algebra|algorithms?|machine\s+learning|calculus|physics\s+lecture|exam\s+prep|study\s*&\s*open\s*courses|study\s+group|classroom|university\s+lecture|professor|nasa\s+sci\s*files|nasa\s+why\?\s*files|nasa\s+ksnn|nasa\s+eclips|computer\s+chronicles|visual\s+programming\s+languages|desktop\s+video\s+1990|home\s+pcs\s+1990|mac\s+clones|windows\s+95|windows\s+enhancements|easy\s+web\s+cams|midi\s+music|os\s*&\s*browser\s+updates|cd-rom|y2k\s*-\s*year\s+2000)\b/i;

const KIDS_REGEX =
  /\b(kids?|cartoon|cartoons|toon|animation|animated|nursery|rhymes?|motu|patlu|titoo|lullu|boboiboy|wowkidz|wow\s*kidz|shemarookids|shemaroo\s*kids|dadimaa\s*ki\s*kahaniya|anokhi\s*kahaniyan|akbar\s*birbal|mr\.?\s*bean|peppa|chhota\s*bheem|doraemon|shin\s*chan|shinchan|oggy|ninja\s*hattori|ben\s*10|moomin|popeye|betty\s*boop|woody\s*woodpecker|walter\s*lantz|fleischer|golden-age\s*cartoons|tom\s*(?:&|and)\s*jerry|disney\s*junior|nick\s*jr|pogo|cartoon\s*network|cartoonito|disney\s*channel|family\s*animation|bal\s*katha|panchatantra|fairy\s*tale|mighty\s*raju|little\s*krishna|cocomelon)\b/i;

const NIGHT_STORY_REGEX =
  /\b(night\s*story|bedtime\s*story|sleep\s*story|saigrace|nepali\s*story|audiobook|audio\s*story)\b/i;

const DOC_REGEX =
  /\b(documentary|documentaries|nasa|cosmos|science|wildlife|history|nature|planet\s*earth|space|astronomy|biography|national\s+geographic|nat\s*geo|discovery|dw\s+documentary|pbs|nova)\b/i;

const SHORTS_REGEX = /\b(shorts?|reels?|tiktok|clip|teaser|promo|highlights?)\b/i;

const TRAILER_OR_PROMO_REGEX =
  /\b(official\s+trailer|teaser\s+trailer|available\s+on\s+dgo|paid\s+content|dd\s+morning\s+show|kashi\s+tamil\s+sangamam|sidbi\s+msme|sahakarita\s+anthem|atal\s+sankalp|fan\s+meet|comedy\s+scene|best\s+scene|jabardast\s+सीन|कॉमेडी\s+सीन|मजेदार\s+कॉमेडी|सीन\s*\||ares\s+quarterly\s+progress\s+report|\.mxf)\b/i;

function haystack(item: CatalogItem): string {
  return `${item.id} ${item.name} ${item.category} ${item.genresCsv} ${item.sourceOrigin} ${item.creatorHandle}`.toLowerCase();
}

export function isStudyContent(item: CatalogItem): boolean {
  if (item.editorialSlot === "STUDY_FEATURED") return true;
  if (item.category.toLowerCase().includes("study") || item.category.toLowerCase().includes("education")) {
    return true;
  }
  return STUDY_REGEX.test(haystack(item));
}

export function isNightStoryContent(item: CatalogItem): boolean {
  if (item.id.startsWith("yt_story_")) return true;
  return NIGHT_STORY_REGEX.test(haystack(item));
}

export function isNonCinemaJunkOrPromo(item: CatalogItem): boolean {
  if (item.id.startsWith("yt_dd_")) return true;
  return TRAILER_OR_PROMO_REGEX.test(`${item.name} ${item.sourceOrigin}`);
}

export function isLiveTvContent(item: CatalogItem): boolean {
  return item.sourceType === "LIVE_TV";
}

export function isSportsContent(item: CatalogItem): boolean {
  const hay = haystack(item);
  return (
    item.category.toLowerCase().includes("sport") ||
    item.genresCsv.toLowerCase().includes("sport") ||
    /\b(cricket|icc|fifa|football|soccer|tennis|formula\s*1|ufc|nba|olympic)\b/i.test(hay)
  );
}

export function isAudioContent(item: CatalogItem): boolean {
  return item.sourceType === "RADIO_FM" || item.sourceType === "PODCAST";
}

export function isShortsContent(item: CatalogItem): boolean {
  if (isStudyContent(item)) return false;
  if (item.sourceType === "TIKTOK") return true;
  if (item.sourceType === "VOD" || item.sourceType === "LIVE_TV" || isAudioContent(item)) return false;
  const hay = `${item.name} ${item.genresCsv}`.toLowerCase();
  const dur = (item.durationLabel || "").toLowerCase();
  const isShortDuration = /^([0-9]|[1-2]\d)\s*(?:s|sec|m|min)\b/.test(dur) && !dur.includes("h");
  return SHORTS_REGEX.test(hay) || (item.sourceType === "YOUTUBE" && isShortDuration && !item.seriesId);
}

export function isKidsContent(item: CatalogItem): boolean {
  if (isStudyContent(item) || isAudioContent(item) || isNightStoryContent(item)) return false;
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
  return KIDS_REGEX.test(haystack(item));
}

export function isKidsSeriesShow(show: {
  seriesId?: string;
  title: string;
  category: string;
  genresCsv: string;
}): boolean {
  const hay = `${show.seriesId || ""} ${show.title} ${show.category} ${show.genresCsv}`.toLowerCase();
  return KIDS_REGEX.test(hay);
}

export function isSeriesContent(item: CatalogItem): boolean {
  if (
    isStudyContent(item) ||
    isLiveTvContent(item) ||
    isAudioContent(item) ||
    isKidsContent(item) ||
    isNightStoryContent(item) ||
    isNonCinemaJunkOrPromo(item)
  ) {
    return false;
  }
  if (item.seriesId) return true;
  const hay = `${item.name} ${item.category} ${item.genresCsv}`.toLowerCase();
  return /\b(season\s*\d|s\d+\s*e\d+|episode\s*\d|ep\.?\s*\d+|web\s*series)\b/i.test(hay);
}

const UNSAFE_OR_BANNED_RE =
  /\b(child\s+molester|pedophil|incest|bestiality|snuff|porn|xxx|erotic)\b/i;

export function isUnsafeOrQuarantinedItem(item: CatalogItem): boolean {
  if (item.healthStatus === "QUARANTINED") return true;
  if (item.id === "ia_CHILD") return true;
  return UNSAFE_OR_BANNED_RE.test(`${item.id} ${item.name} ${item.description || ""}`);
}

export function isDocumentaryContent(item: CatalogItem): boolean {
  if (isUnsafeOrQuarantinedItem(item) || isStudyContent(item) || isLiveTvContent(item) || isAudioContent(item) || isNonCinemaJunkOrPromo(item)) {
    return false;
  }
  if (item.seriesId && /^(doc_|yt_studio_nasa|arc_series_nasa_science|arc_series_prelinger_vault)/.test(item.seriesId)) {
    return true;
  }
  if (/^(ytrss_|yt_dw_|yt_nasa_|arc_nasa|arc_NASA|arc_ISSV|arc_APOL|arc_Apol|arc_STS-|arc_sts1|arc_SVS-)/i.test(item.id)) {
    return true;
  }
  return DOC_REGEX.test(haystack(item));
}

export type DocumentaryPillar =
  | "SPACE_SCIENCE"
  | "HISTORY_CIVILIZATIONS"
  | "NATURE_WILDLIFE"
  | "WORLD_AFFAIRS"
  | "TECH_CHRONICLES";

export function getDocumentaryPillar(item: CatalogItem): DocumentaryPillar {
  const hay = `${item.id} ${item.name} ${item.category} ${item.genresCsv} ${item.sourceOrigin} ${item.description || ""}`.toLowerCase();
  if (/\b(space|nasa|artemis|apollo|iss\b|spacewalk|galaxy|galaxies|james\s+webb|moon|mars|planet|cosmos|astronomy|rocket|orbit|earth\s+in\s+4k|star)\b/i.test(hay)) {
    return "SPACE_SCIENCE";
  }
  if (/\b(pompeii|maya|ancient|civilization|empire|world\s+war|wwii|ww2|history|historical|archaeolog|pyramid|roman|dynasty|century|archive|memphis\s+belle|tsunami\s+disaster|chronicle|prelinger|193\d|194\d|195\d)\b/i.test(hay)) {
    return "HISTORY_CIVILIZATIONS";
  }
  if (/\b(coral|ocean|arctic|wildlife|nature|animal|forest|volcan|eruption|ice|climate|whale|bird|river|mountain|reef|nat\s*geo|national\s+geographic)\b/i.test(hay)) {
    return "NATURE_WILDLIFE";
  }
  if (/\b(computer|software|digital|cyber|robot|ai\b|internet|windows|mac\s|technology|engineering|physics|chip|silicon)\b/i.test(hay)) {
    return "TECH_CHRONICLES";
  }
  return "WORLD_AFFAIRS";
}

export const DOCUMENTARY_PILLAR_LABELS: Record<DocumentaryPillar, string> = {
  SPACE_SCIENCE: "Space & Astronomy",
  HISTORY_CIVILIZATIONS: "History & Civilizations",
  NATURE_WILDLIFE: "Nature & Earth",
  WORLD_AFFAIRS: "World Affairs & Society",
  TECH_CHRONICLES: "Science & Tech",
};

const HISTORY_MOVIE_RE =
  /\b(history|historical|war|world\s+war|wwii|ww2|battle|army|navy|submarine|soldier|empire|dynasty|kingdom|revolution|biography|biopic|period\s+drama|memphis\s+belle|we\s+dive\s+at\s+dawn|cyrano|winchester|all\s+the\s+king'?s\s+men|mother\s+india|spartacus|gandhi|mughal|ancient|medieval|civil\s+war|true\s+story|classic\s+era)\b/i;

export function isHistoryMovieContent(item: CatalogItem): boolean {
  if (
    isUnsafeOrQuarantinedItem(item) ||
    isStudyContent(item) ||
    isLiveTvContent(item) ||
    isAudioContent(item) ||
    isKidsContent(item) ||
    isShortsContent(item) ||
    isNonCinemaJunkOrPromo(item)
  ) {
    return false;
  }
  if (item.sourceType !== "VOD" && item.sourceType !== "YOUTUBE") return false;
  if (item.seriesId && /^(series_crime_patrol|series_savdhaan_india|series_ramayan|series_mahabharat|series_shri_krishna)/.test(item.seriesId)) {
    return false;
  }
  const hay = `${item.name} ${item.category} ${item.genresCsv} ${item.description || ""}`;
  return HISTORY_MOVIE_RE.test(hay) || (item.releaseYear > 0 && item.releaseYear <= 1975 && isFeatureLengthMovie(item));
}

export function isDevotionalEpicContent(item: CatalogItem): boolean {
  if (item.seriesId && /^series_(ramayan|mahabharat|shri_krishna|vishnu|shiv)/.test(item.seriesId)) {
    return true;
  }
  const hay = `${item.id} ${item.seriesTitle || ""} ${item.name}`.toLowerCase();
  return /\b(ramayan|mahabharat|shri\s*krishna|sri\s*krishna|vishnu\s*puran|shiv\s*puran|uttar\s*ramayan)\b/i.test(hay);
}

export function isCrimeAnthologyContent(item: CatalogItem): boolean {
  if (item.seriesId && /^series_(crime_patrol|savdhaan_india|byomkesh_bakshi)/.test(item.seriesId)) {
    return true;
  }
  const hay = `${item.id} ${item.seriesTitle || ""} ${item.name}`.toLowerCase();
  return /\b(crime\s*patrol|savdhaan\s*india|sabhadhan\s*india|byomkesh\s*bakshi|cid\s+full)\b/i.test(hay);
}

export function isHorrorSeriesContent(item: CatalogItem): boolean {
  if (item.seriesId && /^series_(zee_horror_show|aahat)/.test(item.seriesId)) {
    return true;
  }
  const hay = `${item.id} ${item.seriesTitle || ""} ${item.name} ${item.genresCsv}`.toLowerCase();
  return /\b(zee\s*horror|aahat|fear\s*files|horror\s*show|horror\s*hours)\b/i.test(hay);
}

export function isShortFilmContent(item: CatalogItem): boolean {
  if (
    isUnsafeOrQuarantinedItem(item) ||
    isStudyContent(item) ||
    isLiveTvContent(item) ||
    isAudioContent(item) ||
    item.sourceType === "TIKTOK" ||
    isNonCinemaJunkOrPromo(item)
  ) {
    return false;
  }
  if (item.category.toLowerCase().includes("short film") || item.id.startsWith("short_")) {
    return true;
  }
  if (item.seriesId && item.seriesId !== "doc_first_movies") return false;
  const hay = `${item.name} ${item.genresCsv}`.toLowerCase();
  if (/\b(trailer|teaser|promo|reel|tiktok|#shorts|comedy\s+scene|best\s+scene)\b/i.test(hay)) {
    return false;
  }
  const dur = (item.durationLabel || "").toLowerCase().trim();
  if (/\b\d+\s*h(?:r|ours?)?\b/i.test(dur)) return false;
  const minMatch = dur.match(/\b(\d+)\s*(?:m|min|mins)\b/i);
  if (minMatch) {
    const mins = parseInt(minMatch[1], 10);
    return mins >= 7 && mins <= 39;
  }
  const colonMatch = dur.match(/^(\d+):(\d+)$/);
  if (colonMatch) {
    const mins = parseInt(colonMatch[1], 10);
    return mins >= 7 && mins <= 39;
  }
  return false;
}

export const LIVE_TV_COUNTRY_ORDER: Record<string, number> = {
  np: 0,
  in: 1,
  us: 2,
  gb: 3,
  pk: 4,
};

export const LIVE_TV_CATEGORY_ORDER = [
  "News",
  "Movies",
  "Songs & Music",
  "Entertainment",
  "Sports",
  "Infotainment",
  "Kids",
  "Devotional",
  "Other",
] as const;

export type LiveTvLogicalCategory = (typeof LIVE_TV_CATEGORY_ORDER)[number];

export function resolveLiveTvLogicalCategory(rawCategory: string): LiveTvLogicalCategory {
  const c = (rawCategory || "").toLowerCase();
  if (c.includes("news")) return "News";
  if (c.includes("movie") || c.includes("classic") || c.includes("cinema")) return "Movies";
  if (c.includes("music") || c.includes("song")) return "Songs & Music";
  if (c.includes("entertain") || c.includes("comedy") || c.includes("series") || c.includes("general")) return "Entertainment";
  if (c.includes("sport")) return "Sports";
  if (c.includes("infotain") || c.includes("doc") || c.includes("science") || c.includes("culture")) return "Infotainment";
  if (c.includes("kid") || c.includes("animat") || c.includes("cartoon")) return "Kids";
  if (c.includes("devotion") || c.includes("spirit") || c.includes("relig")) return "Devotional";
  return "Other";
}

export function compareLiveTvLogical(a: CatalogItem, b: CatalogItem): number {
  const ca = LIVE_TV_COUNTRY_ORDER[(a.countryCode || "").toLowerCase()] ?? 10;
  const cb = LIVE_TV_COUNTRY_ORDER[(b.countryCode || "").toLowerCase()] ?? 10;
  if (ca !== cb) return ca - cb;
  if (ca === 10 && cb === 10) {
    const cn = (a.countryName || "").localeCompare(b.countryName || "");
    if (cn !== 0) return cn;
  }
  const ra = LIVE_TV_CATEGORY_ORDER.indexOf(resolveLiveTvLogicalCategory(a.category));
  const rb = LIVE_TV_CATEGORY_ORDER.indexOf(resolveLiveTvLogicalCategory(b.category));
  if (ra !== rb) return ra - rb;
  return (b.valueScore || 0) - (a.valueScore || 0) || a.name.localeCompare(b.name);
}

export function isSpiritualContent(item: CatalogItem): boolean {
  if (isDevotionalEpicContent(item)) return true;
  if (item.category.toLowerCase().includes("spiritual") || item.category.toLowerCase().includes("devotional")) {
    return true;
  }
  const hay = `${item.id} ${item.name} ${item.category} ${item.genresCsv}`.toLowerCase();
  return /\b(spiritual|devotional|aarti|kirtan|bhajan|gurbani|harmandir|pashupatinath|buddhist\s+monks?|om\s+mani|bhagavad\s+gita|shiva\s+stuti|mantras?|darshan)\b/i.test(hay);
}

export function isYogaWellnessContent(item: CatalogItem): boolean {
  if (item.category.toLowerCase().includes("yoga") || item.category.toLowerCase().includes("wellness")) {
    return true;
  }
  const hay = `${item.id} ${item.name} ${item.category} ${item.genresCsv}`.toLowerCase();
  return /\b(yoga|wellness|surya\s+namaskar|pranayama|breathwork|guided\s+meditation|sound\s+bath|singing\s+bowls|asanas?|mindfulness)\b/i.test(hay);
}

export function isFeatureLengthMovie(item: CatalogItem): boolean {
  if (
    isUnsafeOrQuarantinedItem(item) ||
    isStudyContent(item) ||
    isLiveTvContent(item) ||
    isAudioContent(item) ||
    isShortsContent(item) ||
    isKidsContent(item) ||
    isNightStoryContent(item) ||
    isSpiritualContent(item) ||
    isYogaWellnessContent(item) ||
    isDocumentaryContent(item) ||
    isNonCinemaJunkOrPromo(item)
  ) {
    return false;
  }
  if (item.sourceType !== "VOD" && item.sourceType !== "YOUTUBE") return false;
  if (item.seriesId) return false;

  const hay = `${item.name} ${item.genresCsv} ${item.description || ""}`.toLowerCase();
  if (/\b(official\s+trailer|teaser|movie\s+scene|comedy\s+scene|best\s+scene|action\s+scene|clip|jukebox|promo|interview|spacewalk|live\s+views)\b/i.test(hay)) {
    return false;
  }

  const dur = (item.durationLabel || "").toLowerCase().trim();
  // Durations with hours (e.g. 1h 45m, 2h 10m) are feature films
  if (/\b\d+\s*h(?:r|ours?)?\b/i.test(dur)) return true;

  // Durations with minutes: require >= 40 minutes for full movie
  const minMatch = dur.match(/\b(\d+)\s*(?:m|min|mins)\b/i);
  if (minMatch) {
    const mins = parseInt(minMatch[1], 10);
    if (mins >= 40) return true;
    if (mins < 40) return false;
  }

  // Duration in mm:ss format
  const colonMatch = dur.match(/^(\d+):(\d+)$/);
  if (colonMatch) {
    const mins = parseInt(colonMatch[1], 10);
    if (mins < 40) return false;
  }

  if (/\b(full movie|feature film|motion picture)\b/i.test(hay)) return true;
  return item.sourceType === "VOD";
}

export function isCinemaMovieContent(item: CatalogItem): boolean {
  if (
    isUnsafeOrQuarantinedItem(item) ||
    isStudyContent(item) ||
    isLiveTvContent(item) ||
    isAudioContent(item) ||
    isShortsContent(item) ||
    isKidsContent(item) ||
    isNightStoryContent(item) ||
    isSpiritualContent(item) ||
    isYogaWellnessContent(item) ||
    isNonCinemaJunkOrPromo(item)
  ) {
    return false;
  }
  if (item.sourceType !== "VOD" && item.sourceType !== "YOUTUBE") return false;
  return true;
}

export function isRecentPositiveMovie(item: CatalogItem): boolean {
  if (!isCinemaMovieContent(item) || !isFeatureLengthMovie(item)) return false;
  const pct = item.criticPositivePct ?? Math.round((item.ratingScore / 5) * 100);
  return (
    item.editorialSlot === "RECENT_POSITIVE" ||
    (pct >= 80 && item.releaseYear >= 1960)
  );
}

export function isSouthHindiDubContent(item: CatalogItem): boolean {
  if (isStudyContent(item) || isLiveTvContent(item) || isAudioContent(item)) return false;
  const hay = haystack(item);
  return (
    item.category.toLowerCase().includes("south hindi dub") ||
    hay.includes("south hindi dub") ||
    (hay.includes("hindi dubbed") && /(malayalam|telugu|tamil|kannada|south)/i.test(hay))
  );
}

export function isPakistaniDramaContent(item: CatalogItem): boolean {
  const hay = haystack(item);
  return (
    item.category.toLowerCase().includes("pakistani drama") ||
    hay.includes("pakistani drama") ||
    item.countryCode === "pk" ||
    /(ary digital|hum tv|har pal geo|green entertainment)/i.test(hay)
  );
}

export function isKDramaContent(item: CatalogItem): boolean {
  const hay = haystack(item);
  return (
    item.category.toLowerCase().includes("k-drama") ||
    hay.includes("k-drama") ||
    hay.includes("korean drama") ||
    item.countryCode === "kr" ||
    /kbs world/i.test(hay)
  );
}

const COMEDY_RE =
  /\b(comedy|tmkoc|taarak\s+mehta|chaplin|charlie\s+chaplin|mr\.?\s*bean|buster\s+keaton|three\s+stooges|laurel\s*(?:&|and)\s*hardy|slapstick|chhakka\s+panja|sherpa\s+dai|harold\s+lloyd|funny|humour|humor|satire|parody|sitcom|stand-?up)\b/i;

export function isComedyContent(item: CatalogItem): boolean {
  return COMEDY_RE.test(
    `${item.id} ${item.name} ${item.category} ${item.genresCsv} ${item.seriesTitle || ""}`
  );
}

export type CinemaSubTab =
  | "ALL"
  | "MOVIES"
  | "SHORT_FILMS"
  | "HISTORY"
  | "DOCUMENTARIES"
  | "SERIES"
  | "CRIME_SERIES"
  | "HORROR_SERIES"
  | "COMEDY"
  | "SOUTH_DUB"
  | "PAK_DRAMA"
  | "K_DRAMA"
  | "CLASSIC"
  | "RANKINGS";

export function matchesCinemaSubTab(item: CatalogItem, tab: CinemaSubTab): boolean {
  if (tab === "RANKINGS") return false;
  if (isUnsafeOrQuarantinedItem(item)) return false;
  if (tab === "SHORT_FILMS") return isShortFilmContent(item);
  if (tab === "HISTORY") return isHistoryMovieContent(item);
  if (tab === "DOCUMENTARIES") return isDocumentaryContent(item);
  if (tab === "CRIME_SERIES") return isCrimeAnthologyContent(item);
  if (tab === "HORROR_SERIES") return isHorrorSeriesContent(item);
  if (!isCinemaMovieContent(item)) return false;
  switch (tab) {
    case "MOVIES":
      return !isSeriesContent(item) && !isDocumentaryContent(item) && isFeatureLengthMovie(item);
    case "COMEDY":
      return isComedyContent(item);
    case "SOUTH_DUB":
      return isSouthHindiDubContent(item);
    case "SERIES":
      return isSeriesContent(item);
    case "PAK_DRAMA":
      return isPakistaniDramaContent(item);
    case "K_DRAMA":
      return isKDramaContent(item);
    case "CLASSIC":
      return item.releaseYear > 0 && item.releaseYear < 2005;
    case "ALL":
    default:
      return true;
  }
}

export function buildCategoryLabel(item: CatalogItem): string {
  if (isDevotionalEpicContent(item)) return "Devotional Epic";
  if (isCrimeAnthologyContent(item)) return "Crime Anthology";
  if (isHorrorSeriesContent(item)) return "Horror Anthology";
  if (isShortFilmContent(item)) return "Short Film";
  if (isStudyContent(item)) return "Open Course";
  if (isSportsContent(item)) return "Sports";
  if (isSouthHindiDubContent(item)) return "South Hindi Dub";
  if (isPakistaniDramaContent(item)) return "Pakistani Drama";
  if (isKDramaContent(item)) return "K-Drama";
  if (isDocumentaryContent(item)) return DOCUMENTARY_PILLAR_LABELS[getDocumentaryPillar(item)];
  if (isKidsContent(item)) return "Kids";
  if (isSeriesContent(item)) return "Series";
  return item.category || "Entertainment";
}
