import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test from "node:test";
import { fileURLToPath } from "node:url";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const dataDir = path.resolve(__dirname, "../public/data");

function loadJson(name) {
  return JSON.parse(fs.readFileSync(path.join(dataDir, name), "utf8"));
}

test("Safety filter purges banned/unsafe entries from cinema, series, and home shards", () => {
  const cinema = loadJson("cinema.json");
  const series = loadJson("series.json");
  const home = loadJson("home.json");
  const banned = /ia_CHILD|child\s+molester/i;

  for (const item of cinema.items) {
    assert.ok(!banned.test(`${item.id} ${item.name}`), `Banned item found in cinema: ${item.id}`);
  }
  for (const show of series.shows) {
    for (const ep of show.episodes) {
      assert.ok(!banned.test(`${ep.id} ${ep.name}`), `Banned episode found in series: ${ep.id}`);
    }
  }
  for (const item of [...home.hero, ...home.acclaimedMovies]) {
    assert.ok(!banned.test(`${item.id} ${item.name}`), `Banned item found in home: ${item.id}`);
  }
});

test("Devotional epic series (Ramayan, Mahabharat, Shri Krishna) are organized episode-wise", () => {
  const { shows } = loadJson("series.json");
  const ramayan = shows.find((s) => s.seriesId === "series_ramayan_tilak");
  const mahabharat = shows.find((s) => s.seriesId === "series_mahabharat_brchopra");
  const krishna = shows.find((s) => s.seriesId === "series_shri_krishna_tilak");

  assert.ok(ramayan, "Ramayan series missing");
  assert.equal(ramayan.seriesKind, "DEVOTIONAL_EPIC");
  assert.equal(ramayan.seasonCount, 2);
  assert.ok(ramayan.episodeCount >= 13, `Expected >=13 Ramayan eps, got ${ramayan.episodeCount}`);
  const ramS1 = ramayan.episodes.filter((e) => e.seasonNumber === 1).map((e) => e.episodeNumber);
  assert.deepEqual(ramS1, [1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11]);

  assert.ok(mahabharat, "Mahabharat series missing");
  assert.equal(mahabharat.seriesKind, "DEVOTIONAL_EPIC");
  assert.ok(mahabharat.episodeCount >= 12, `Expected >=12 Mahabharat eps, got ${mahabharat.episodeCount}`);

  assert.ok(krishna, "Shri Krishna series missing");
  assert.equal(krishna.seriesKind, "DEVOTIONAL_EPIC");
  assert.ok(krishna.episodeCount >= 10, `Expected >=10 Shri Krishna eps, got ${krishna.episodeCount}`);
  assert.deepEqual(krishna.episodes.map((e) => e.episodeNumber), Array.from({ length: krishna.episodeCount }, (_, i) => i + 1));
});

test("Crime Patrol and Savdhaan India are organized year-wise and episode-wise", () => {
  const { shows } = loadJson("series.json");
  const cp = shows.find((s) => s.seriesId === "series_crime_patrol");
  const si = shows.find((s) => s.seriesId === "series_savdhaan_india");

  assert.ok(cp, "Crime Patrol missing");
  assert.equal(cp.seriesKind, "CRIME_ANTHOLOGY");
  const cpYears = [...new Set(cp.episodes.map((e) => e.seasonNumber))].sort();
  assert.deepEqual(cpYears, [2023, 2026, 2027]);
  assert.ok(cp.seasonLabels?.["2023"], "Missing 2023 label for Crime Patrol");

  assert.ok(si, "Savdhaan India missing");
  assert.equal(si.seriesKind, "CRIME_ANTHOLOGY");
  const siYears = [...new Set(si.episodes.map((e) => e.seasonNumber))].sort();
  assert.deepEqual(siYears, [2024, 2025, 2026]);
  assert.ok(si.seasonLabels?.["2024"], "Missing 2024 label for Savdhaan India");
});

test("Documentaries are grouped into thematic playlists without fake 'Full Feature' labels", () => {
  const { shows } = loadJson("series.json");
  const dw = shows.find((s) => s.seriesId === "doc_dw_world");
  const natgeo = shows.find((s) => s.seriesId === "doc_natgeo_earth");
  const nasa = shows.find((s) => s.seriesId === "doc_space_nasa");

  assert.ok(dw && dw.seriesKind === "DOCUMENTARY_SERIES" && dw.episodeCount >= 10);
  assert.ok(natgeo && natgeo.seriesKind === "DOCUMENTARY_SERIES" && natgeo.episodeCount >= 5);
  assert.ok(nasa && nasa.seriesKind === "DOCUMENTARY_SERIES" && nasa.episodeCount >= 5);
  for (const ep of [...dw.episodes, ...natgeo.episodes, ...nasa.episodes]) {
    assert.notEqual(ep.durationLabel, "Full Feature", `Misleading duration label on doc: ${ep.id}`);
  }
});

test("Comedy (TMKOC), Horror (Zee Horror Show, Aahat), and Kids (Moomin, Tom & Jerry, Ben 10) series exist", () => {
  const { shows } = loadJson("series.json");
  const tmkoc = shows.find((s) => s.seriesId === "series_tmkoc");
  const zee = shows.find((s) => s.seriesId === "series_zee_horror_show");
  const aahat = shows.find((s) => s.seriesId === "series_aahat");
  const moomin = shows.find((s) => s.seriesId === "series_moomin_90s");
  const tomJerry = shows.find((s) => s.seriesId === "series_tom_and_jerry");
  const ben10 = shows.find((s) => s.seriesId === "series_ben_10");

  assert.ok(tmkoc && tmkoc.seriesKind === "CLASSIC_COMEDY" && tmkoc.episodeCount >= 8);
  assert.ok(zee && zee.seriesKind === "HORROR_ANTHOLOGY" && zee.episodeCount >= 9);
  assert.ok(aahat && aahat.seriesKind === "HORROR_ANTHOLOGY" && aahat.episodeCount >= 8);
  assert.ok(moomin && moomin.seriesKind === "KIDS_SERIES" && moomin.episodeCount >= 8);
  assert.ok(tomJerry && tomJerry.seriesKind === "KIDS_SERIES" && tomJerry.episodeCount >= 8);
  assert.ok(ben10 && ben10.seriesKind === "KIDS_SERIES" && ben10.episodeCount >= 7);
});

test("Early Cinema, Ancient Civilizations, Inventions, AI & Networking tracks, and Short Films are structured", () => {
  const { shows } = loadJson("series.json");
  const cinema = loadJson("cinema.json");
  const study = loadJson("study.json");

  const firstMovies = shows.find((s) => s.seriesId === "doc_first_movies");
  const civs = shows.find((s) => s.seriesId === "doc_ancient_civilizations");
  const inventions = shows.find((s) => s.seriesId === "doc_inventions_science");
  const aiTrack = shows.find((s) => s.seriesId === "track_ai_ml");
  const netTrack = shows.find((s) => s.seriesId === "track_networking_cyber");
  const pyTrack = shows.find((s) => s.seriesId === "track_python_datascience");
  const mktTrack = shows.find((s) => s.seriesId === "track_digital_marketing");

  assert.ok(firstMovies && firstMovies.seriesKind === "EARLY_CINEMA_DOC" && firstMovies.episodeCount >= 6);
  assert.ok(civs && civs.seriesKind === "DOCUMENTARY_SERIES" && civs.episodeCount >= 8);
  assert.ok(inventions && inventions.seriesKind === "DOCUMENTARY_SERIES" && inventions.episodeCount >= 8);
  assert.ok(aiTrack && aiTrack.seriesKind === "LEARNING_TRACK" && aiTrack.episodeCount >= 7);
  assert.ok(netTrack && netTrack.seriesKind === "LEARNING_TRACK" && netTrack.episodeCount >= 6);
  assert.ok(pyTrack && pyTrack.seriesKind === "LEARNING_TRACK" && pyTrack.episodeCount >= 9);
  assert.ok(mktTrack && mktTrack.seriesKind === "LEARNING_TRACK" && mktTrack.episodeCount >= 6);
  assert.ok(cinema.items.filter((i) => i.id.startsWith("short_")).length >= 16);
  assert.ok(study.items.some((i) => i.seriesId === "track_ai_ml"));
  assert.ok(study.items.some((i) => i.seriesId === "track_networking_cyber"));
  assert.ok(study.items.some((i) => i.seriesId === "track_python_datascience"));
  assert.ok(study.items.some((i) => i.seriesId === "track_digital_marketing"));
});

test("Live TV shard is sorted Country First (np, in, us, gb, pk) before global channels", () => {
  const { items } = loadJson("live.json");
  assert.ok(items.length > 50);
  const rank = (cc) => {
    const idx = ["np", "in", "us", "gb", "pk"].indexOf((cc || "").toLowerCase());
    return idx >= 0 ? idx : 10;
  };
  for (let i = 1; i < items.length; i++) {
    assert.ok(
      rank(items[i - 1].countryCode) <= rank(items[i].countryCode),
      `Country order violated at index ${i}: ${items[i - 1].countryCode} before ${items[i].countryCode}`
    );
  }
});
