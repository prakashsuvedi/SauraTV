import type { CatalogItem } from "../types";

const STUDY_REGEX =
  /\b(mit\s+\d|mit\s+ocw|opencourseware|nptel|iit\b|stanford|harvard|coursera|khan\s+academy|ted-ed|lecture|course|tutorial|syllabus|linear\s+algebra|algorithms?|machine\s+learning|calculus|physics\s+lecture|exam\s+prep|study\s*&\s*open\s*courses|study\s+group|classroom|university\s+lecture|professor)\b/i;

const KIDS_REGEX =
  /\b(kids?|cartoon|animation|animated|nursery|rhymes?|motu|patlu|mr\s*bean|peppa|chhota\s*bheem|doraemon|tom\s*(?:&|and)\s*jerry|disney\s*junior|nick\s*jr|pogo|cartoon\s*network|disney\s*channel|family\s*animation|bedtime|bal\s*katha|panchatantra|fairy\s*tale)\b/i;

const DOC_REGEX =
  /\b(documentary|documentaries|nasa|cosmos|science|wildlife|history|nature|planet\s*earth|space|astronomy|biography|national\s+geographic|nat\s*geo|discovery|dw\s+documentary|pbs|nova)\b/i;

const SHORTS_REGEX = /\b(shorts?|reels?|tiktok|clip|teaser|promo|highlights?)\b/i;

const TRAILER_OR_PROMO_REGEX = /\b(official\s+trailer|teaser\s+trailer|available\s+on\s+dgo)\b/i;

function haystack(item: CatalogItem): string {
  return `${item.name} ${item.category} ${item.genresCsv} ${item.sourceOrigin} ${item.creatorHandle}`.toLowerCase();
}

export function isStudyContent(item: CatalogItem): boolean {
  if (item.editorialSlot === "STUDY_FEATURED") return true;
  if (item.category.toLowerCase().includes("study") || item.category.toLowerCase().includes("education")) {
    return true;
  }
  return STUDY_REGEX.test(haystack(item));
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
  if (isStudyContent(item) || isAudioContent(item)) return false;
  if (item.maturityRating === "PG-13" || item.maturityRating === "TV-14") return false;
  return KIDS_REGEX.test(haystack(item));
}

export function isSeriesContent(item: CatalogItem): boolean {
  if (isStudyContent(item) || isLiveTvContent(item) || isAudioContent(item)) return false;
  if (item.seriesId) return true;
  const hay = `${item.name} ${item.category} ${item.genresCsv}`.toLowerCase();
  return /\b(season\s*\d|s\d+\s*e\d+|episode\s*\d|ep\.?\s*\d+|web\s*series)\b/i.test(hay);
}

export function isDocumentaryContent(item: CatalogItem): boolean {
  if (isStudyContent(item) || isLiveTvContent(item) || isAudioContent(item)) return false;
  return DOC_REGEX.test(haystack(item));
}

export function isCinemaMovieContent(item: CatalogItem): boolean {
  if (isStudyContent(item) || isLiveTvContent(item) || isAudioContent(item) || isShortsContent(item)) {
    return false;
  }
  if (TRAILER_OR_PROMO_REGEX.test(item.name)) return false;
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

export type CinemaSubTab =
  | "ALL"
  | "MOVIES"
  | "SERIES"
  | "DOCUMENTARIES"
  | "CLASSIC"
  | "RANKINGS";

export function matchesCinemaSubTab(item: CatalogItem, tab: CinemaSubTab): boolean {
  if (tab === "RANKINGS") return false;
  if (!isCinemaMovieContent(item)) return false;
  switch (tab) {
    case "MOVIES":
      return !isSeriesContent(item) && !isDocumentaryContent(item);
    case "SERIES":
      return isSeriesContent(item);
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
  if (isDocumentaryContent(item)) return "Documentary";
  if (isKidsContent(item)) return "Kids";
  if (isSeriesContent(item)) return "Series";
  return item.category || "Entertainment";
}
