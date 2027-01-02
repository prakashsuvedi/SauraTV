import { useCallback, useEffect, useMemo, useState } from "react";
import {
  ExternalLink,
  Loader2,
  Newspaper,
  Radio,
  RefreshCw,
  Sparkles,
  Trophy,
  Tv,
} from "lucide-react";
import { summarizeBreakingHeadlines, type BreakingDigestResponse } from "../services/aiCompanion";
import { formatRelativeTime, regionFlagCode, regionLabel } from "../services/shardClient";
import { fetchSportsAndNewsFeed, resolveMatchingLiveChannel } from "../services/sportsNewsClient";
import type {
  BreakingHeadlineItem,
  CatalogItem,
  LiveMatchEvent,
  RegionPillar,
} from "../types";
import { FlagBadge } from "./FlagBadge";

interface SportsAndNewsViewProps {
  liveChannels: CatalogItem[];
  onPlayChannel: (item: CatalogItem) => void;
  onStatusToast: (msg: string) => void;
}

type SportFilter =
  | "ALL"
  | "LIVE"
  | "CRICKET"
  | "FOOTBALL"
  | "BASKETBALL"
  | "AMERICAN_FOOTBALL"
  | "HOCKEY"
  | "OTHER";
type NewsRegionFilter = "ALL" | RegionPillar;

function formatSportLabel(sport: LiveMatchEvent["sport"]): string {
  switch (sport) {
    case "CRICKET":
      return "Cricket";
    case "FOOTBALL":
      return "Football";
    case "BASKETBALL":
      return "NBA";
    case "AMERICAN_FOOTBALL":
      return "NFL";
    case "HOCKEY":
      return "NHL";
    case "MOTORSPORT":
      return "F1";
    case "TENNIS":
      return "Tennis";
    case "BASEBALL":
      return "MLB";
    default:
      return "Sports";
  }
}

function formatKickoffTime(iso: string): string {
  const ts = Date.parse(iso);
  if (!Number.isFinite(ts)) return "Scheduled";
  return new Date(ts).toLocaleString(undefined, {
    month: "short",
    day: "numeric",
    hour: "numeric",
    minute: "2-digit",
  });
}

export function SportsAndNewsView({
  liveChannels,
  onPlayChannel,
  onStatusToast,
}: SportsAndNewsViewProps) {
  const [matches, setMatches] = useState<LiveMatchEvent[]>([]);
  const [headlines, setHeadlines] = useState<BreakingHeadlineItem[]>([]);
  const [generatedAt, setGeneratedAt] = useState<string>("");
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);

  const [sportFilter, setSportFilter] = useState<SportFilter>("ALL");
  const [newsRegion, setNewsRegion] = useState<NewsRegionFilter>("ALL");
  const [digest, setDigest] = useState<BreakingDigestResponse | null>(null);
  const [digestLoading, setDigestLoading] = useState(false);

  const refreshFeed = useCallback(async (isManual = false) => {
    if (isManual) setRefreshing(true);
    try {
      const feed = await fetchSportsAndNewsFeed(true);
      setMatches(feed.matches);
      setHeadlines(feed.headlines);
      setGeneratedAt(feed.generatedAt);
      if (isManual) {
        onStatusToast(`Refreshed ${feed.matches.length} fixtures & ${feed.headlines.length} calm headlines`);
      }
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, [onStatusToast]);

  useEffect(() => {
    void refreshFeed(false);
    const id = window.setInterval(() => {
      void refreshFeed(false);
    }, 60_000);
    return () => window.clearInterval(id);
  }, [refreshFeed]);

  const liveMatchCount = useMemo(
    () => matches.filter((m) => m.statusState === "LIVE").length,
    [matches]
  );

  const visibleMatches = useMemo(() => {
    return matches.filter((m) => {
      if (sportFilter === "LIVE") return m.statusState === "LIVE";
      if (sportFilter === "CRICKET") return m.sport === "CRICKET";
      if (sportFilter === "FOOTBALL") return m.sport === "FOOTBALL";
      if (sportFilter === "BASKETBALL") return m.sport === "BASKETBALL";
      if (sportFilter === "AMERICAN_FOOTBALL") return m.sport === "AMERICAN_FOOTBALL";
      if (sportFilter === "HOCKEY") return m.sport === "HOCKEY";
      if (sportFilter === "OTHER")
        return m.sport === "MOTORSPORT" || m.sport === "TENNIS" || m.sport === "BASEBALL";
      return true;
    });
  }, [matches, sportFilter]);

  const visibleHeadlines = useMemo(() => {
    if (newsRegion === "ALL") return headlines;
    return headlines.filter((h) => h.regionPillar === newsRegion);
  }, [headlines, newsRegion]);

  const quickNewsChannels = useMemo(() => {
    const targets: Array<{ label: string; region: RegionPillar; query: string }> = [
      { label: "Nepal Live Desk", region: "NEPAL", query: "kantipur ap1 news24 nepal" },
      { label: "India Live Desk", region: "INDIA", query: "ndtv dd news aaj tak india" },
      { label: "Global World TV", region: "GLOBAL", query: "al jazeera dw bbc world" },
      { label: "Sports Channels", region: "GLOBAL", query: "sports cricket football dd sports" },
    ];
    return targets
      .map((t) => ({
        ...t,
        channel: resolveMatchingLiveChannel(
          t.query,
          t.region,
          liveChannels,
          t.label.includes("Sports") ? "SPORT" : "NEWS"
        ),
      }))
      .filter((t) => Boolean(t.channel));
  }, [liveChannels]);

  const launchChannelForTarget = (
    query: string,
    region: RegionPillar,
    kind: "SPORT" | "NEWS"
  ) => {
    const ch = resolveMatchingLiveChannel(query, region, liveChannels, kind);
    if (!ch) {
      onStatusToast("Loading live channel directory — check Live TV tab in a moment.");
      return;
    }
    onPlayChannel(ch);
  };

  const handleGenerateDigest = async () => {
    setDigestLoading(true);
    try {
      const next = await summarizeBreakingHeadlines(visibleHeadlines);
      setDigest(next);
    } finally {
      setDigestLoading(false);
    }
  };

  return (
    <div style={{ display: "grid", gap: 22 }} data-testid="sports_news_view">
      {/* Calm Header + 24/7 Live Desk Switcher */}
      <section
        className="glass-panel"
        style={{
          padding: "16px 18px",
          borderRadius: 16,
          display: "grid",
          gap: 14,
        }}
      >
        <div
          style={{
            display: "flex",
            justifyContent: "space-between",
            alignItems: "center",
            gap: 12,
            flexWrap: "wrap",
          }}
        >
          <div>
            <div style={{ display: "flex", alignItems: "center", gap: 8, flexWrap: "wrap" }}>
              <Trophy size={18} color="var(--accent)" />
              <h2 style={{ margin: 0, fontSize: 19 }}>Live Sports Tracker &amp; Calm Breaking News</h2>
              {liveMatchCount > 0 && (
                <span className="badge live">
                  {liveMatchCount} Live Match{liveMatchCount > 1 ? "es" : ""}
                </span>
              )}
              <span className="badge verified">100% Free &bull; Calm Ad-Light</span>
            </div>
            <div style={{ fontSize: 12.5, color: "var(--text-muted)", marginTop: 4 }}>
              Live ESPN &amp; ESPNcricinfo scoreboards across Cricket, Football, NBA, NFL, NHL, F1 &amp; Tennis (zero mock data), plus verified regional RSS news.
              {generatedAt ? ` • Updated ${formatRelativeTime(generatedAt)}` : ""}
            </div>
          </div>

          <div style={{ display: "flex", gap: 8, alignItems: "center", flexWrap: "wrap" }}>
            <button
              type="button"
              className="pill-btn compact"
              onClick={() => void handleGenerateDigest()}
              disabled={digestLoading || visibleHeadlines.length === 0}
            >
              {digestLoading ? <Loader2 size={13} className="spin" /> : <Sparkles size={13} />}
              <span>60s Calm Digest</span>
            </button>
            <button
              type="button"
              className="pill-btn compact primary"
              onClick={() => void refreshFeed(true)}
              disabled={refreshing}
            >
              <RefreshCw size={13} className={refreshing ? "spin" : ""} />
              <span>{refreshing ? "Refreshing…" : "Refresh Live"}</span>
            </button>
          </div>
        </div>

        {/* 1-click Live News & Sports Channel Switcher */}
        {quickNewsChannels.length > 0 && (
          <div style={{ display: "flex", gap: 8, flexWrap: "wrap", alignItems: "center" }}>
            <span style={{ fontSize: 11.5, fontWeight: 700, color: "var(--text-muted)", display: "flex", alignItems: "center", gap: 5 }}>
              <Radio size={13} color="var(--accent)" /> 24/7 Live Desks:
            </span>
            {quickNewsChannels.map((desk) => (
              <button
                key={desk.label}
                type="button"
                className="pill-btn compact"
                onClick={() => desk.channel && onPlayChannel(desk.channel)}
              >
                <Tv size={12} color="var(--accent)" />
                <span>{desk.label}</span>
              </button>
            ))}
          </div>
        )}

        {digest && (
          <div
            style={{
              padding: "12px 14px",
              borderRadius: 12,
              border: "1px solid var(--border-strong)",
              background: "var(--surface)",
              display: "grid",
              gap: 6,
            }}
          >
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
              <span style={{ fontWeight: 750, fontSize: 12.5, color: "var(--accent)" }}>
                Calm 60-Second News Briefing
              </span>
              <span className="badge quality">
                {digest.sourceMode === "gemini" ? "Gemini Summary" : "Multi-Region Digest"}
              </span>
            </div>
            <p style={{ margin: 0, fontSize: 13, lineHeight: 1.5 }}>{digest.summary}</p>
            {digest.bullets.length > 0 && (
              <ul style={{ margin: 0, paddingLeft: 18, fontSize: 12, color: "var(--text-muted)", display: "grid", gap: 3 }}>
                {digest.bullets.map((b, i) => (
                  <li key={i}>{b}</li>
                ))}
              </ul>
            )}
          </div>
        )}
      </section>

      {/* Live Sports Tracker */}
      <section style={{ display: "grid", gap: 12 }}>
        <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", gap: 10, flexWrap: "wrap" }}>
          <h3 style={{ margin: 0, fontSize: 17, display: "flex", alignItems: "center", gap: 8 }}>
            <Trophy size={16} color="var(--accent)" /> Live Multi-Sport Scoreboard
          </h3>
          <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
            {(
              [
                ["ALL", `All (${matches.length})`],
                ["LIVE", `Live (${liveMatchCount})`],
                ["CRICKET", `Cricket (${matches.filter((m) => m.sport === "CRICKET").length})`],
                ["FOOTBALL", `Football (${matches.filter((m) => m.sport === "FOOTBALL").length})`],
                ["BASKETBALL", `NBA (${matches.filter((m) => m.sport === "BASKETBALL").length})`],
                ["AMERICAN_FOOTBALL", `NFL (${matches.filter((m) => m.sport === "AMERICAN_FOOTBALL").length})`],
                ["HOCKEY", `NHL (${matches.filter((m) => m.sport === "HOCKEY").length})`],
                [
                  "OTHER",
                  `F1 & Tennis (${
                    matches.filter(
                      (m) => m.sport === "MOTORSPORT" || m.sport === "TENNIS" || m.sport === "BASEBALL"
                    ).length
                  })`,
                ],
              ] as Array<[SportFilter, string]>
            ).map(([id, label]) => (
              <button
                key={id}
                type="button"
                className={`pill-btn compact ${sportFilter === id ? "primary" : ""}`}
                onClick={() => setSportFilter(id)}
              >
                {label}
              </button>
            ))}
          </div>
        </div>

        {loading && matches.length === 0 ? (
          <div className="glass-panel" style={{ padding: 24, textAlign: "center", color: "var(--text-muted)" }}>
            Loading live scoreboards…
          </div>
        ) : visibleMatches.length === 0 ? (
          <div className="glass-panel" style={{ padding: 22, textAlign: "center", color: "var(--text-muted)", fontSize: 13 }}>
            No matches currently in this filter. Switch to All to see upcoming &amp; recent scores.
          </div>
        ) : (
          <div
            style={{
              display: "grid",
              gridTemplateColumns: "repeat(auto-fill, minmax(280px, 1fr))",
              gap: 12,
            }}
          >
            {visibleMatches.slice(0, 18).map((match) => (
              <div
                key={match.id}
                className="glass-panel"
                style={{
                  padding: "13px 14px",
                  borderRadius: 14,
                  display: "grid",
                  gap: 10,
                  borderColor: match.statusState === "LIVE" ? "color-mix(in srgb, var(--accent) 55%, var(--border))" : undefined,
                }}
              >
                <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", gap: 6 }}>
                  <span style={{ fontSize: 11, fontWeight: 700, color: "var(--text-muted)", overflow: "hidden", textOverflow: "ellipsis", whiteSpace: "nowrap" }}>
                    {formatSportLabel(match.sport)} &bull; {match.league} &bull; {match.sourceName}
                  </span>
                  <span
                    className={`badge ${match.statusState === "LIVE" ? "live" : "quality"}`}
                    style={{ flexShrink: 0 }}
                  >
                    {match.statusState === "LIVE" ? "LIVE" : match.statusState === "FINAL" ? "FINAL" : "UPCOMING"}
                  </span>
                </div>

                <div style={{ display: "grid", gap: 6, fontVariantNumeric: "tabular-nums" }}>
                  <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", gap: 8 }}>
                    <span style={{ fontWeight: 700, fontSize: 13.5 }}>{match.homeTeam}</span>
                    <span style={{ fontWeight: 800, fontSize: 14.5, color: match.statusState === "UPCOMING" ? "var(--text-muted)" : "var(--text)" }}>
                      {match.statusState === "UPCOMING" ? "vs" : match.homeScore}
                    </span>
                  </div>
                  <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", gap: 8 }}>
                    <span style={{ fontWeight: 700, fontSize: 13.5 }}>{match.awayTeam}</span>
                    <span style={{ fontWeight: 800, fontSize: match.statusState === "UPCOMING" ? 11.5 : 14.5, color: match.statusState === "UPCOMING" ? "var(--text-muted)" : "var(--text)" }}>
                      {match.statusState === "UPCOMING" ? formatKickoffTime(match.startTimeIso) : match.awayScore}
                    </span>
                  </div>
                </div>

                <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", gap: 8, paddingTop: 6, borderTop: "1px solid var(--border)" }}>
                  <span style={{ fontSize: 11.5, color: "var(--accent)", overflow: "hidden", textOverflow: "ellipsis", whiteSpace: "nowrap" }}>
                    {match.statusDetail}
                  </span>
                  <button
                    type="button"
                    className="pill-btn compact"
                    onClick={() => launchChannelForTarget(match.recommendedChannelQuery, match.regionPillar, "SPORT")}
                    style={{ flexShrink: 0 }}
                  >
                    <Tv size={12} /> Watch Live
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}
      </section>

      {/* Calm Breaking News Desk */}
      <section style={{ display: "grid", gap: 12 }}>
        <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", gap: 10, flexWrap: "wrap" }}>
          <h3 style={{ margin: 0, fontSize: 17, display: "flex", alignItems: "center", gap: 8 }}>
            <Newspaper size={16} color="var(--accent)" /> Calm Breaking News Desk
          </h3>
          <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
            {(
              [
                ["ALL", `All Regions (${headlines.length})`],
                ["NEPAL", `Nepal (${headlines.filter((h) => h.regionPillar === "NEPAL").length})`],
                ["INDIA", `India (${headlines.filter((h) => h.regionPillar === "INDIA").length})`],
                ["WEST", `West (${headlines.filter((h) => h.regionPillar === "WEST").length})`],
                ["GLOBAL", `Global (${headlines.filter((h) => h.regionPillar === "GLOBAL").length})`],
              ] as Array<[NewsRegionFilter, string]>
            ).map(([id, label]) => (
              <button
                key={id}
                type="button"
                className={`pill-btn compact ${newsRegion === id ? "primary" : ""}`}
                onClick={() => setNewsRegion(id)}
              >
                {label}
              </button>
            ))}
          </div>
        </div>

        <div
          style={{
            display: "grid",
            gridTemplateColumns: "repeat(auto-fill, minmax(310px, 1fr))",
            gap: 12,
          }}
        >
          {visibleHeadlines.map((item) => (
            <article
              key={item.id}
              className="glass-panel"
              style={{
                padding: "13px 15px",
                borderRadius: 14,
                display: "flex",
                flexDirection: "column",
                justifyContent: "space-between",
                gap: 10,
              }}
            >
              <div style={{ display: "grid", gap: 6 }}>
                <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", gap: 8 }}>
                  <span style={{ display: "flex", alignItems: "center", gap: 6, fontSize: 11.5, fontWeight: 700, color: "var(--accent)" }}>
                    <FlagBadge
                      code={regionFlagCode(item.regionPillar)}
                      countryName={regionLabel(item.regionPillar)}
                      size={12}
                    />
                    {item.sourceName}
                  </span>
                  <span style={{ fontSize: 11, color: "var(--text-muted)" }}>
                    {formatRelativeTime(item.publishedAtIso)}
                  </span>
                </div>
                <h4 style={{ margin: 0, fontSize: 14, lineHeight: 1.4 }}>{item.title}</h4>
                {item.summary && item.summary !== item.title && (
                  <p style={{ margin: 0, fontSize: 12.2, lineHeight: 1.45, color: "var(--text-muted)" }}>
                    {item.summary}
                  </p>
                )}
              </div>

              <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", gap: 8, paddingTop: 6, borderTop: "1px solid var(--border)" }}>
                <button
                  type="button"
                  className="pill-btn compact"
                  onClick={() => launchChannelForTarget(item.recommendedChannelQuery, item.regionPillar, "NEWS")}
                >
                  <Tv size={12} /> Watch {regionLabel(item.regionPillar)} TV
                </button>
                <a
                  href={item.url}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="pill-btn compact"
                  style={{ textDecoration: "none" }}
                >
                  <span>Read</span>
                  <ExternalLink size={11} />
                </a>
              </div>
            </article>
          ))}
        </div>
      </section>
    </div>
  );
}
