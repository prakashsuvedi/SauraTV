import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";
import {
  getCuratedLogicalPlaylists,
  getCuratedShortFilms,
  SERIES_KIND_OVERRIDES,
  SERIES_SEASON_LABELS,
} from "../server/curatedPlaylists.js";
import { groupSeriesShows, computeValueScore, equalQuotaBlend } from "./valueEngine.js";
import type { CatalogItem, HomeShard, SeriesShowGroup, CatalogMeta, RegionPillar, SeriesKind } from "../src/types.js";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const dataDir = path.resolve(__dirname, "../public/data");
const expandedCatalogPath = path.resolve(__dirname, "../server/data/expandedVerifiedCatalog.json");

interface ExpandedCatalogFile {
  generatedAt: string;
  movies: CatalogItem[];
  episodes: CatalogItem[];
  study: CatalogItem[];
  kids: CatalogItem[];
  shorts: CatalogItem[];
  live: CatalogItem[];
  seriesMeta: Record<string, { kind: SeriesKind; seasonLabel: string }>;
}

const BANNED_RE = /\b(child\s+molester|pedophil|incest|bestiality|snuff|porn|xxx|erotic)\b/i;
const CINEMA_CLIP_JUNK_RE = /(#shorts|\bcomedy\s+scene\b|कॉमेडी\s+सीन|मजेदार\s+कॉमेडी|आई\s+लव\s+यू\s+टीचर|फटे\s+पन्नो|मेले\s+लगाने|do\s+ka\s+tadka|watch\s+#mahaan)/i;
const MOVIE_TRAILER_LEAK_RE = /\b(official\s+(?:nasa\+?\s+)?trailer|teaser\s+trailer|official\s+teaser)\b/i;
const NON_STUDY_PODCAST_IDS = new Set([
  "pod_3affe448b302",
  "pod_295560578007",
  "pod_ef30c37d73ed",
  "pod_7cf4373fb1d4",
]);

const LIVE_COUNTRY_ORDER: Record<string, number> = {
  np: 0,
  in: 1,
  us: 2,
  gb: 3,
  pk: 4,
};

function liveCategoryRank(raw: string): number {
  const c = (raw || "").toLowerCase();
  if (c.includes("news")) return 0;
  if (c.includes("movie") || c.includes("classic") || c.includes("cinema")) return 1;
  if (c.includes("music") || c.includes("song")) return 2;
  if (c.includes("entertain") || c.includes("comedy") || c.includes("series") || c.includes("general")) return 3;
  if (c.includes("sport")) return 4;
  if (c.includes("infotain") || c.includes("doc") || c.includes("science") || c.includes("culture")) return 5;
  if (c.includes("kid") || c.includes("animat") || c.includes("cartoon")) return 6;
  if (c.includes("devotion") || c.includes("spirit") || c.includes("relig")) return 7;
  return 8;
}

function normUrl(url?: string): string {
  return (url || "").trim().toLowerCase().replace(/\/+$/, "");
}

function readJson<T>(name: string): T {
  return JSON.parse(fs.readFileSync(path.join(dataDir, name), "utf8")) as T;
}

function writeJson(name: string, data: unknown): void {
  fs.writeFileSync(path.join(dataDir, name), JSON.stringify(data));
}

function isBanned(item: CatalogItem): boolean {
  return item.id === "ia_CHILD" || BANNED_RE.test(`${item.id} ${item.name} ${item.description || ""}`);
}

function assignDocumentaryPlaylist(item: CatalogItem): CatalogItem {
  if (item.seriesId) return item;
  const hay = `${item.id} ${item.name} ${item.category} ${item.sourceOrigin} ${item.genresCsv}`.toLowerCase();
  if (/^(ytrss_.*|yt_dw_.*|yt_nasa_.*|arc_nasa.*|arc_issv.*|arc_apol.*|arc_sts-.*|arc_svs-.*)/i.test(item.id)) {
    if (/dw\s+documentary|yt_dw_/i.test(hay)) {
      return {
        ...item,
        seriesId: "doc_dw_world",
        seriesTitle: "DW Documentary — World Affairs & Society",
        category: "Documentary",
        durationLabel: item.durationLabel === "Full Feature" ? "Documentary" : item.durationLabel,
        seasonNumber: 1,
      };
    }
    if (/national\s+geographic|nat\s*geo/i.test(hay)) {
      return {
        ...item,
        seriesId: "doc_natgeo_earth",
        seriesTitle: "National Geographic — Nature & History",
        category: "Documentary",
        durationLabel: item.durationLabel === "Full Feature" ? "Documentary" : item.durationLabel,
        seasonNumber: 1,
      };
    }
    if (/nasa|artemis|apollo|spacewalk|galaxy|james\s+webb|moon|orbit/i.test(hay)) {
      return {
        ...item,
        seriesId: "doc_space_nasa",
        seriesTitle: "NASA Missions & Space Exploration",
        category: "Documentary",
        durationLabel: item.durationLabel === "Full Feature" ? "Documentary" : item.durationLabel,
        seasonNumber: 1,
      };
    }
  }
  return item;
}

function dedupeByStreamUrl(items: CatalogItem[]): CatalogItem[] {
  const seenUrls = new Set<string>();
  const out: CatalogItem[] = [];
  for (const item of items) {
    const u = normUrl(item.streamUrl);
    if (u && seenUrls.has(u)) continue;
    if (u) seenUrls.add(u);
    out.push(item);
  }
  return out;
}

function run() {
  const cinemaShard = readJson<{ generatedAt: string; items: CatalogItem[]; rankings: unknown[]; nepaliRecentTop: unknown[] }>("cinema.json");
  const seriesShard = readJson<{ generatedAt: string; shows: SeriesShowGroup[] }>("series.json");
  const studyShard = readJson<{ generatedAt: string; items: CatalogItem[] }>("study.json");
  const kidsShard = readJson<{ generatedAt: string; items: CatalogItem[] }>("kids.json");
  const liveShard = readJson<{ generatedAt: string; items: CatalogItem[] }>("live.json");
  const homeShard = readJson<HomeShard>("home.json");
  const metaShard = readJson<CatalogMeta>("meta.json");

  const expanded: ExpandedCatalogFile = fs.existsSync(expandedCatalogPath)
    ? (JSON.parse(fs.readFileSync(expandedCatalogPath, "utf8")) as ExpandedCatalogFile)
    : { generatedAt: "", movies: [], episodes: [], study: [], kids: [], shorts: [], live: [], seriesMeta: {} };

  const logicalPlaylists = getCuratedLogicalPlaylists().map((i) => ({
    ...i,
    valueScore: computeValueScore(i),
  }));
  const shortFilms = [
    ...getCuratedShortFilms(),
    ...(expanded.shorts || []),
  ].map((i) => ({
    ...i,
    valueScore: i.valueScore || computeValueScore(i),
  }));

  // 1. Clean cinema.json: remove banned items, #shorts/scene clip junk, and leaked trailers (route science trailers into study.json), normalize fake "Full Feature" labels, dedupe URLs & duplicate archive titles
  const routedTrailersToStudy: CatalogItem[] = [];
  const cleanedCinema = cinemaShard.items
    .filter((i) => !isBanned(i))
    .filter((i) => !CINEMA_CLIP_JUNK_RE.test(`${i.name}`))
    .filter((i) => {
      if (MOVIE_TRAILER_LEAK_RE.test(`${i.name}`)) {
        routedTrailersToStudy.push({
          ...i,
          category: "Science",
          durationLabel: "Official Trailer",
        });
        return false;
      }
      return true;
    })
    .map((i) => {
      const assigned = assignDocumentaryPlaylist(i);
      if (assigned.id === "vault_archive_charade_1963" && !assigned.posterUrl && !assigned.logoUrl) {
        return {
          ...assigned,
          logoUrl: "https://archive.org/services/img/Charade_1953",
          posterUrl: "https://archive.org/services/img/Charade_1953",
        };
      }
      if (assigned.durationLabel === "Full Feature" && /^ytrss_/.test(assigned.id)) {
        return {
          ...assigned,
          durationLabel: assigned.category.toLowerCase().includes("doc") ? "Documentary" : "Movie Clip / Feature",
        };
      }
      return assigned;
    });

  // Put curated short films & logical playlists BEFORE loose scraped items so dedupe keeps the richest record!
  const curatedCinemaFirst: CatalogItem[] = [];
  for (const sf of shortFilms) curatedCinemaFirst.push(sf);
  for (const ep of logicalPlaylists) {
    if (ep.seriesId?.startsWith("track_")) continue;
    if (ep.seriesId && /^series_(moomin|tom_and_jerry|ben_10)/.test(ep.seriesId)) continue;
    // Keep doc_first_movie_e02/e03 in series.json (skip duplicate URL in raw cinema pool since short_* covers them)
    if (ep.id === "doc_first_movie_e02" || ep.id === "doc_first_movie_e03") continue;
    curatedCinemaFirst.push(ep);
  }
  const cinemaMap = new Map<string, CatalogItem>();
  for (const i of curatedCinemaFirst) cinemaMap.set(i.id, i);
  for (const i of expanded.movies || []) {
    if (!isBanned(i) && !cinemaMap.has(i.id)) cinemaMap.set(i.id, i);
  }
  for (const i of expanded.episodes || []) {
    if (!isBanned(i) && i.seriesId?.startsWith("doc_") && !cinemaMap.has(i.id)) {
      cinemaMap.set(i.id, i);
    }
  }
  for (const i of cleanedCinema) {
    if (!cinemaMap.has(i.id)) cinemaMap.set(i.id, i);
  }

  // Dedupe by streamUrl AND drop duplicate archive mirror of Charade (vault_archive_charade_1963 already kept first)
  const dedupedCinema = dedupeByStreamUrl(Array.from(cinemaMap.values())).filter((item, _idx, arr) => {
    if (item.id === "arc_Charade_1953" && arr.some((x) => x.id === "vault_archive_charade_1963")) {
      return false;
    }
    return true;
  });

  const docCounters: Record<string, number> = {};
  for (const item of dedupedCinema) {
    if (item.seriesId && item.seriesId.startsWith("doc_") && !item.episodeNumber) {
      docCounters[item.seriesId] = (docCounters[item.seriesId] || 0) + 1;
      item.episodeNumber = docCounters[item.seriesId];
    }
  }

  // 2. Rebuild study.json: AI & Networking tracks first, purge leaked Comedy/News/Leisure podcasts, clean fake "Full Feature" on TED Talks, dedupe URLs
  const studyCandidates: CatalogItem[] = [];
  for (const ep of logicalPlaylists) {
    if (ep.seriesId?.startsWith("track_")) studyCandidates.push(ep);
  }
  for (const i of studyShard.items) {
    if (isBanned(i)) continue;
    if (NON_STUDY_PODCAST_IDS.has(i.id)) continue;
    if (i.durationLabel === "Full Feature") {
      studyCandidates.push({
        ...i,
        durationLabel: /ted/i.test(`${i.id} ${i.name}`) ? "TED Talk" : "Lecture",
      });
    } else {
      studyCandidates.push(i);
    }
  }
  for (const ep of expanded.study || []) {
    if (!isBanned(ep)) studyCandidates.push(ep);
  }
  for (const tr of routedTrailersToStudy) studyCandidates.push(tr);
  const finalStudyItems = dedupeByStreamUrl(studyCandidates);

  // 3. Rebuild kids.json with Moomin 90s, Tom & Jerry, Ben 10, and expanded kids series
  const kidsCandidates: CatalogItem[] = [];
  for (const ep of logicalPlaylists) {
    if (ep.seriesId && /^series_(moomin|tom_and_jerry|ben_10)/.test(ep.seriesId)) {
      kidsCandidates.push(ep);
    }
  }
  for (const ep of expanded.kids || []) {
    if (!isBanned(ep)) kidsCandidates.push(ep);
  }
  for (const i of kidsShard.items) {
    if (!isBanned(i)) kidsCandidates.push(i);
  }
  const finalKidsItems = dedupeByStreamUrl(kidsCandidates);

  // 4. Dedupe & sort live.json logically: Country First (Nepal, India, US, UK, Pakistan, Global/Other) -> Category Order
  const finalLiveItems = dedupeByStreamUrl(
    [...liveShard.items, ...(expanded.live || [])].filter((i) => !isBanned(i))
  ).sort((a, b) => {
    const ca = LIVE_COUNTRY_ORDER[(a.countryCode || "").toLowerCase()] ?? 10;
    const cb = LIVE_COUNTRY_ORDER[(b.countryCode || "").toLowerCase()] ?? 10;
    if (ca !== cb) return ca - cb;
    if (ca === 10 && cb === 10) {
      const cn = (a.countryName || "").localeCompare(b.countryName || "");
      if (cn !== 0) return cn;
    }
    const ra = liveCategoryRank(a.category);
    const rb = liveCategoryRank(b.category);
    if (ra !== rb) return ra - rb;
    return (b.valueScore || 0) - (a.valueScore || 0) || a.name.localeCompare(b.name);
  });

  // 5. Dedupe radio.json by streamUrl and keep episodes in audioStories/podcasts strictly newest-first
  const radioPath = path.join(dataDir, "radio.json");
  let finalRadioCount = 0;
  if (fs.existsSync(radioPath)) {
    const radioShard = readJson<{ generatedAt: string; items: CatalogItem[] }>("radio.json");
    const dedupedRadio = dedupeByStreamUrl((radioShard.items || []).filter((i) => !isBanned(i)));
    finalRadioCount = dedupedRadio.length;
    writeJson("radio.json", { ...radioShard, generatedAt: new Date().toISOString(), items: dedupedRadio });
  }
  const audioStoriesPath = path.join(dataDir, "audioStories.json");
  if (fs.existsSync(audioStoriesPath)) {
    const audioStories = readJson<{ generatedAt: string; shows: Array<{ episodes: Array<{ publishedAtIso?: string }> }> }>("audioStories.json");
    for (const sh of audioStories.shows || []) {
      sh.episodes = [...(sh.episodes || [])].sort(
        (a, b) => (Date.parse(b.publishedAtIso || "") || 0) - (Date.parse(a.publishedAtIso || "") || 0)
      );
    }
    writeJson("audioStories.json", audioStories);
  }
  const podcastsPath = path.join(dataDir, "podcasts.json");
  if (fs.existsSync(podcastsPath)) {
    const pods = readJson<{ generatedAt: string; shows: Array<{ episodes: Array<{ publishedAtIso?: string }> }> }>("podcasts.json");
    for (const sh of pods.shows || []) {
      sh.episodes = [...(sh.episodes || [])].sort(
        (a, b) => (Date.parse(b.publishedAtIso || "") || 0) - (Date.parse(a.publishedAtIso || "") || 0)
      );
    }
    writeJson("podcasts.json", pods);
  }

  // 6. Rebuild series.json with ALL shows (Devotional, Crime, Horror, Comedy, Kids, Early Cinema, Documentaries, Learning Tracks)
  const allSeriesEpisodes: CatalogItem[] = [];
  const seenEpIds = new Set<string>();
  const pushEp = (ep: CatalogItem) => {
    if (isBanned(ep) || !ep.seriesId || seenEpIds.has(ep.id)) return;
    let normalizedEp = ep;
    if ((ep.seriesId === "series_crime_patrol" || ep.seriesId === "series_savdhaan_india") && (!ep.seasonNumber || ep.seasonNumber < 2000)) {
      const year = ep.releaseYear && ep.releaseYear >= 2020 ? ep.releaseYear : 2026;
      normalizedEp = { ...ep, seasonNumber: year };
    } else if (ep.seriesId === "series_ramayan_tilak" && ep.id.includes("_x_") && ep.seasonNumber === 1) {
      normalizedEp = { ...ep, seasonNumber: 2 };
    }
    seenEpIds.add(normalizedEp.id);
    allSeriesEpisodes.push(normalizedEp);
  };

  for (const ep of logicalPlaylists) {
    if (ep.seriesId) pushEp(ep);
  }
  for (const show of seriesShard.shows) {
    for (const ep of show.episodes || []) {
      // Prevent duplicating doc_civ_e04 inside doc_natgeo_earth
      if (ep.id === "ytrss_us_MZBRKgoB6Mo") continue;
      pushEp({ ...ep, seriesId: ep.seriesId || show.seriesId, seriesTitle: ep.seriesTitle || show.title });
    }
  }
  for (const ep of [...(expanded.episodes || []), ...(expanded.kids || []), ...(expanded.study || [])]) {
    if (ep.seriesId) pushEp(ep);
  }
  for (const item of dedupedCinema) {
    if (item.seriesId) pushEp(item);
  }

  // Merge expanded series metadata (kinds + season labels)
  const mergedSeasonLabels: Record<string, string> = { ...SERIES_SEASON_LABELS };
  const mergedKindOverrides: Record<string, SeriesKind> = { ...SERIES_KIND_OVERRIDES };
  for (const [sid, meta] of Object.entries(expanded.seriesMeta || {})) {
    if (!mergedSeasonLabels[sid] && meta.seasonLabel) mergedSeasonLabels[sid] = meta.seasonLabel;
    if (!mergedKindOverrides[sid] && meta.kind) mergedKindOverrides[sid] = meta.kind;
  }

  const rebuiltShows = groupSeriesShows(allSeriesEpisodes, {
    seasonLabelsMap: mergedSeasonLabels,
    kindOverrides: mergedKindOverrides,
  });

  // Guarantee contiguous 1..N episode numbering inside every show (prevents gaps after dedupe)
  for (const show of rebuiltShows) {
    show.episodes = show.episodes
      .sort((a, b) => (a.seasonNumber || 1) - (b.seasonNumber || 1) || (a.episodeNumber || 9999) - (b.episodeNumber || 9999))
      .map((ep, idx) => ({ ...ep, episodeNumber: idx + 1 }));
    show.episodeCount = show.episodes.length;
  }

  const kindPriority: Record<string, number> = {
    DEVOTIONAL_EPIC: 0,
    CLASSIC_COMEDY: 1,
    CRIME_ANTHOLOGY: 2,
    HORROR_ANTHOLOGY: 3,
    KIDS_SERIES: 4,
    DRAMA_SERIES: 5,
    EARLY_CINEMA_DOC: 6,
    DOCUMENTARY_SERIES: 7,
    LEARNING_TRACK: 8,
  };
  rebuiltShows.sort((a, b) => {
    const pa = kindPriority[a.seriesKind || "DRAMA_SERIES"] ?? 9;
    const pb = kindPriority[b.seriesKind || "DRAMA_SERIES"] ?? 9;
    if (pa !== pb) return pa - pb;
    return b.valueScore - a.valueScore;
  });

  // 7. Build STRICTLY CLEAN, NON-REDUNDANT Home shard (zero cross-shelf duplicates, zero mixed types!)
  const balancedLiveHome = equalQuotaBlend(
    finalLiveItems,
    (ch): RegionPillar => {
      if (ch.regionPillar) return ch.regionPillar;
      const cc = (ch.countryCode || "").toLowerCase();
      if (cc === "np") return "NEPAL";
      if (cc === "in") return "INDIA";
      if (["us", "gb", "ca", "au"].includes(cc)) return "WEST";
      return "GLOBAL";
    },
    (ch) => ch.valueScore || 50,
    16
  );

  // Strict movie classifier: NO Live TV, NO Radio, NO Podcasts, NO NASA clips, NO trailers, NO loose TV episode spam, NO kids cartoons
  const isStrictMovie = (i: CatalogItem): boolean => {
    if (i.sourceType === "LIVE_TV" || i.sourceType === "RADIO_FM" || i.sourceType === "PODCAST") return false;
    if (i.seriesId && !i.id.startsWith("short_")) return false;
    if (MOVIE_TRAILER_LEAK_RE.test(i.name)) return false;
    if (/\b(episode|ep\s*\.?\s*\d+|part\s+\d+|full\s+ep|season\s+\d+|nasa|artemis|spacewalk|trailer|teaser|lecture|course|tutorial|step\s+\d+|marathon|compilation)\b/i.test(i.name)) return false;
    const cat = (i.category || "").toLowerCase();
    if (/(kid|cartoon|anim|news|sport|study|science|doc|radio|podcast|short\s*film|devotion)/i.test(cat)) return false;
    return true;
  };

  const moviePool = [...dedupedCinema]
    .filter((i) => !isBanned(i) && isStrictMovie(i))
    .sort((a, b) => (b.valueScore || 0) - (a.valueScore || 0));

  const usedHomeIds = new Set<string>();
  const usedHomeTitles = new Set<string>();
  const takeUnique = (candidates: CatalogItem[], limit: number): CatalogItem[] => {
    const out: CatalogItem[] = [];
    for (const item of candidates) {
      if (out.length >= limit) break;
      const tk = (item.name || "").toLowerCase().replace(/[^a-z0-9]+/g, "");
      if (usedHomeIds.has(item.id) || usedHomeTitles.has(tk)) continue;
      usedHomeIds.add(item.id);
      usedHomeTitles.add(tk);
      out.push(item);
    }
    return out;
  };

  // Hero: 6 distinct balanced highest-value feature films (NP, IN, West, Global — zero news/NASA/episodes!)
  const balancedMovieHero = equalQuotaBlend(
    moviePool.filter((m) => Boolean(m.backdropUrl || m.posterUrl || m.logoUrl)),
    (m): RegionPillar => {
      if (m.regionPillar) return m.regionPillar;
      const cc = (m.countryCode || "").toLowerCase();
      if (cc === "np") return "NEPAL";
      if (cc === "in") return "INDIA";
      if (["us", "gb", "ca", "au"].includes(cc)) return "WEST";
      return "GLOBAL";
    },
    (m) => m.valueScore || 50,
    6
  );
  const cleanHero = takeUnique(balancedMovieHero, 6);

  // Acclaimed Movies (powers Top 10 on Home): strictly distinct from Hero
  const cleanAcclaimedMovies = takeUnique(
    moviePool.filter((m) => !usedHomeIds.has(m.id)),
    16
  );

  // Fresh Drops (strictly distinct from Hero & Top 10 — prioritizes verified Short Films + fresh cinema)
  const freshPool = [
    ...shortFilms,
    ...moviePool.filter((m) => !usedHomeIds.has(m.id)).sort((a, b) => (b.releaseYear || 0) - (a.releaseYear || 0)),
  ];
  const cleanFreshDrops = takeUnique(freshPool, 14);

  // Kids Picks: 1 clean representative card per distinct series/franchise (never 5 Moomin episodes back to back!)
  const seenKidsSeries = new Set<string>();
  const cleanKidsPicks: CatalogItem[] = [];
  for (const item of finalKidsItems) {
    if (cleanKidsPicks.length >= 12) break;
    const key = item.seriesId || item.name.toLowerCase().replace(/[^a-z0-9]+/g, "").slice(0, 18);
    if (seenKidsSeries.has(key)) continue;
    seenKidsSeries.add(key);
    cleanKidsPicks.push(item);
  }

  // Study Picks: 1 clean Step-1 card per Learning Track + distinct university lectures (never 7 AI modules in a row!)
  const seenStudySeries = new Set<string>();
  const cleanStudyPicks: CatalogItem[] = [];
  for (const item of finalStudyItems) {
    if (cleanStudyPicks.length >= 12) break;
    if (item.seriesId) {
      if (seenStudySeries.has(item.seriesId)) continue;
      if ((item.episodeNumber || 1) !== 1 && finalStudyItems.some((x) => x.seriesId === item.seriesId && x.episodeNumber === 1)) continue;
      seenStudySeries.add(item.seriesId);
    }
    cleanStudyPicks.push(item);
  }

  const nowIso = new Date().toISOString();
  const nextHome: HomeShard = {
    ...homeShard,
    generatedAt: nowIso,
    hero: cleanHero,
    acclaimedMovies: cleanAcclaimedMovies,
    freshDrops: cleanFreshDrops,
    studyPicks: cleanStudyPicks,
    kidsPicks: cleanKidsPicks,
    liveBroadcasts: balancedLiveHome,
    topSeries: rebuiltShows.slice(0, 22).map((s) => ({
      ...s,
      episodes: s.episodes.slice(0, 1),
    })),
  };

  const nextMeta: CatalogMeta = {
    ...metaShard,
    generatedAt: nowIso,
    counts: {
      ...metaShard.counts,
      live: finalLiveItems.length,
      cinema: dedupedCinema.length,
      study: finalStudyItems.length,
      kids: finalKidsItems.length,
      ...(finalRadioCount > 0 ? { radio: finalRadioCount } : {}),
      seriesShows: rebuiltShows.length,
      seriesEpisodes: rebuiltShows.reduce((acc, s) => acc + s.episodeCount, 0),
    },
  };

  writeJson("cinema.json", {
    ...cinemaShard,
    generatedAt: nowIso,
    items: dedupedCinema,
  });
  writeJson("study.json", { generatedAt: nowIso, items: finalStudyItems });
  writeJson("kids.json", { generatedAt: nowIso, items: finalKidsItems });
  writeJson("live.json", { generatedAt: nowIso, items: finalLiveItems });
  writeJson("series.json", {
    generatedAt: nowIso,
    shows: rebuiltShows,
  });
  writeJson("home.json", nextHome);
  writeJson("meta.json", nextMeta);

  console.log("Audit-hardened shards successfully:");
  console.log(`  live.json:    ${finalLiveItems.length} (deduped + Country->Category sorted; Home balanced: ${[...new Set(balancedLiveHome.map((x) => x.regionPillar))].join(",")})`);
  console.log(`  cinema.json:  ${dedupedCinema.length} (deduped + #shorts/clips purged + fake Full Feature cleaned)`);
  console.log(`  study.json:   ${finalStudyItems.length} (deduped + non-study pods removed + fake Full Feature cleaned)`);
  console.log(`  kids.json:    ${finalKidsItems.length} (deduped + official series first)`);
  console.log(`  series.json:  ${rebuiltShows.length} shows / ${nextMeta.counts.seriesEpisodes} episodes`);
}

run();
