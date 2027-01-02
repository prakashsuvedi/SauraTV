export type RegionPillar = "NEPAL" | "INDIA" | "WEST" | "GLOBAL";
export type SportKind =
  | "CRICKET"
  | "FOOTBALL"
  | "BASKETBALL"
  | "AMERICAN_FOOTBALL"
  | "HOCKEY"
  | "BASEBALL"
  | "MOTORSPORT"
  | "TENNIS";
export type MatchStatusState = "LIVE" | "UPCOMING" | "FINAL";

export interface LiveMatchEvent {
  id: string;
  sport: SportKind;
  league: string;
  title: string;
  homeTeam: string;
  awayTeam: string;
  homeScore: string;
  awayScore: string;
  homeAbbr: string;
  awayAbbr: string;
  statusState: MatchStatusState;
  statusDetail: string;
  startTimeIso: string;
  regionPillar: RegionPillar;
  venue?: string;
  sourceName: string;
  recommendedChannelQuery: string;
}

export interface BreakingHeadlineItem {
  id: string;
  title: string;
  summary: string;
  sourceName: string;
  url: string;
  publishedAtIso: string;
  regionPillar: RegionPillar;
  categoryTag: string;
  imageUrl?: string;
  recommendedChannelQuery: string;
}

export interface SportsNewsFeedStatus {
  source: string;
  ok: boolean;
  count: number;
  note?: string;
}

const UA = "SauraTV-Crawler/2.1 (+https://prakashsuvedi.github.io/SauraTV/)";

export function decodeFeedText(raw: string): string {
  return raw
    .replace(/<!\[CDATA\[([\s\S]*?)\]\]>/g, "$1")
    .replace(/<[^>]+>/g, " ")
    .replace(/&amp;/gi, "&")
    .replace(/&nbsp;/gi, " ")
    .replace(/&lt;/gi, "<")
    .replace(/&gt;/gi, ">")
    .replace(/&quot;/gi, '"')
    .replace(/&#39;|&apos;|&rsquo;|&lsquo;/gi, "'")
    .replace(/&ldquo;|&rdquo;/gi, '"')
    .replace(/&mdash;|&ndash;/gi, "-")
    .replace(/&hellip;/gi, "...")
    .replace(/&#x([0-9a-f]+);/gi, (_m, hex) => {
      const n = Number.parseInt(hex, 16);
      return Number.isFinite(n) ? String.fromCodePoint(n) : "";
    })
    .replace(/&#(\d+);/g, (_m, code) => {
      const n = Number.parseInt(code, 10);
      return Number.isFinite(n) ? String.fromCodePoint(n) : "";
    })
    .replace(/<[^>]+>/g, " ")
    .replace(/&nbsp;/gi, " ")
    .replace(/&[a-z#0-9]+;/gi, " ")
    .replace(/\s+/g, " ")
    .trim();
}

function tagText(block: string, tagName: string): string {
  const re = new RegExp(`<${tagName}(?:\\s[^>]*)?>([\\s\\S]*?)<\\/${tagName}>`, "i");
  const m = re.exec(block);
  return m?.[1] ? decodeFeedText(m[1]) : "";
}

function tagAttr(block: string, tagName: string, attrName: string): string {
  const re = new RegExp(`<${tagName}[^>]*\\b${attrName}=["']([^"']+)["'][^>]*>`, "i");
  const m = re.exec(block);
  return m?.[1] ? decodeFeedText(m[1]) : "";
}

function isTrackingPixelUrl(url: string): boolean {
  const low = url.toLowerCase();
  return /pixel|1x1|spacer|tracking|beacon|npr-rss-pixel|doubleclick/.test(low);
}

function extractRssImage(block: string): string {
  const media =
    tagAttr(block, "media:thumbnail", "url") ||
    tagAttr(block, "media:content", "url") ||
    tagAttr(block, "enclosure", "url");
  if (media && /^https?:\/\//i.test(media) && !isTrackingPixelUrl(media)) return media;
  const imgInDesc = /<img[^>]+src=["'](https?:\/\/[^"']+)["']/i.exec(block);
  const candidate = imgInDesc?.[1] || "";
  return candidate && !isTrackingPixelUrl(candidate) ? candidate : "";
}

function parseIsoOrNow(raw: string): string {
  if (!raw) return new Date().toISOString();
  const parsed = Date.parse(raw);
  return Number.isFinite(parsed) ? new Date(parsed).toISOString() : new Date().toISOString();
}

function stableId(prefix: string, raw: string): string {
  let h = 2166136261;
  for (let i = 0; i < raw.length; i++) {
    h ^= raw.charCodeAt(i);
    h = Math.imul(h, 16777619);
  }
  return `${prefix}_${(h >>> 0).toString(36)}`;
}

function inferSportsRegion(text: string, fallback: RegionPillar = "GLOBAL"): RegionPillar {
  const low = text.toLowerCase();
  if (/\b(nepal|nepalese|kathmandu|npl|biratnagar|pokhara|janakpur)\b/.test(low)) return "NEPAL";
  if (/\b(india|indian|ipl|bcci|mumbai|chennai|bengaluru|kolkata|delhi|hyderabad|rajasthan|punjab)\b/.test(low)) {
    return "INDIA";
  }
  if (/\b(premier league|arsenal|liverpool|chelsea|manchester|real madrid|barcelona|champions league|england|usa|mls|nba|nfl)\b/.test(low)) {
    return "WEST";
  }
  return fallback;
}

function recommendChannelQueryForSport(sport: SportKind, region: RegionPillar): string {
  switch (sport) {
    case "CRICKET":
      return region === "NEPAL"
        ? "nepal kantipur sports"
        : region === "INDIA"
        ? "dd sports cricket india"
        : "cricket sports live";
    case "BASKETBALL":
      return "nba basketball sports live";
    case "AMERICAN_FOOTBALL":
      return "nfl football sports live";
    case "HOCKEY":
      return "hockey nhl sports live";
    case "MOTORSPORT":
      return "racing motorsport f1 sports";
    case "TENNIS":
      return "tennis sports live";
    case "BASEBALL":
      return "baseball mlb sports live";
    default:
      return region === "INDIA" ? "dd sports football india" : "sports football live";
  }
}

function recommendChannelQueryForNews(region: RegionPillar): string {
  switch (region) {
    case "NEPAL":
      return "kantipur ap1 news24 nepal";
    case "INDIA":
      return "ndtv dd news aaj tak india";
    case "WEST":
      return "bbc cnn france 24 news";
    default:
      return "al jazeera dw bbc world news";
  }
}

interface EspnCompetitor {
  homeAway?: string;
  score?: string;
  team?: {
    displayName?: string;
    shortDisplayName?: string;
    abbreviation?: string;
  };
}

interface EspnEvent {
  id?: string;
  name?: string;
  shortName?: string;
  date?: string;
  status?: {
    type?: {
      state?: string;
      shortDetail?: string;
      detail?: string;
    };
  };
  competitions?: Array<{
    venue?: { fullName?: string };
    competitors?: EspnCompetitor[];
  }>;
}

export function parseEspnScoreboardEvents(
  json: unknown,
  sport: SportKind,
  league: string,
  defaultRegion: RegionPillar
): LiveMatchEvent[] {
  const payload = json as {
    events?: EspnEvent[];
    sports?: Array<{ leagues?: Array<{ name?: string; events?: EspnEvent[] }> }>;
  } | null;
  if (!payload) return [];

  const collected: Array<{ event: EspnEvent; leagueName: string }> = [];
  if (Array.isArray(payload.events)) {
    for (const ev of payload.events) collected.push({ event: ev, leagueName: league });
  }
  if (Array.isArray(payload.sports)) {
    for (const sp of payload.sports) {
      for (const lg of sp.leagues || []) {
        const lgName = (lg.name || league).trim() || league;
        for (const ev of lg.events || []) {
          collected.push({ event: ev, leagueName: lgName });
        }
      }
    }
  }

  return collected
    .map(({ event, leagueName }) => {
      const comp = event.competitions?.[0];
      const competitors = comp?.competitors || [];
      const home = competitors.find((c) => c.homeAway === "home") || competitors[0];
      const away = competitors.find((c) => c.homeAway === "away") || competitors[1];
      const homeTeam = (home?.team?.shortDisplayName || home?.team?.displayName || "Team A").trim();
      const awayTeam = (away?.team?.shortDisplayName || away?.team?.displayName || "Team B").trim();
      const homeAbbr = (home?.team?.abbreviation || homeTeam.slice(0, 3)).toUpperCase();
      const awayAbbr = (away?.team?.abbreviation || awayTeam.slice(0, 3)).toUpperCase();
      const rawState = String(event.status?.type?.state || "").toLowerCase();
      const statusState: MatchStatusState =
        rawState === "in" ? "LIVE" : rawState === "post" ? "FINAL" : "UPCOMING";
      const statusDetail =
        (event.status?.type?.shortDetail || event.status?.type?.detail || "").trim() ||
        (statusState === "LIVE" ? "In Progress" : statusState === "FINAL" ? "Full Time" : "Scheduled");
      const title = (event.name || event.shortName || `${homeTeam} vs ${awayTeam}`).trim();
      const regionPillar = inferSportsRegion(`${title} ${leagueName} ${homeTeam} ${awayTeam}`, defaultRegion);

      return {
        id: `sp_${sport.toLowerCase()}_${String(event.id || stableId("ev", title))}`,
        sport,
        league: leagueName,
        title,
        homeTeam,
        awayTeam,
        homeScore: statusState === "UPCOMING" ? "-" : String(home?.score ?? "0"),
        awayScore: statusState === "UPCOMING" ? "-" : String(away?.score ?? "0"),
        homeAbbr,
        awayAbbr,
        statusState,
        statusDetail,
        startTimeIso: parseIsoOrNow(String(event.date || "")),
        regionPillar,
        venue: comp?.venue?.fullName || undefined,
        sourceName: "ESPN Live",
        recommendedChannelQuery: recommendChannelQueryForSport(sport, regionPillar),
      };
    })
    .filter((m) => m.homeTeam !== "Team A" || m.awayTeam !== "Team B");
}

export function parseCricinfoLiveScoresRss(xml: string): LiveMatchEvent[] {
  const items = xml.match(/<item\b[\s\S]*?<\/item>/gi) || [];
  const out: LiveMatchEvent[] = [];

  for (const block of items.slice(0, 20)) {
    const title = tagText(block, "title");
    const desc = tagText(block, "description");
    const link = tagText(block, "link");
    const pubDate = tagText(block, "pubDate");
    if (!title) continue;

    const vsParts = title.split(/\s+v(?:s\.?)?\s+/i);
    const leftSide = (vsParts[0] || title).trim();
    const rightSide = (vsParts[1] || "").trim();

    const extractTeamAndScore = (side: string, fallbackName: string) => {
      const m = /^(.*?)\s+(\d+(?:\/\d+)?(?:\s*\*)?(?:\s*&\s*\d+(?:\/\d+)?)?)$/.exec(side);
      if (m) {
        return { team: m[1].trim(), score: m[2].trim() };
      }
      return { team: side || fallbackName, score: "-" };
    };

    const homeParsed = extractTeamAndScore(leftSide, "Home XI");
    const awayParsed = extractTeamAndScore(rightSide, "Away XI");
    const hasLiveAsterisk = /\*/.test(title) || /\blive\b|\bstumps\b|\btrail\b|\blead\b|\bneed\b|\bopt(?:ed)? to\b/i.test(desc);
    const isFinished = /\bwon by\b|\bdrawn\b|\btied\b|\bno result\b|\babandoned\b/i.test(`${title} ${desc}`);
    const statusState: MatchStatusState = isFinished ? "FINAL" : hasLiveAsterisk ? "LIVE" : "UPCOMING";
    const regionPillar = inferSportsRegion(`${title} ${desc}`, "GLOBAL");

    out.push({
      id: stableId("cric", link || title),
      sport: "CRICKET",
      league: "International & League Cricket",
      title,
      homeTeam: homeParsed.team,
      awayTeam: awayParsed.team,
      homeScore: homeParsed.score,
      awayScore: awayParsed.score,
      homeAbbr: homeParsed.team.slice(0, 3).toUpperCase(),
      awayAbbr: awayParsed.team.slice(0, 3).toUpperCase(),
      statusState,
      statusDetail: desc.slice(0, 90) || (statusState === "LIVE" ? "Live Score" : "Fixture"),
      startTimeIso: parseIsoOrNow(pubDate),
      regionPillar,
      sourceName: "ESPNcricinfo RSS",
      recommendedChannelQuery: recommendChannelQueryForSport("CRICKET", regionPillar),
    });
  }
  return out;
}

export function parseBreakingNewsRss(
  xml: string,
  sourceName: string,
  regionPillar: RegionPillar,
  categoryTag: string,
  limit = 8
): BreakingHeadlineItem[] {
  const items = xml.match(/<(?:item|entry)\b[\s\S]*?<\/(?:item|entry)>/gi) || [];
  const out: BreakingHeadlineItem[] = [];
  for (const block of items.slice(0, limit)) {
    const title = tagText(block, "title");
    const link = tagText(block, "link") || tagAttr(block, "link", "href");
    const summaryRaw = tagText(block, "description") || tagText(block, "summary") || tagText(block, "content");
    const pubDate = tagText(block, "pubDate") || tagText(block, "updated") || tagText(block, "published");
    if (!title || title.length < 10) continue;

    out.push({
      id: stableId("news", link || `${sourceName}:${title}`),
      title: title.slice(0, 180),
      summary: (summaryRaw || title).slice(0, 260),
      sourceName,
      url: link || "https://news.google.com",
      publishedAtIso: parseIsoOrNow(pubDate),
      regionPillar,
      categoryTag,
      imageUrl: extractRssImage(block) || undefined,
      recommendedChannelQuery: recommendChannelQueryForNews(regionPillar),
    });
  }
  return out;
}

async function fetchTextSafe(url: string, timeoutMs = 8000): Promise<string | null> {
  try {
    const res = await fetch(url, {
      headers: { "User-Agent": UA, Accept: "*/*" },
      signal: AbortSignal.timeout(timeoutMs),
      redirect: "follow",
    });
    if (!res.ok) return null;
    return await res.text();
  } catch {
    return null;
  }
}

async function fetchJsonSafe<T>(url: string, timeoutMs = 8500): Promise<T | null> {
  const txt = await fetchTextSafe(url, timeoutMs);
  if (!txt) return null;
  try {
    return JSON.parse(txt) as T;
  } catch {
    return null;
  }
}

export async function crawlSportsAndBreakingNews(): Promise<{
  matches: LiveMatchEvent[];
  headlines: BreakingHeadlineItem[];
  statuses: SportsNewsFeedStatus[];
}> {
  const statuses: SportsNewsFeedStatus[] = [];
  const allMatches: LiveMatchEvent[] = [];

  const espnTargets: Array<{ url: string; sport: SportKind; league: string; region: RegionPillar }> = [
    {
      url: "https://site.api.espn.com/apis/site/v2/sports/basketball/nba/scoreboard",
      sport: "BASKETBALL",
      league: "NBA",
      region: "WEST",
    },
    {
      url: "https://site.api.espn.com/apis/site/v2/sports/football/nfl/scoreboard",
      sport: "AMERICAN_FOOTBALL",
      league: "NFL",
      region: "WEST",
    },
    {
      url: "https://site.api.espn.com/apis/site/v2/sports/hockey/nhl/scoreboard",
      sport: "HOCKEY",
      league: "NHL",
      region: "WEST",
    },
    {
      url: "https://site.api.espn.com/apis/site/v2/sports/soccer/eng.1/scoreboard",
      sport: "FOOTBALL",
      league: "Premier League",
      region: "WEST",
    },
    {
      url: "https://site.api.espn.com/apis/site/v2/sports/soccer/esp.1/scoreboard",
      sport: "FOOTBALL",
      league: "La Liga",
      region: "WEST",
    },
    {
      url: "https://site.api.espn.com/apis/site/v2/sports/soccer/ita.1/scoreboard",
      sport: "FOOTBALL",
      league: "Serie A",
      region: "WEST",
    },
    {
      url: "https://site.api.espn.com/apis/site/v2/sports/soccer/ind.1/scoreboard",
      sport: "FOOTBALL",
      league: "Indian Super League",
      region: "INDIA",
    },
    {
      url: "https://site.api.espn.com/apis/site/v2/sports/soccer/uefa.champions/scoreboard",
      sport: "FOOTBALL",
      league: "UEFA Champions League",
      region: "WEST",
    },
    {
      url: "https://site.api.espn.com/apis/site/v2/sports/cricket/8044/scoreboard",
      sport: "CRICKET",
      league: "Big Bash League",
      region: "GLOBAL",
    },
    {
      url: "https://site.api.espn.com/apis/site/v2/sports/racing/f1/scoreboard",
      sport: "MOTORSPORT",
      league: "Formula 1",
      region: "GLOBAL",
    },
    {
      url: "https://site.api.espn.com/apis/site/v2/sports/tennis/atp/scoreboard",
      sport: "TENNIS",
      league: "ATP Tennis",
      region: "GLOBAL",
    },
    {
      url: "https://site.api.espn.com/apis/site/v2/sports/tennis/wta/scoreboard",
      sport: "TENNIS",
      league: "WTA Tennis",
      region: "GLOBAL",
    },
  ];

  await Promise.all([
    ...espnTargets.map(async (target) => {
      const data = await fetchJsonSafe<unknown>(target.url, 8000);
      const parsed = data ? parseEspnScoreboardEvents(data, target.sport, target.league, target.region) : [];
      allMatches.push(...parsed);
      statuses.push({
        source: `ESPN:${target.league}`,
        ok: data !== null,
        count: parsed.length,
      });
    }),
    (async () => {
      const xml =
        (await fetchTextSafe("https://static.cricinfo.com/rss/livescores.xml", 8000)) ||
        (await fetchTextSafe("https://www.espncricinfo.com/rss/livescores.xml", 8000));
      const parsed = xml ? parseCricinfoLiveScoresRss(xml) : [];
      allMatches.push(...parsed);
      statuses.push({
        source: "ESPNcricinfo:LiveRSS",
        ok: xml !== null && parsed.length > 0,
        count: parsed.length,
      });
    })(),
  ]);

  const seenMatches = new Set<string>();
  const dedupedMatches = allMatches
    .filter((m) => {
      const key = `${m.sport}:${m.homeTeam.toLowerCase()}:${m.awayTeam.toLowerCase()}`;
      if (seenMatches.has(key)) return false;
      seenMatches.add(key);
      return true;
    })
    .sort((a, b) => {
      const rank = (s: MatchStatusState) => (s === "LIVE" ? 0 : s === "UPCOMING" ? 1 : 2);
      const rDiff = rank(a.statusState) - rank(b.statusState);
      if (rDiff !== 0) return rDiff;
      return Date.parse(b.startTimeIso) - Date.parse(a.startTimeIso);
    })
    .slice(0, 80);

  const newsFeeds: Array<{ name: string; url: string; region: RegionPillar; categoryTag: string }> = [
    { name: "OnlineKhabar Nepal", url: "https://english.onlinekhabar.com/feed", region: "NEPAL", categoryTag: "Nepal" },
    { name: "Kathmandu Post", url: "https://kathmandupost.com/rss", region: "NEPAL", categoryTag: "Nepal" },
    { name: "BBC Nepali", url: "https://feeds.bbci.co.uk/nepali/rss.xml", region: "NEPAL", categoryTag: "नेपाली" },
    { name: "NDTV Top Stories", url: "https://feeds.feedburner.com/ndtvnews-top-stories", region: "INDIA", categoryTag: "India" },
    { name: "Hindustan Times India", url: "https://www.hindustantimes.com/feeds/rss/india-news/rssfeed.xml", region: "INDIA", categoryTag: "India" },
    { name: "BBC World", url: "https://feeds.bbci.co.uk/news/world/rss.xml", region: "WEST", categoryTag: "World" },
    { name: "NPR Headlines", url: "https://feeds.npr.org/1001/rss.xml", region: "WEST", categoryTag: "US & West" },
    { name: "Al Jazeera", url: "https://www.aljazeera.com/xml/rss/all.xml", region: "GLOBAL", categoryTag: "Global" },
    { name: "The Guardian World", url: "https://www.theguardian.com/world/rss", region: "GLOBAL", categoryTag: "Global" },
  ];

  const rawHeadlines: BreakingHeadlineItem[] = [];
  await Promise.all(
    newsFeeds.map(async (f) => {
      const xml = await fetchTextSafe(f.url, 8000);
      const parsed = xml ? parseBreakingNewsRss(xml, f.name, f.region, f.categoryTag, 8) : [];
      rawHeadlines.push(...parsed);
      statuses.push({
        source: `News:${f.name}`,
        ok: parsed.length > 0,
        count: parsed.length,
      });
    })
  );

  const byRegion: Record<RegionPillar, BreakingHeadlineItem[]> = {
    NEPAL: [],
    INDIA: [],
    WEST: [],
    GLOBAL: [],
  };
  const seenTitles = new Set<string>();
  for (const h of rawHeadlines.sort((a, b) => Date.parse(b.publishedAtIso) - Date.parse(a.publishedAtIso))) {
    const key = h.title.toLowerCase().replace(/[^a-z0-9\u0900-\u097f]/g, "").slice(0, 48);
    if (seenTitles.has(key)) continue;
    seenTitles.add(key);
    byRegion[h.regionPillar].push(h);
  }
  const balancedHeadlines: BreakingHeadlineItem[] = [];
  const pillars: RegionPillar[] = ["NEPAL", "INDIA", "WEST", "GLOBAL"];
  let idx = 0;
  while (balancedHeadlines.length < 48) {
    let added = false;
    for (const p of pillars) {
      if (idx < byRegion[p].length) {
        balancedHeadlines.push(byRegion[p][idx]);
        added = true;
      }
    }
    if (!added) break;
    idx += 1;
  }

  return {
    matches: dedupedMatches,
    headlines: balancedHeadlines,
    statuses,
  };
}
