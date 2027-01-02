import type {
  BreakingHeadlineItem,
  CatalogItem,
  LiveMatchEvent,
  MatchStatusState,
  RegionPillar,
  SportKind,
  SportsNewsShard,
} from "../types";
import { apiUrl, isBackendProxyLikelyAvailable, isJsonResponse } from "./apiClient";
import { loadShard } from "./shardClient";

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

function inferSportsRegion(text: string, fallback: RegionPillar = "GLOBAL"): RegionPillar {
  const low = text.toLowerCase();
  if (/\b(nepal|nepalese|kathmandu|npl|biratnagar|pokhara|janakpur)\b/.test(low)) return "NEPAL";
  if (/\b(india|indian|ipl|bcci|mumbai|chennai|bengaluru|kolkata|delhi|hyderabad|rajasthan|punjab)\b/.test(low)) {
    return "INDIA";
  }
  if (/\b(premier league|arsenal|liverpool|chelsea|manchester|real madrid|barcelona|champions league|england|usa|mls)\b/.test(low)) {
    return "WEST";
  }
  return fallback;
}

function parseBrowserEspnEvents(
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
        for (const ev of lg.events || []) collected.push({ event: ev, leagueName: lgName });
      }
    }
  }

  return collected.map(({ event, leagueName }) => {
    const comp = event.competitions?.[0];
    const competitors = comp?.competitors || [];
    const home = competitors.find((c) => c.homeAway === "home") || competitors[0];
    const away = competitors.find((c) => c.homeAway === "away") || competitors[1];
    const homeTeam = (home?.team?.shortDisplayName || home?.team?.displayName || "Home").trim();
    const awayTeam = (away?.team?.shortDisplayName || away?.team?.displayName || "Away").trim();
    const rawState = String(event.status?.type?.state || "").toLowerCase();
    const statusState: MatchStatusState =
      rawState === "in" ? "LIVE" : rawState === "post" ? "FINAL" : "UPCOMING";
    const statusDetail =
      (event.status?.type?.shortDetail || event.status?.type?.detail || "").trim() ||
      (statusState === "LIVE" ? "In Progress" : statusState === "FINAL" ? "Full Time" : "Scheduled");
    const title = (event.name || event.shortName || `${homeTeam} vs ${awayTeam}`).trim();
    const regionPillar = inferSportsRegion(`${title} ${leagueName} ${homeTeam} ${awayTeam}`, defaultRegion);

    return {
      id: `sp_${sport.toLowerCase()}_${String(event.id || title.slice(0, 18))}`,
      sport,
      league: leagueName,
      title,
      homeTeam,
      awayTeam,
      homeScore: statusState === "UPCOMING" ? "-" : String(home?.score ?? "0"),
      awayScore: statusState === "UPCOMING" ? "-" : String(away?.score ?? "0"),
      homeAbbr: (home?.team?.abbreviation || homeTeam.slice(0, 3)).toUpperCase(),
      awayAbbr: (away?.team?.abbreviation || awayTeam.slice(0, 3)).toUpperCase(),
      statusState,
      statusDetail,
      startTimeIso: event.date || new Date().toISOString(),
      regionPillar,
      venue: comp?.venue?.fullName || undefined,
      sourceName: "ESPN Live",
      recommendedChannelQuery:
        sport === "CRICKET"
          ? regionPillar === "INDIA"
            ? "dd sports cricket"
            : "sports cricket live"
          : sport === "BASKETBALL"
          ? "nba basketball sports live"
          : sport === "AMERICAN_FOOTBALL"
          ? "nfl football sports live"
          : sport === "HOCKEY"
          ? "hockey nhl sports live"
          : "sports live",
    };
  });
}

/**
 * Loads the pre-crawled Sports & Breaking News shard (`./data/sportsNews.json`)
 * and enriches/refreshes live match scores directly via zero-key CORS ESPN endpoints
 * (plus `/api/sports-news` when running with the Express backend).
 */
export async function fetchSportsAndNewsFeed(preferLive = true): Promise<SportsNewsShard> {
  const staticShard = await loadShard<SportsNewsShard>("sportsNews");
  const baseMatches = staticShard?.matches || [];
  const baseHeadlines = staticShard?.headlines || [];
  let generatedAt = staticShard?.generatedAt || new Date().toISOString();

  if (!preferLive) {
    return { generatedAt, matches: baseMatches, headlines: baseHeadlines };
  }

  let liveMatches: LiveMatchEvent[] = [];
  let liveHeadlines: BreakingHeadlineItem[] = [];

  if (isBackendProxyLikelyAvailable()) {
    try {
      const res = await fetch(apiUrl("/api/sports-news"), { signal: AbortSignal.timeout(7000) });
      if (isJsonResponse(res)) {
        const payload = (await res.json()) as SportsNewsShard;
        if (payload.matches?.length) liveMatches = payload.matches;
        if (payload.headlines?.length) liveHeadlines = payload.headlines;
        if (payload.generatedAt) generatedAt = payload.generatedAt;
      }
    } catch {
      // Static fallback + browser ESPN endpoints handle seamlessly
    }
  }

  if (liveMatches.length === 0) {
    const corsTargets: Array<{ url: string; sport: SportKind; league: string; region: RegionPillar }> = [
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
    ];
    const settled = await Promise.all(
      corsTargets.map(async (target) => {
        try {
          const res = await fetch(target.url, { signal: AbortSignal.timeout(6500) });
          if (!res.ok) return [];
          const json = await res.json();
          return parseBrowserEspnEvents(json, target.sport, target.league, target.region);
        } catch {
          return [];
        }
      })
    );
    liveMatches = settled.flat();
    if (liveMatches.length > 0) {
      generatedAt = new Date().toISOString();
    }
  }

  // Merge fresh live matches ahead of cached Cricinfo RSS cricket fixtures
  const mergedMap = new Map<string, LiveMatchEvent>();
  for (const m of [...liveMatches, ...baseMatches]) {
    const key = `${m.sport}:${m.homeTeam.toLowerCase()}:${m.awayTeam.toLowerCase()}`;
    if (!mergedMap.has(key)) {
      mergedMap.set(key, m);
    }
  }

  const finalMatches = Array.from(mergedMap.values()).sort((a, b) => {
    const rank = (s: MatchStatusState) => (s === "LIVE" ? 0 : s === "UPCOMING" ? 1 : 2);
    const diff = rank(a.statusState) - rank(b.statusState);
    return diff !== 0 ? diff : Date.parse(b.startTimeIso) - Date.parse(a.startTimeIso);
  });

  return {
    generatedAt,
    matches: finalMatches,
    headlines: liveHeadlines.length > 0 ? liveHeadlines : baseHeadlines,
  };
}

/**
 * Resolves the healthiest matching Live TV channel in the active catalog for a sport or news region.
 */
export function resolveMatchingLiveChannel(
  query: string,
  regionHint: RegionPillar,
  channels: CatalogItem[],
  kind: "SPORT" | "NEWS"
): CatalogItem | null {
  const livePool = channels.filter(
    (c) => (c.sourceType === "LIVE_TV" || c.sourceType === "YOUTUBE") && c.streamUrl
  );
  if (livePool.length === 0) return null;

  const tokens = query
    .toLowerCase()
    .split(/\s+/)
    .filter((t) => t.length >= 2);

  let best: CatalogItem | null = null;
  let bestScore = -1;

  for (const ch of livePool) {
    const hay = `${ch.name} ${ch.category} ${ch.genresCsv} ${ch.countryName} ${ch.description}`.toLowerCase();
    let score = 0;

    if (kind === "NEWS" && /\b(news|24|samachar|khabar|jazeera|bbc|cnn|ndtv|aaj|kantipur)\b/.test(hay)) {
      score += 18;
    } else if (kind === "SPORT" && /\b(sport|cricket|football|soccer|tennis|dd sports|espn|racing)\b/.test(hay)) {
      score += 18;
    }

    if ((ch.regionPillar || "GLOBAL") === regionHint) {
      score += 8;
    }
    if (ch.healthStatus === "PASS") score += 4;
    if (ch.sourceType === "LIVE_TV") score += 3;

    for (const tok of tokens) {
      if (hay.includes(tok)) score += 6;
    }

    if (score > bestScore) {
      bestScore = score;
      best = ch;
    }
  }

  return best || livePool.find((c) => c.regionPillar === regionHint) || livePool[0];
}
