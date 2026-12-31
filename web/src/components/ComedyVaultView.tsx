import { useMemo, useState } from "react";
import { ArrowDownAZ, ArrowUpAZ, ArrowDownNarrowWide, ArrowUpNarrowWide, Play, Shuffle, Smile, Star } from "lucide-react";
import { regionFlagCode, regionLabel } from "../services/shardClient";
import type { CatalogItem, SeriesShowGroup } from "../types";
import { FlagBadge } from "./FlagBadge";
import { SmartMediaImage } from "./SmartMediaImage";

export type ComedyOrder = "NEWEST" | "OLDEST" | "TITLE_ASC" | "TITLE_DESC" | "RATING";

interface ComedyVaultViewProps {
  comedyMovies: CatalogItem[];
  seriesShows: SeriesShowGroup[];
  onPlayItem: (item: CatalogItem) => void;
  onOpenSeries: (show: SeriesShowGroup) => void;
  onSurpriseMe: (picked: CatalogItem) => void;
}

const DECADE_BUCKETS = [
  { id: "ALL", label: "All Eras", match: () => true },
  { id: "1910s", label: "1910s", match: (y: number) => y >= 1910 && y < 1920 },
  { id: "1920s", label: "1920s", match: (y: number) => y >= 1920 && y < 1930 },
  { id: "1930_59", label: "1930s–50s", match: (y: number) => y >= 1930 && y < 1960 },
  { id: "1960_99", label: "1960s–90s", match: (y: number) => y >= 1960 && y < 2000 },
  { id: "2000_19", label: "2000s–10s", match: (y: number) => y >= 2000 && y < 2020 },
  { id: "2020s", label: "2020s", match: (y: number) => y >= 2020 },
] as const;

const COMEDY_SERIES_RE = /chaplin|mr\s*bean|keaton|stooges|slapstick|comedy/i;

export function ComedyVaultView({
  comedyMovies,
  seriesShows,
  onPlayItem,
  onOpenSeries,
  onSurpriseMe,
}: ComedyVaultViewProps) {
  const [decade, setDecade] = useState<string>("ALL");
  const [order, setOrder] = useState<ComedyOrder>("NEWEST");
  const [scope, setScope] = useState<"ALL" | "CLASSIC" | "MODERN">("ALL");

  const comedySeries = useMemo(() => {
    const matched = seriesShows.filter((s) =>
      COMEDY_SERIES_RE.test(`${s.seriesId} ${s.title} ${s.category} ${s.genresCsv}`)
    );
    return [...matched].sort((a, b) => {
      if (order === "OLDEST") return (a.releaseYear || 9999) - (b.releaseYear || 9999);
      if (order === "NEWEST") return (b.releaseYear || 0) - (a.releaseYear || 0);
      if (order === "TITLE_ASC") return a.title.localeCompare(b.title);
      if (order === "TITLE_DESC") return b.title.localeCompare(a.title);
      return (b.ratingScore || 0) - (a.ratingScore || 0);
    });
  }, [seriesShows, order]);

  // Combine standalone comedy movies + classic comedy shorts/episodes (avoiding double-counting)
  const combinedItems = useMemo(() => {
    const seen = new Set<string>();
    const out: CatalogItem[] = [];
    for (const m of comedyMovies) {
      if (!seen.has(m.id)) {
        seen.add(m.id);
        out.push(m);
      }
    }
    for (const s of comedySeries) {
      for (const ep of s.episodes) {
        if (!seen.has(ep.id)) {
          seen.add(ep.id);
          out.push(ep);
        }
      }
    }
    return out;
  }, [comedyMovies, comedySeries]);

  const decadeCounts = useMemo(() => {
    const counts: Record<string, number> = {};
    for (const b of DECADE_BUCKETS) {
      counts[b.id] = combinedItems.filter((item) => b.match(item.releaseYear || 0)).length;
    }
    return counts;
  }, [combinedItems]);

  const visibleItems = useMemo(() => {
    const bucket = DECADE_BUCKETS.find((b) => b.id === decade) || DECADE_BUCKETS[0];
    const filtered = combinedItems.filter((item) => {
      if (!bucket.match(item.releaseYear || 0)) return false;
      if (scope === "CLASSIC") return item.releaseYear > 0 && item.releaseYear < 2000;
      if (scope === "MODERN") return item.releaseYear >= 2000;
      return true;
    });
    return [...filtered].sort((a, b) => {
      switch (order) {
        case "OLDEST":
          return (a.releaseYear || 9999) - (b.releaseYear || 9999) || a.name.localeCompare(b.name);
        case "NEWEST":
          return (b.releaseYear || 0) - (a.releaseYear || 0) || a.name.localeCompare(b.name);
        case "TITLE_ASC":
          return a.name.localeCompare(b.name);
        case "TITLE_DESC":
          return b.name.localeCompare(a.name);
        case "RATING":
        default:
          return (b.ratingScore || 0) - (a.ratingScore || 0) || (b.releaseYear || 0) - (a.releaseYear || 0);
      }
    });
  }, [combinedItems, decade, scope, order]);

  const handleRandomPick = () => {
    const pool = visibleItems.length > 0 ? visibleItems : combinedItems;
    if (pool.length === 0) return;
    const pick = pool[Math.floor(Math.random() * pool.length)];
    onSurpriseMe(pick);
  };

  return (
    <div style={{ display: "grid", gap: 20 }}>
      {/* Hero Banner */}
      <div
        className="glass-panel"
        style={{
          padding: "18px 20px",
          display: "flex",
          justifyContent: "space-between",
          alignItems: "center",
          gap: 14,
          flexWrap: "wrap",
          borderColor: "var(--border-strong)",
        }}
      >
        <div style={{ display: "grid", gap: 4, maxWidth: 680 }}>
          <div style={{ display: "flex", alignItems: "center", gap: 8 }}>
            <Smile size={20} color="var(--accent)" />
            <h2 style={{ margin: 0, fontSize: 20 }}>
              Comedy Vault — Chaplin, Mr. Bean &amp; Modern Laughs
            </h2>
          </div>
          <div style={{ fontSize: 13, color: "var(--text-muted)", lineHeight: 1.5 }}>
            Ordered chronologically across{" "}
            <strong>{combinedItems.length} classic shorts &amp; comedy features</strong> and{" "}
            <strong>{comedySeries.length} curated collections</strong> — from Charlie Chaplin (1914)
            &amp; Buster Keaton (1920) to Mr. Bean (1995) and contemporary hits.
          </div>
        </div>
        <button
          type="button"
          className="pill-btn primary"
          onClick={handleRandomPick}
        >
          <Shuffle size={15} /> Surprise Me (Random Gem)
        </button>
      </div>

      {/* Scope + Comprehensive Sort Bar */}
      <div style={{ display: "flex", gap: 8, flexWrap: "wrap", alignItems: "center", justifyContent: "space-between" }}>
        <div className="segmented-control" role="group" aria-label="Comedy era scope">
          {(
            [
              ["ALL", "All Comedy"],
              ["CLASSIC", "Classic & Silent (<2000)"],
              ["MODERN", "Modern (2000+)"],
            ] as const
          ).map(([id, label]) => (
            <button
              key={id}
              type="button"
              className={`seg-btn ${scope === id ? "active" : ""}`}
              onClick={() => setScope(id)}
            >
              {label}
            </button>
          ))}
        </div>

        <div style={{ display: "flex", gap: 6, flexWrap: "wrap", alignItems: "center" }}>
          <button
            type="button"
            className={`pill-btn compact ${order === "NEWEST" ? "primary" : ""}`}
            onClick={() => setOrder("NEWEST")}
          >
            <ArrowDownNarrowWide size={13} /> Newest → Oldest
          </button>
          <button
            type="button"
            className={`pill-btn compact ${order === "OLDEST" ? "primary" : ""}`}
            onClick={() => setOrder("OLDEST")}
          >
            <ArrowUpNarrowWide size={13} /> Oldest → Newest
          </button>
          <button
            type="button"
            className={`pill-btn compact ${order === "TITLE_ASC" ? "primary" : ""}`}
            onClick={() => setOrder("TITLE_ASC")}
          >
            <ArrowDownAZ size={13} /> A → Z
          </button>
          <button
            type="button"
            className={`pill-btn compact ${order === "TITLE_DESC" ? "primary" : ""}`}
            onClick={() => setOrder("TITLE_DESC")}
          >
            <ArrowUpAZ size={13} /> Z → A
          </button>
          <button
            type="button"
            className={`pill-btn compact ${order === "RATING" ? "primary" : ""}`}
            onClick={() => setOrder("RATING")}
          >
            <Star size={13} /> Top Rated
          </button>
        </div>
      </div>

      {/* Decade Timeline Pills */}
      <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
        {DECADE_BUCKETS.map((b) => {
          const count = decadeCounts[b.id] || 0;
          if (b.id !== "ALL" && count === 0) return null;
          return (
            <button
              key={b.id}
              type="button"
              className={`pill-btn compact ${decade === b.id ? "primary" : ""}`}
              onClick={() => setDecade(b.id)}
            >
              {b.label} ({count})
            </button>
          );
        })}
      </div>

      {/* Curated Classic & Comedy Collections */}
      {comedySeries.length > 0 && decade === "ALL" && (
        <div style={{ display: "grid", gap: 10 }}>
          <div style={{ fontSize: 16, fontWeight: 700 }}>
            Comedy Collections ({comedySeries.length})
          </div>
          <div className="rail-scroll">
            {comedySeries.map((show) => (
              <div
                key={show.seriesId}
                className="media-card"
                onClick={() => onOpenSeries(show)}
              >
                <div className="thumb-wrap ratio-wide">
                  <SmartMediaImage
                    src={show.posterUrl || show.backdropUrl}
                    alt={show.title}
                    category="Comedy"
                    aspectClass="WIDESCREEN_16_9"
                  />
                  <div className="thumb-vignette" />
                  <span className="card-micro-badge verified">
                    {show.releaseYear > 0 ? `${show.releaseYear} • ` : ""}
                    {show.episodeCount} EP
                  </span>
                </div>
                <div className="card-body">
                  <div className="card-title">{show.title}</div>
                  <div className="card-meta" style={{ display: "flex", alignItems: "center", gap: 5 }}>
                    <FlagBadge
                      code={show.episodes?.[0]?.countryCode || regionFlagCode(show.regionPillar)}
                      countryName={show.episodes?.[0]?.countryName || regionLabel(show.regionPillar)}
                      size={12}
                    />
                    <span>
                      {show.language} • {show.episodeCount} ordered eps
                    </span>
                  </div>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Chronological All Comedy Grid */}
      <div style={{ display: "grid", gap: 10 }}>
        <div style={{ fontSize: 16, fontWeight: 700 }}>
          {order === "OLDEST"
            ? "Chronological Timeline (Oldest → Newest)"
            : order === "NEWEST"
            ? "Latest First (Newest → Oldest)"
            : order === "TITLE_ASC"
            ? "Alphabetical (A → Z)"
            : order === "TITLE_DESC"
            ? "Reverse Alphabetical (Z → A)"
            : "Highest Rated Comedy"}{" "}
          ({visibleItems.length})
        </div>
        {visibleItems.length === 0 ? (
          <div
            style={{
              padding: 32,
              textAlign: "center",
              background: "var(--surface)",
              border: "1px solid var(--border)",
              borderRadius: 14,
              color: "var(--text-muted)",
            }}
          >
            No comedy titles in this era filter. Select All Eras to browse everything.
          </div>
        ) : (
          <div className="media-grid wide-grid">
            {visibleItems.slice(0, 96).map((item) => (
              <div
                key={item.id}
                className="media-card"
                onClick={() => onPlayItem(item)}
              >
                <div className="thumb-wrap ratio-wide">
                  <SmartMediaImage
                    src={item.posterUrl || item.logoUrl}
                    alt={item.name}
                    category="Comedy"
                    aspectClass="WIDESCREEN_16_9"
                  />
                  <div className="thumb-vignette" />
                  <span className="card-micro-badge">
                    {item.releaseYear > 0 ? `${item.releaseYear} • ` : ""}
                    {item.qualityLabel || "HD"}
                  </span>
                </div>
                <div className="card-body">
                  <div className="card-title">{item.name}</div>
                  <div className="card-meta" style={{ display: "flex", alignItems: "center", gap: 5 }}>
                    <FlagBadge code={item.countryCode} countryName={item.countryName} size={12} />
                    <span>
                      {item.seriesTitle || item.language} • ★ {(item.ratingScore || 4.5).toFixed(1)}
                    </span>
                  </div>
                </div>
              </div>
            ))}
          </div>
        )}
        {visibleItems.length > 0 && (
          <div style={{ display: "flex", justifyContent: "center", paddingTop: 4 }}>
            <button type="button" className="pill-btn compact" onClick={handleRandomPick}>
              <Play size={12} /> Play Another Random Comedy
            </button>
          </div>
        )}
      </div>
    </div>
  );
}
