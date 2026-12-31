import type { CatalogItem } from "../types";

const STUDY_REGEX =
  /\b(mit\s+\d|mit\s+ocw|opencourseware|nptel|iit\b|stanford|harvard|coursera|khan\s+academy|ted-ed|lecture|course|tutorial|syllabus|linear\s+algebra|algorithms?|machine\s+learning|calculus|physics\s+lecture|exam\s+prep|study\s*&\s*open\s*courses|study\s+group|classroom|university\s+lecture|professor|nasa\s+sci\s*files|nasa\s+why\?\s*files|nasa\s+ksnn|nasa\s+eclips|computer\s+chronicles|visual\s+programming\s+languages|desktop\s+video\s+1990|home\s+pcs\s+1990|mac\s+clones|windows\s+95|windows\s+enhancements|easy\s+web\s+cams|midi\s+music|os\s*&\s*browser\s+updates|cd-rom|y2k\s*-\s*year\s+2000)\b/i;

const KIDS_REGEX =
  /\b(kids?|cartoon|cartoons|toon|animation|animated|nursery|rhymes?|motu|patlu|titoo|lullu|boboiboy|wowkidz|wow\s*kidz|shemarookids|shemaroo\s*kids|dadimaa\s*ki\s*kahaniya|anokhi\s*kahaniyan|akbar\s*birbal|mr\.?\s*bean|peppa|chhota\s*bheem|doraemon|shin\s*chan|shinchan|oggy|ninja\s*hattori|ben\s*10|popeye|betty\s*boop|woody\s*woodpecker|walter\s*lantz|fleischer|golden-age\s*cartoons|tom\s*(?:&|and)\s*jerry|disney\s*junior|nick\s*jr|pogo|cartoon\s*network|cartoonito|disney\s*channel|family\s*animation|bal\s*katha|panchatantra|fairy\s*tale|mighty\s*raju|little\s*krishna|cocomelon)\b/i;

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

export function isDocumentaryContent(item: CatalogItem): boolean {
  if (isStudyContent(item) || isLiveTvContent(item) || isAudioContent(item) || isNonCinemaJunkOrPromo(item)) {
    return false;
  }
  return DOC_REGEX.test(haystack(item));
}

export function isCinemaMovieContent(item: CatalogItem): boolean {
  if (
    isStudyContent(item) ||
    isLiveTvContent(item) ||
    isAudioContent(item) ||
    isShortsContent(item) ||
    isKidsContent(item) ||
    isNightStoryContent(item) ||
    isNonCinemaJunkOrPromo(item)
  ) {
    return false;
  }
  if (item.sourceType !== "VOD" && item.sourceType !== "YOUTUBE") return false;
  return true;
}

export function isRecentPositiveMovie(item: CatalogItem): boolean {
  if (!isCinemaMovieContent(item)) return false;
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
  /\b(comedy|chaplin|charlie\s+chaplin|mr\.?\s*bean|buster\s+keaton|three\s+stooges|laurel\s*(?:&|and)\s*hardy|slapstick|chhakka\s+panja|sherpa\s+dai|harold\s+lloyd|funny|humour|humor|satire|parody|sitcom|stand-?up)\b/i;

export function isComedyContent(item: CatalogItem): boolean {
  return COMEDY_RE.test(
    `${item.id} ${item.name} ${item.category} ${item.genresCsv} ${item.seriesTitle || ""}`
  );
}

export type CinemaSubTab =
  | "ALL"
  | "MOVIES"
  | "COMEDY"
  | "SOUTH_DUB"
  | "SERIES"
  | "PAK_DRAMA"
  | "K_DRAMA"
  | "DOCUMENTARIES"
  | "CLASSIC"
  | "RANKINGS";

export function matchesCinemaSubTab(item: CatalogItem, tab: CinemaSubTab): boolean {
  if (tab === "RANKINGS") return false;
  if (!isCinemaMovieContent(item)) return false;
  switch (tab) {
    case "MOVIES":
      return !isSeriesContent(item) && !isDocumentaryContent(item);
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
    case "DOCUMENTARIES":
      return isDocumentaryContent(item);
    case "CLASSIC":
      return item.releaseYear > 0 && item.releaseYear < 2005;
    case "ALL":
    default:
      return true;
  }
}

export function buildCategoryLabel(item: CatalogItem): string {
  if (isStudyContent(item)) return "Open Course";
  if (isSportsContent(item)) return "Sports";
  if (isSouthHindiDubContent(item)) return "South Hindi Dub";
  if (isPakistaniDramaContent(item)) return "Pakistani Drama";
  if (isKDramaContent(item)) return "K-Drama";
  if (isDocumentaryContent(item)) return "Documentary";
  if (isKidsContent(item)) return "Kids";
  if (isSeriesContent(item)) return "Series";
  return item.category || "Entertainment";
}
