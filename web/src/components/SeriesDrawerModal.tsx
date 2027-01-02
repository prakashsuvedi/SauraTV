import { useEffect, useMemo, useState } from "react";
import { Bell, CheckCircle2, Play, Share2, Shuffle, X } from "lucide-react";
import { regionFlagCode, regionLabel } from "../services/shardClient";
import type { CatalogItem, SeriesShowGroup, WatchHistoryEntry } from "../types";
import { FlagBadge } from "./FlagBadge";
import { SmartMediaImage } from "./SmartMediaImage";
import { SpoilerRecapBox } from "./SpoilerRecapBox";

type EpisodeSortOrder = "OLDEST" | "NEWEST" | "EP_ASC" | "TITLE_ASC" | "TITLE_DESC";

interface SeriesDrawerModalProps {
  show: SeriesShowGroup | null;
  watchHistory: Record<string, WatchHistoryEntry>;
  followedIds: Set<string>;
  onClose: () => void;
  onPlayEpisode: (ep: CatalogItem) => void;
  onToggleEpisodeComplete?: (ep: CatalogItem, completed: boolean) => void;
  onToggleFollow: (id: string, label: string) => void;
  onShare: (title: string, id: string) => void;
}

export function SeriesDrawerModal({
  show,
  watchHistory,
  followedIds,
  onClose,
  onPlayEpisode,
  onToggleEpisodeComplete,
  onToggleFollow,
  onShare,
}: SeriesDrawerModalProps) {
  const [selectedSeason, setSelectedSeason] = useState<number>(1);
  const [epSort, setEpSort] = useState<EpisodeSortOrder>("EP_ASC");

  const isClassicChrono = useMemo(() => {
    if (!show) return false;
    return (
      show.seriesKind === "CLASSIC_COMEDY" ||
      show.seriesId.startsWith("arc_series_") ||
      show.seriesId === "series_yt_mrbean" ||
      /chaplin|keaton|stooges|slapstick|mr\s*bean/i.test(show.title)
    );
  }, [show]);

  const isCrimeYearWise = show?.seriesKind === "CRIME_ANTHOLOGY";

  const seasons = useMemo(() => {
    if (!show) return [1];
    const set = new Set(show.episodes.map((e) => e.seasonNumber || 1));
    const arr = Array.from(set).sort((a, b) => a - b);
    return isCrimeYearWise ? arr.reverse() : arr;
  }, [show, isCrimeYearWise]);

  useEffect(() => {
    if (show) {
      setEpSort(isClassicChrono ? "OLDEST" : "EP_ASC");
      setSelectedSeason(seasons[0] ?? 1);
    }
  }, [show, isClassicChrono, seasons]);

  if (!show) return null;

  const activeSeason = seasons.includes(selectedSeason) ? selectedSeason : seasons[0];
  const baseEpisodes = show.episodes.filter((e) => (e.seasonNumber || 1) === activeSeason);
  const seasonLabel = (s: number) => {
    const custom = show.seasonLabels?.[String(s)];
    if (custom) return custom;
    if (s >= 1900 && s <= 2100) return `Year ${s}`;
    return `Season ${s}`;
  };
  const isLearningTrack = show.seriesKind === "LEARNING_TRACK";
  const seriesKindBadge =
    show.seriesKind === "DEVOTIONAL_EPIC"
      ? "🕉️ Devotional Epic"
      : show.seriesKind === "CRIME_ANTHOLOGY"
        ? "🕵️ Crime Anthology • Year-Wise"
        : show.seriesKind === "HORROR_ANTHOLOGY"
          ? "👻 Horror Anthology"
          : show.seriesKind === "KIDS_SERIES"
            ? "🧸 Kids Series Playlist"
            : show.seriesKind === "EARLY_CINEMA_DOC"
              ? "🎬 Early Cinema Milestones"
              : show.seriesKind === "LEARNING_TRACK"
                ? "🎓 Step-Wise Training Track"
                : show.seriesKind === "DOCUMENTARY_SERIES"
                  ? "🌍 Documentary Playlist"
                  : show.seriesKind === "CLASSIC_COMEDY"
                    ? "🎭 Comedy Series"
                    : "📺 Series Playlist";
  const visibleEpisodes = [...baseEpisodes].sort((a, b) => {
    switch (epSort) {
      case "NEWEST":
        return (b.releaseYear || 0) - (a.releaseYear || 0) || a.name.localeCompare(b.name);
      case "OLDEST":
        return (a.releaseYear || 9999) - (b.releaseYear || 9999) || a.name.localeCompare(b.name);
      case "TITLE_ASC":
        return a.name.localeCompare(b.name);
      case "TITLE_DESC":
        return b.name.localeCompare(a.name);
      case "EP_ASC":
      default:
        return (a.episodeNumber || 0) - (b.episodeNumber || 0) || a.name.localeCompare(b.name);
    }
  });

  const watchedCount = show.episodes.filter((e) => watchHistory[e.id]?.completed).length;
  const pct = Math.round((watchedCount / Math.max(1, show.episodes.length)) * 100);
  const nextUp =
    visibleEpisodes.find((e) => !watchHistory[e.id]?.completed) || visibleEpisodes[0] || show.episodes[0];
  const isFollowed = followedIds.has(show.seriesId);
  const years = show.episodes.map((e) => e.releaseYear || 0).filter((y) => y > 0);
  const yearRange =
    years.length > 0
      ? Math.min(...years) === Math.max(...years)
        ? `${Math.min(...years)}`
        : `${Math.min(...years)}–${Math.max(...years)}`
      : "";

  return (
    <div
      className="modal-backdrop"
      role="dialog"
      aria-modal="true"
      aria-label={`${show.title} episodes`}
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
    >
      <div className="series-drawer">
        <div className="series-drawer-hero">
          <SmartMediaImage
            src={show.backdropUrl || show.posterUrl}
            alt={show.title}
            category={show.category}
            aspectClass="WIDESCREEN_16_9"
            style={{ width: "100%", height: "100%", objectFit: "cover" }}
          />
          <div className="series-drawer-scrim">
            <button
              type="button"
              className="sidebar-toggle-btn"
              style={{ position: "absolute", top: 14, right: 14 }}
              onClick={onClose}
              aria-label="Close series drawer"
            >
              <X size={16} />
            </button>
            <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
              <span className="badge verified">
                <FlagBadge code={regionFlagCode(show.regionPillar)} countryName={regionLabel(show.regionPillar)} showLabel size={13} />
              </span>
              <span className="badge quality">{seriesKindBadge}</span>
              <span className="badge quality">
                {show.seasonCount} {isCrimeYearWise ? (show.seasonCount === 1 ? "Year" : "Years") : "S"} • {show.episodeCount} Episodes
              </span>
              {yearRange && <span className="badge quality">{yearRange}</span>}
              <span className="badge quality">Value {Math.round(show.valueScore)}</span>
            </div>
            <h2 style={{ margin: "6px 0 4px", fontSize: 26 }}>{show.title}</h2>
            <p style={{ margin: 0, fontSize: 13, color: "var(--text-muted)", maxWidth: 620 }}>
              {show.description}
            </p>
            <div style={{ display: "flex", gap: 8, marginTop: 12, flexWrap: "wrap", alignItems: "center" }}>
              {nextUp && (
                <button
                  type="button"
                  className="pill-btn primary"
                  onClick={() => {
                    onPlayEpisode(nextUp);
                    onClose();
                  }}
                >
                  <Play size={14} fill="currentColor" />
                  {watchedCount > 0
                    ? `Resume ${isLearningTrack ? "Step" : "Ep"} ${nextUp.episodeNumber || 1}`
                    : isLearningTrack
                      ? "Start Step 1"
                      : "Start Watching"}
                </button>
              )}
              {visibleEpisodes.length > 1 && (
                <button
                  type="button"
                  className="pill-btn"
                  onClick={() => {
                    const pick = visibleEpisodes[Math.floor(Math.random() * visibleEpisodes.length)];
                    onPlayEpisode(pick);
                    onClose();
                  }}
                >
                  <Shuffle size={14} /> Shuffle
                </button>
              )}
              <button
                type="button"
                className="pill-btn"
                onClick={() => onToggleFollow(show.seriesId, show.title)}
              >
                {isFollowed ? (
                  <>
                    <CheckCircle2 size={14} color="#22C58B" /> Following
                  </>
                ) : (
                  <>
                    <Bell size={14} /> Follow Series
                  </>
                )}
              </button>
              <button
                type="button"
                className="pill-btn"
                onClick={() => onShare(show.title, show.seriesId)}
              >
                <Share2 size={14} /> Share
              </button>
            </div>
            {watchedCount > 0 && (
              <div style={{ marginTop: 12, maxWidth: 320 }}>
                <div style={{ fontSize: 11, color: "var(--accent-soft)", marginBottom: 4 }}>
                  {watchedCount} / {show.episodes.length} completed ({pct}%)
                </div>
                <div className="consensus-track">
                  <div className="consensus-fill" style={{ width: `${pct}%` }} />
                </div>
              </div>
            )}
            <div style={{ marginTop: 10 }}>
              <SpoilerRecapBox
                itemId={show.seriesId}
                title={show.title}
                description={`${show.description} ${visibleEpisodes.slice(0, 3).map((e) => `${e.name}: ${e.description}`).join(" ")}`}
                progressPct={pct}
                compact
              />
            </div>
          </div>
        </div>

        <div style={{ padding: 18 }}>
          <div style={{ display: "flex", gap: 8, flexWrap: "wrap", justifyContent: "space-between", alignItems: "center", marginBottom: 14 }}>
            <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
              {seasons.length > 1 &&
                seasons.map((s) => {
                  const epCount = show.episodes.filter((e) => (e.seasonNumber || 1) === s).length;
                  return (
                    <button
                      key={s}
                      type="button"
                      className={`pill-btn compact ${activeSeason === s ? "primary" : ""}`}
                      onClick={() => setSelectedSeason(s)}
                    >
                      {seasonLabel(s)} ({epCount})
                    </button>
                  );
                })}
            </div>
            <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
              {(
                [
                  ["OLDEST", "Oldest → Newest"],
                  ["NEWEST", "Newest → Oldest"],
                  ["EP_ASC", "Ep #"],
                  ["TITLE_ASC", "A → Z"],
                  ["TITLE_DESC", "Z → A"],
                ] as Array<[EpisodeSortOrder, string]>
              ).map(([id, label]) => (
                <button
                  key={id}
                  type="button"
                  className={`pill-btn compact ${epSort === id ? "primary" : ""}`}
                  onClick={() => setEpSort(id)}
                >
                  {label}
                </button>
              ))}
            </div>
          </div>

          <div style={{ display: "flex", flexDirection: "column", gap: 8, maxHeight: "44vh", overflowY: "auto" }}>
            {visibleEpisodes.map((ep, idx) => {
              const hist = watchHistory[ep.id];
              const done = Boolean(hist?.completed);
              return (
                <div
                  key={ep.id}
                  onClick={() => {
                    onPlayEpisode(ep);
                    onClose();
                  }}
                  role="button"
                  tabIndex={0}
                  onKeyDown={(e) => {
                    if (e.key === "Enter") {
                      onPlayEpisode(ep);
                      onClose();
                    }
                  }}
                  style={{
                    display: "flex",
                    alignItems: "center",
                    gap: 12,
                    padding: "10px 12px",
                    borderRadius: 12,
                    background: "var(--surface)",
                    border: "1px solid var(--border)",
                    cursor: "pointer",
                  }}
                >
                  <div style={{ width: 96, flexShrink: 0, borderRadius: 8, overflow: "hidden" }}>
                    <SmartMediaImage
                      src={ep.posterUrl || ep.logoUrl}
                      alt={ep.name}
                      category="Series"
                      aspectClass="WIDESCREEN_16_9"
                      style={{ width: "100%", height: 54, objectFit: "cover", display: "block" }}
                    />
                  </div>
                  <div style={{ flex: 1, minWidth: 0 }}>
                    <div className="card-title" style={{ display: "flex", alignItems: "center", gap: 6, flexWrap: "wrap" }}>
                      {done && <CheckCircle2 size={13} color="#22C58B" />}
                      <span style={{ color: "var(--accent-soft)", fontSize: 12 }}>
                        {isLearningTrack ? `Step ${ep.episodeNumber || idx + 1}` : `E${ep.episodeNumber || idx + 1}`}
                      </span>
                      {ep.releaseYear > 0 && (
                        <span
                          style={{
                            fontSize: 10.5,
                            fontWeight: 700,
                            color: "var(--accent)",
                            background: "color-mix(in srgb, var(--accent) 14%, transparent)",
                            padding: "1px 6px",
                            borderRadius: 999,
                          }}
                        >
                          {ep.releaseYear}
                        </span>
                      )}
                      <span>{ep.name}</span>
                    </div>
                    <div className="card-meta">{ep.durationLabel || "Episode"} • {ep.qualityLabel}</div>
                  </div>
                  {onToggleEpisodeComplete && (
                    <button
                      type="button"
                      className={`pill-btn compact ${done ? "primary" : ""}`}
                      aria-label={done ? `Mark ${ep.name} incomplete` : `Mark ${ep.name} complete`}
                      title={done ? "Completed (click to undo)" : "Mark complete"}
                      data-testid={`toggle-complete-${ep.id}`}
                      onClick={(e) => {
                        e.stopPropagation();
                        onToggleEpisodeComplete(ep, !done);
                      }}
                      style={{ flexShrink: 0, display: "inline-flex", alignItems: "center", gap: 4 }}
                    >
                      <CheckCircle2 size={14} color={done ? "#FFFFFF" : "#22C58B"} />
                      {done ? "Done" : "Mark"}
                    </button>
                  )}
                  <Play size={16} color="var(--accent)" />
                </div>
              );
            })}
          </div>
        </div>
      </div>
    </div>
  );
}
