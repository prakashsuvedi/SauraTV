import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";
import test from "node:test";
import {
  parseBreakingNewsRss,
  parseCricinfoLiveScoresRss,
  parseEspnScoreboardEvents,
} from "../dist-server/sportsNewsFeed.js";

const DATA_DIR = path.resolve(import.meta.dirname, "../public/data");

test("sportsNews.json shard contains live sports events and regional calm news without raw HTML", () => {
  const shardPath = path.join(DATA_DIR, "sportsNews.json");
  assert.ok(fs.existsSync(shardPath), "sportsNews.json shard must exist");
  const shard = JSON.parse(fs.readFileSync(shardPath, "utf8"));
  assert.ok(Array.isArray(shard.matches) && shard.matches.length >= 4, "expected crawled live sports matches");
  assert.ok(Array.isArray(shard.headlines) && shard.headlines.length >= 12, "expected crawled breaking headlines");

  const HTML_RE = /<\/?(p|div|strong|b|em|i|span|br|a|h[1-6])[^>]*>|&(amp|lt|gt|quot|apos|nbsp|#\d+|#x[0-9a-f]+);/i;
  for (const h of shard.headlines) {
    assert.ok(!HTML_RE.test(h.title || ""), `HTML leaked in news title: ${h.title}`);
    assert.ok(!HTML_RE.test(h.summary || ""), `HTML leaked in news summary: ${h.id}`);
    assert.ok(["NEPAL", "INDIA", "WEST", "GLOBAL"].includes(h.regionPillar), `unexpected region: ${h.regionPillar}`);
  }
});

test("parseEspnScoreboardEvents, parseCricinfoLiveScoresRss, and parseBreakingNewsRss parse accurately", () => {
  const sampleEspn = {
    events: [
      {
        id: "701",
        name: "Arsenal vs Liverpool",
        date: "2026-12-31T15:00:00Z",
        status: { type: { state: "in", shortDetail: "68'" } },
        competitions: [
          {
            competitors: [
              { homeAway: "home", score: "2", team: { shortDisplayName: "Arsenal", abbreviation: "ARS" } },
              { homeAway: "away", score: "1", team: { shortDisplayName: "Liverpool", abbreviation: "LIV" } },
            ],
          },
        ],
      },
    ],
  };
  const matches = parseEspnScoreboardEvents(sampleEspn, "FOOTBALL", "Premier League", "WEST");
  assert.equal(matches.length, 1);
  assert.equal(matches[0].statusState, "LIVE");
  assert.equal(matches[0].homeScore, "2");
  assert.equal(matches[0].awayScore, "1");

  const cricRss = `
    <rss><channel><item>
      <title>Nepal 178/6 * v India 175/9</title>
      <description>Nepal need 12 runs in 8 balls</description>
      <link>https://www.espncricinfo.com/match/99</link>
      <pubDate>Thu, 31 Dec 2026 11:00:00 GMT</pubDate>
    </item></channel></rss>
  `;
  const cricEvents = parseCricinfoLiveScoresRss(cricRss);
  assert.equal(cricEvents.length, 1);
  assert.equal(cricEvents[0].sport, "CRICKET");
  assert.equal(cricEvents[0].statusState, "LIVE");
  assert.equal(cricEvents[0].regionPillar, "NEPAL");

  const newsRss = `
    <rss><channel><item>
      <title><![CDATA[Kathmandu hosts regional climate summit today]]></title>
      <description><![CDATA[<p>Delegates gather in <strong>Kathmandu</strong> for clean energy talks.</p>]]></description>
      <link>https://english.onlinekhabar.com/summit</link>
      <pubDate>Thu, 31 Dec 2026 10:00:00 GMT</pubDate>
    </item></channel></rss>
  `;
  const newsItems = parseBreakingNewsRss(newsRss, "OnlineKhabar", "NEPAL", "Nepal", 5);
  assert.equal(newsItems.length, 1);
  assert.equal(newsItems[0].summary, "Delegates gather in Kathmandu for clean energy talks.");
  assert.equal(newsItems[0].regionPillar, "NEPAL");
});
