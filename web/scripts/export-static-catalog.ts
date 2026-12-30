import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";
import {
  CURATED_NEPALI_RECENT_TOP,
  generateRollingEpg,
  loadCuratedCinemaRankings,
  loadVerifiedCatalog,
} from "../server/catalogLoader.js";
import {
  curatedRecentAcclaimedMoviesAndSeries,
  starterOpenEducationAndVaults,
} from "../server/globalRadarAndVaults.js";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const publicDir = path.resolve(__dirname, "../public");
const outputFile = path.join(publicDir, "static-catalog.json");

const base = loadVerifiedCatalog();
const vaults = starterOpenEducationAndVaults();
const merged = new Map<string, (typeof base)[number]>();
for (const item of base) merged.set(item.id, item);
for (const v of vaults) {
  if (!merged.has(v.id)) merged.set(v.id, v);
}

// Keep static GitHub Pages snapshot fast to download while covering every category.
const allItems = Array.from(merged.values());
const featuredFirst = [...allItems].sort((a, b) => {
  const af = a.isFeatured ? 1 : 0;
  const bf = b.isFeatured ? 1 : 0;
  if (af !== bf) return bf - af;
  return (b.criticPositivePct ?? 0) - (a.criticPositivePct ?? 0) || b.ratingScore - a.ratingScore;
});

const perTypeCap: Record<string, number> = {
  LIVE_TV: 220,
  VOD: 180,
  YOUTUBE: 140,
  TIKTOK: 60,
  RADIO_FM: 120,
  PODCAST: 100,
};
const counts: Record<string, number> = {};
const selectedItems = featuredFirst.filter((item) => {
  const key = item.sourceType;
  const current = counts[key] || 0;
  if (current >= (perTypeCap[key] ?? 100)) return false;
  counts[key] = current + 1;
  return true;
});

const payload = {
  generatedAt: new Date().toISOString(),
  items: selectedItems,
  freeVaults: vaults,
  rankings: loadCuratedCinemaRankings(),
  nepaliRecentTop: CURATED_NEPALI_RECENT_TOP,
  radar: curatedRecentAcclaimedMoviesAndSeries(),
  epg: generateRollingEpg(selectedItems.filter((i) => i.sourceType === "LIVE_TV").slice(0, 80)),
};

fs.mkdirSync(publicDir, { recursive: true });
fs.writeFileSync(outputFile, JSON.stringify(payload));
console.log(
  `Exported static-catalog.json (${selectedItems.length} items, ${payload.radar.length} radar, ${payload.epg.length} epg)`
);
