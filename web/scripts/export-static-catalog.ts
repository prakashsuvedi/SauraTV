import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";
import {
  CURATED_NEPALI_RECENT_TOP,
  generateRollingEpg,
  loadCuratedCinemaRankings,
  loadVerifiedCatalog,
  type CatalogItem,
} from "../server/catalogLoader.js";
import {
  curatedRecentAcclaimedMoviesAndSeries,
  starterOpenEducationAndVaults,
} from "../server/globalRadarAndVaults.js";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const publicDir = path.resolve(__dirname, "../public");
const outputFile = path.join(publicDir, "static-catalog.json");

const BAD_LOGO_RE =
  /lyngsat\.com\/logo\/|images\.icc-cricket\.com|6-4K00Hb1x0|archive\.org\/services\/img\/Charade_1963_restored/i;

function sanitizeItem(item: CatalogItem): CatalogItem {
  const logo = (item.logoUrl || "").trim();
  const cleanLogo = logo && !BAD_LOGO_RE.test(logo) ? logo : "";
  return cleanLogo === item.logoUrl ? item : { ...item, logoUrl: cleanLogo };
}

function qualityRank(a: CatalogItem, b: CatalogItem): number {
  const aFeat = a.isFeatured ? 1 : 0;
  const bFeat = b.isFeatured ? 1 : 0;
  if (aFeat !== bFeat) return bFeat - aFeat;
  const aLogo = a.logoUrl ? 1 : 0;
  const bLogo = b.logoUrl ? 1 : 0;
  if (aLogo !== bLogo) return bLogo - aLogo;
  return (
    (b.criticPositivePct ?? 0) - (a.criticPositivePct ?? 0) ||
    b.ratingScore - a.ratingScore ||
    b.reviewCount - a.reviewCount
  );
}

const base = loadVerifiedCatalog();
const vaults = starterOpenEducationAndVaults();
const merged = new Map<string, CatalogItem>();
for (const item of base) merged.set(item.id, sanitizeItem(item));
for (const v of vaults) {
  if (!merged.has(v.id)) merged.set(v.id, sanitizeItem(v));
}

const allItems = Array.from(merged.values());

// Build a deeply balanced Live TV set across countries and categories so users see rich choice.
const liveAll = allItems.filter((i) => i.sourceType === "LIVE_TV").sort(qualityRank);
const livePicked = new Map<string, CatalogItem>();

const pushLive = (subset: CatalogItem[], max: number) => {
  let added = 0;
  for (const ch of subset) {
    if (livePicked.has(ch.id)) continue;
    livePicked.set(ch.id, ch);
    added += 1;
    if (added >= max) break;
  }
};

// Priority countries & languages
pushLive(liveAll.filter((c) => c.countryCode === "np" || c.language.toLowerCase().includes("nepali")), 60);
pushLive(liveAll.filter((c) => c.countryCode === "in"), 220);
pushLive(liveAll.filter((c) => c.countryCode === "us"), 140);
pushLive(liveAll.filter((c) => c.countryCode === "gb"), 45);
// Category balance across global broadcasters
for (const cat of ["News", "Sports", "Movies", "Entertainment", "Music", "Devotional", "Kids", "Comedy", "Infotainment"]) {
  pushLive(liveAll.filter((c) => c.category.toLowerCase() === cat.toLowerCase()), 75);
}
// Fill up to 900 total Live TV channels with highest quality & valid logos
pushLive(liveAll, Math.max(0, 900 - livePicked.size));

const selectedByOtherType = (sourceType: string, max: number) =>
  allItems
    .filter((i) => i.sourceType === sourceType)
    .sort(qualityRank)
    .slice(0, max);

const selectedItems: CatalogItem[] = [
  ...Array.from(livePicked.values()),
  ...selectedByOtherType("VOD", 320),
  ...selectedByOtherType("YOUTUBE", 280),
  ...selectedByOtherType("TIKTOK", 80),
  ...selectedByOtherType("RADIO_FM", 160),
  ...selectedByOtherType("PODCAST", 120),
];

const finalMap = new Map<string, CatalogItem>();
for (const item of selectedItems) finalMap.set(item.id, item);
// Always include open edu vaults & world classics
for (const v of vaults) finalMap.set(v.id, sanitizeItem(v));
const finalItems = Array.from(finalMap.values());

const payload = {
  generatedAt: new Date().toISOString(),
  items: finalItems,
  freeVaults: vaults.map(sanitizeItem),
  rankings: loadCuratedCinemaRankings(),
  nepaliRecentTop: CURATED_NEPALI_RECENT_TOP,
  radar: curatedRecentAcclaimedMoviesAndSeries(),
  epg: generateRollingEpg(Array.from(livePicked.values()).slice(0, 140)),
};

fs.mkdirSync(publicDir, { recursive: true });
fs.writeFileSync(outputFile, JSON.stringify(payload));
const byType: Record<string, number> = {};
for (const i of finalItems) byType[i.sourceType] = (byType[i.sourceType] || 0) + 1;
console.log(
  `Exported static-catalog.json (${finalItems.length} items, ${JSON.stringify(byType)}, ${payload.radar.length} radar, ${payload.epg.length} epg)`
);
