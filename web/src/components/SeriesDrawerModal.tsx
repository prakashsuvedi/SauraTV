import { useMemo, useState } from "react";
import { Bell, CheckCircle2, Play, Share2, X } from "lucide-react";
import { regionFlagCode, regionLabel } from "../services/shardClient";
import type { CatalogItem, SeriesShowGroup, WatchHistoryEntry } from "../types";
import { FlagBadge } from "./FlagBadge";
import { SmartMediaImage } from "./SmartMediaImage";

interface SeriesDrawerModalProps {
  show: SeriesShowGroup | null;
  watchHistory: Record<string, WatchHistoryEntry>;
  followedIds: Set<string>;
  onClose: () => void;
  onPlayEpisode: (ep: CatalogItem) => void;
  onToggleFollow: (id: string, label: string) => void;
  onShare: (title: string, id: string) => void;
}

export function SeriesDrawerModal({
  show,
  watchHistory,
  followedIds,
  onClose,
  onPlayEpisode,
  onToggleFollow,
  onShare,
}: SeriesDrawerModalProps) {
  const [selectedSeason, setSelectedSeason] = useState<number>(1);

  const seasons = useMemo(() => {
    if (!show) return [1];
    const set = new Set(show.episodes.map((e) => e.seasonNumber || 1));
    return Array.from(set).sort((a, b) => a - b);
  }, [show]);

  if (!show) return null;

  const activeSeason = seasons.includes(selectedSeason) ? selectedSeason : seasons[0];
  const visibleEpisodes = show.episodes.filter((e) => (e.seasonNumber || 1) === activeSeason);
  const watchedCount = show.episodes.filter((e) => watchHistory[e.id]?.completed).length;
  const pct = Math.round((watchedCount / Math.max(1, show.episodes.length)) * 100);
  const nextUp =
    show.episodes.find((e) => !watchHistory[e.id]?.completed) || show.episodes[0];
  const isFollowed = followedIds.has(show.seriesId);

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
              <span className="badge quality">
                {show.seasonCount}S • {show.episodeCount} Episodes
              </span>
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
                  {watchedCount > 0 ? `Resume Ep ${nextUp.episodeNumber || 1}` : "Start Watching"}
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
          </div>
        </div>

        <div style={{ padding: 18 }}>
          {seasons.length > 1 && (
            <div style={{ display: "flex", gap: 6, flexWrap: "wrap", marginBottom: 14 }}>
              {seasons.map((s) => (
                <button
                  key={s}
                  type="button"
                  className={`pill-btn compact ${activeSeason === s ? "primary" : ""}`}
                  onClick={() => setSelectedSeason(s)}
                >
                  Season {s}
                </button>
              ))}
            </div>
          )}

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
                    <div className="card-title" style={{ display: "flex", alignItems: "center", gap: 6 }}>
                      {done && <CheckCircle2 size={13} color="#22C58B" />}
                      <span style={{ color: "var(--accent-soft)", fontSize: 12 }}>
                        E{ep.episodeNumber || idx + 1}
                      </span>
                      <span>{ep.name}</span>
                    </div>
                    <div className="card-meta">{ep.durationLabel || "Episode"} • {ep.qualityLabel}</div>
                  </div>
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
