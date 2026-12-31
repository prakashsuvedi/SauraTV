import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test from "node:test";

const DATA_DIR = path.resolve(import.meta.dirname, "../public/data");

function readShard(name) {
  const full = path.join(DATA_DIR, `${name}.json`);
  return JSON.parse(fs.readFileSync(full, "utf8"));
}

test("Sharded catalog keeps Home boot payload compact (< 320 KB) and records healthy sources", () => {
  const homeBytes = fs.statSync(path.join(DATA_DIR, "home.json")).size;
  assert.ok(homeBytes < 320 * 1024, `home.json too large: ${homeBytes} bytes`);

  const meta = readShard("meta");
  assert.ok(meta.counts.live >= 400, "expected rich live TV catalog");
  assert.ok(meta.counts.cinema >= 200, "expected rich cinema catalog");
  assert.ok(meta.counts.seriesShows >= 10, "expected grouped series shows");
  assert.ok(meta.counts.podcastsShows >= 25, "expected organized podcast shows");
  assert.ok(meta.counts.podcastEpisodes >= 100, "expected playable podcast episodes");
  assert.ok(meta.counts.reviews >= 30, "expected real critic/press review items");
  assert.ok(meta.scoreStats.uniqueBuckets >= 20, "expected differentiated Value Score buckets");
  assert.ok(meta.scoreStats.max - meta.scoreStats.min >= 20, "expected wide Value Score spread");
});

test("Language normalization removes pseudo 'Global' language and balances all four region pillars", () => {
  const meta = readShard("meta");
  assert.equal(meta.byLanguage.Global || 0, 0, "Global pseudo-language must be eliminated");
  for (const pillar of ["NEPAL", "INDIA", "WEST", "GLOBAL"]) {
    assert.ok((meta.byRegion[pillar] || 0) > 0, `missing region pillar ${pillar}`);
  }
});

test("Nepali Live TV channels are canonicalized with zero duplicate entries", () => {
  const live = readShard("live");
  const np = live.items.filter((i) => i.regionPillar === "NEPAL" && i.sourceType === "LIVE_TV");
  assert.ok(np.length >= 6, `expected >= 6 Nepali live channels, got ${np.length}`);
  const keys = np.map((c) =>
    c.name
      .toLowerCase()
      .replace(/\b(hd|sd|fhd|uhd|4k|tv|live|news|channel|official)\b/g, "")
      .replace(/[^a-z0-9]/g, "")
  );
  const unique = new Set(keys);
  assert.equal(unique.size, keys.length, `found duplicate Nepali channels: ${np.map((x) => x.name).join(", ")}`);
});

test("Podcasts shard contains organized shows with direct HTTPS audio enclosures and real critic reviews have HTTPS URLs", () => {
  const podcasts = readShard("podcasts");
  assert.ok(podcasts.shows.length >= 25);
  let audioOk = 0;
  for (const show of podcasts.shows) {
    assert.ok(show.title && show.artworkUrl.startsWith("https://"), `invalid artwork on ${show.title}`);
    for (const ep of show.episodes) {
      assert.ok(ep.audioUrl.startsWith("https://"), `non-HTTPS audio url on ${ep.title}`);
      audioOk += 1;
    }
  }
  assert.ok(audioOk >= 100, `expected >= 100 direct HTTPS episodes, got ${audioOk}`);

  const reviews = readShard("reviews");
  assert.ok(reviews.items.length >= 30);
  for (const rev of reviews.items) {
    assert.ok(rev.url.startsWith("https://"), `non-HTTPS review URL: ${rev.url}`);
    assert.ok(rev.sourceName && rev.title && rev.publishedAtIso);
  }
});

test("Audio stories shard contains 30+ human-narrated shows with direct HTTPS MP3 enclosures and artwork", () => {
  const stories = readShard("audioStories");
  assert.ok(Array.isArray(stories.shows), "audioStories.shows must be an array");
  assert.ok(stories.shows.length >= 30, `expected >= 30 audio story shows, got ${stories.shows.length}`);
  const langs = new Set();
  let epCount = 0;
  for (const show of stories.shows) {
    assert.ok(show.title && show.artworkUrl.startsWith("https://"), `invalid artwork on ${show.title}`);
    langs.add(show.language);
    for (const ep of show.episodes) {
      assert.ok(ep.audioUrl.startsWith("https://"), `non-HTTPS audio url on ${ep.title}`);
      epCount += 1;
    }
  }
  assert.ok(epCount >= 300, `expected >= 300 HTTPS audio story episodes, got ${epCount}`);
  for (const lang of ["NEPALI", "HINDI", "BENGALI", "MALAYALAM", "TAMIL", "ENGLISH"]) {
    assert.ok(langs.has(lang), `missing audio story language ${lang}`);
  }
});

test("Classic comedy series are ordered chronologically and no FULL MOVIE leaks into shorts.json", () => {
  const series = readShard("series");
  const chaplin = series.shows.find((s) => s.seriesId === "arc_series_chaplin_classics");
  assert.ok(chaplin && chaplin.episodes.length >= 15, "Charlie Chaplin Classics missing");
  for (let i = 1; i < chaplin.episodes.length; i += 1) {
    assert.ok(
      (chaplin.episodes[i].releaseYear || 0) >= (chaplin.episodes[i - 1].releaseYear || 0),
      `Chaplin episode out of chronological order at index ${i}`
    );
  }
  const keaton = series.shows.find((s) => s.seriesId === "arc_series_buster_keaton");
  assert.ok(keaton && keaton.episodes.length >= 3, "Buster Keaton Classics missing");
  for (let i = 1; i < keaton.episodes.length; i += 1) {
    assert.ok(
      (keaton.episodes[i].releaseYear || 0) >= (keaton.episodes[i - 1].releaseYear || 0),
      `Keaton episode out of chronological order at index ${i}`
    );
  }
  const shorts = readShard("shorts");
  for (const s of shorts.items) {
    assert.ok(
      !/full\s+movie/i.test(s.durationLabel || ""),
      `FULL MOVIE leaked into shorts.json: ${s.name}`
    );
  }
});

test("Audio stories, podcasts, and reviews text fields contain zero raw HTML tags or entities", () => {
  const HTML_RE = /<\/?(p|div|strong|b|em|i|span|br|a|h[1-6])[^>]*>|&(amp|lt|gt|quot|apos|nbsp|#\d+|#x[0-9a-f]+);/i;
  const stories = readShard("audioStories");
  for (const s of stories.shows) {
    assert.ok(!HTML_RE.test(s.title || ""), `HTML in story show title: ${s.title}`);
    assert.ok(!HTML_RE.test(s.description || ""), `HTML in story show desc: ${s.id}`);
    for (const ep of s.episodes) {
      assert.ok(!HTML_RE.test(ep.title || ""), `HTML in story ep title: ${ep.id}`);
      assert.ok(!HTML_RE.test(ep.description || ""), `HTML in story ep desc: ${ep.id}`);
    }
  }
  const podcasts = readShard("podcasts");
  for (const s of podcasts.shows) {
    assert.ok(!HTML_RE.test(s.description || ""), `HTML in podcast show desc: ${s.id}`);
    for (const ep of s.episodes) {
      assert.ok(!HTML_RE.test(ep.description || ""), `HTML in podcast ep desc: ${ep.id}`);
    }
  }
  const reviews = readShard("reviews");
  for (const r of reviews.items) {
    assert.ok(!HTML_RE.test(r.title || ""), `HTML in review title: ${r.id}`);
    assert.ok(!HTML_RE.test(r.summary || ""), `HTML in review summary: ${r.id}`);
  }
});
