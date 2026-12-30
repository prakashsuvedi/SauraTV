import { useMemo, useState } from "react";
import { Bell, ChevronDown, ChevronUp, Clock, Play, Tv } from "lucide-react";
import type { CatalogItem, EpgProgram, ReminderItem } from "../types";
import { apiUrl, isBackendProxyLikelyAvailable } from "../services/apiClient";
import { buildFallbackThumbnail, buildYouTubeEmbedUrl, extractYouTubeVideoId } from "../services/streamUtils";

interface GuideViewProps {
  channels: CatalogItem[];
  programs: EpgProgram[];
  reminders: ReminderItem[];
  onPlayChannel: (item: CatalogItem) => void;
  onToggleReminder: (channel: CatalogItem, program: EpgProgram) => void;
}

export function LiveGuideView({
  channels,
  programs,
  reminders,
  onPlayChannel,
  onToggleReminder,
}: GuideViewProps) {
  const [filterCat, setFilterCat] = useState("ALL");
  const nowMs = Date.now();

  const liveChannels = useMemo(() => {
    const base = channels.filter((c) => c.sourceType === "LIVE_TV");
    if (filterCat === "ALL") return base.slice(0, 60);
    return base.filter((c) => c.category.toLowerCase() === filterCat.toLowerCase()).slice(0, 60);
  }, [channels, filterCat]);

  const categories = ["ALL", "News", "Entertainment", "Sports", "Music", "Devotional"];
  const reminderIds = useMemo(() => new Set(reminders.map((r) => r.programId)), [reminders]);

  return (
    <div className="page-container">
      <div className="section-header">
        <div>
          <h1 style={{ margin: 0, fontSize: 26 }}>Live TV & XMLTV Program Guide</h1>
          <p style={{ margin: "4px 0 0", color: "var(--text-muted)", fontSize: 14 }}>
            Real-time broadcast schedule with live progress and one-click desktop alerts.
          </p>
        </div>
        <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
          {categories.map((cat) => (
            <button
              key={cat}
              type="button"
              className={`pill-btn ${filterCat === cat ? "primary" : ""}`}
              onClick={() => setFilterCat(cat)}
            >
              {cat}
            </button>
          ))}
        </div>
      </div>

      <div style={{ display: "flex", flexDirection: "column", gap: 12 }}>
        {liveChannels.map((ch) => {
          const chProgs = programs.filter((p) => p.channelId === ch.id).slice(0, 3);
          return (
            <div
              key={ch.id}
              style={{
                display: "grid",
                gridTemplateColumns: "minmax(210px, 260px) 1fr",
                gap: 14,
                background: "var(--surface)",
                border: "1px solid var(--border)",
                borderRadius: 14,
                padding: 14,
                alignItems: "center",
              }}
            >
              <div style={{ display: "flex", alignItems: "center", gap: 12 }}>
                <img
                  src={ch.logoUrl || buildFallbackThumbnail(ch.name, ch.category)}
                  alt={ch.name}
                  style={{ width: 64, height: 42, objectFit: "cover", borderRadius: 8 }}
                />
                <div style={{ minWidth: 0 }}>
                  <div style={{ fontWeight: 700, fontSize: 14, overflow: "hidden", textOverflow: "ellipsis", whiteSpace: "nowrap" }}>
                    {ch.name}
                  </div>
                  <div style={{ fontSize: 12, color: "var(--text-muted)" }}>
                    {ch.flagEmoji} {ch.language}
                  </div>
                  <button
                    type="button"
                    className="pill-btn primary"
                    style={{ marginTop: 6, padding: "4px 10px", fontSize: 12 }}
                    onClick={() => onPlayChannel(ch)}
                  >
                    <Tv size={12} /> Watch Live
                  </button>
                </div>
              </div>

              <div
                style={{
                  display: "grid",
                  gridTemplateColumns: "repeat(auto-fit, minmax(180px, 1fr))",
                  gap: 10,
                }}
              >
                {chProgs.length === 0 ? (
                  <div style={{ color: "var(--text-muted)", fontSize: 13 }}>
                    24/7 Live Feed • {ch.description || ch.category}
                  </div>
                ) : (
                  chProgs.map((prog) => {
                    const isNow = nowMs >= prog.startTimeMillis && nowMs <= prog.endTimeMillis;
                    const pct = isNow
                      ? Math.min(
                          100,
                          Math.max(
                            4,
                            ((nowMs - prog.startTimeMillis) /
                              Math.max(1, prog.endTimeMillis - prog.startTimeMillis)) *
                              100
                          )
                        )
                      : 0;
                    const timeStr = new Date(prog.startTimeMillis).toLocaleTimeString([], {
                      hour: "2-digit",
                      minute: "2-digit",
                    });
                    const reminded = reminderIds.has(prog.id);

                    return (
                      <div
                        key={prog.id}
                        style={{
                          padding: 10,
                          borderRadius: 10,
                          background: "var(--surface-elevated)",
                          border: `1px solid ${isNow ? "var(--accent)" : "var(--border)"}`,
                        }}
                      >
                        <div
                          style={{
                            display: "flex",
                            justifyContent: "space-between",
                            alignItems: "center",
                            fontSize: 11,
                            color: isNow ? "var(--accent)" : "var(--text-muted)",
                            fontWeight: 700,
                          }}
                        >
                          <span className="tabular-nums">
                            <Clock size={11} style={{ verticalAlign: "middle", marginRight: 4 }} />
                            {isNow ? "ON NOW" : timeStr}
                          </span>
                          {!isNow && (
                            <button
                              type="button"
                              onClick={() => onToggleReminder(ch, prog)}
                              style={{
                                background: "transparent",
                                border: "none",
                                color: reminded ? "#22C58B" : "var(--text-muted)",
                                cursor: "pointer",
                                fontSize: 11,
                                fontWeight: 700,
                                display: "inline-flex",
                                alignItems: "center",
                                gap: 3,
                              }}
                            >
                              <Bell size={11} /> {reminded ? "Set" : "Remind"}
                            </button>
                          )}
                        </div>
                        <div style={{ fontWeight: 600, fontSize: 13, marginTop: 4 }}>{prog.title}</div>
                        {isNow && (
                          <div className="progress-bar-track" style={{ marginTop: 8, borderRadius: 4 }}>
                            <div className="progress-bar-fill" style={{ width: `${pct}%` }} />
                          </div>
                        )}
                      </div>
                    );
                  })
                )}
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
}

interface ShortsViewProps {
  shorts: CatalogItem[];
  onOpenPlayer: (item: CatalogItem) => void;
}

export function ShortsFeedView({ shorts, onOpenPlayer }: ShortsViewProps) {
  const [activeIndex, setActiveIndex] = useState(0);
  const current = shorts[activeIndex] || shorts[0];

  if (!current) {
    return (
      <div className="page-container">
        <p style={{ color: "var(--text-muted)" }}>No short reels available in catalog.</p>
      </div>
    );
  }

  const ytId = extractYouTubeVideoId(current.streamUrl);

  return (
    <div className="page-container" style={{ display: "flex", flexDirection: "column", alignItems: "center" }}>
      <div className="section-header" style={{ width: "100%", maxWidth: 520 }}>
        <h1 style={{ margin: 0, fontSize: 24 }}>SauraTV Reels & Shorts</h1>
        <span style={{ fontSize: 13, color: "var(--text-muted)" }} className="tabular-nums">
          {activeIndex + 1} / {shorts.length}
        </span>
      </div>

      <div
        style={{
          width: "100%",
          maxWidth: 420,
          aspectRatio: "9 / 16",
          maxHeight: "74vh",
          background: "#030712",
          borderRadius: 22,
          border: "1px solid var(--border)",
          overflow: "hidden",
          position: "relative",
          display: "flex",
          alignItems: "center",
          justifyContent: "center",
        }}
      >
        {ytId ? (
          <iframe
            key={current.id}
            title={current.name}
            src={buildYouTubeEmbedUrl(ytId)}
            style={{ width: "100%", height: "100%", border: 0 }}
            allow="autoplay; encrypted-media; picture-in-picture"
            allowFullScreen
          />
        ) : (
          <video
            key={current.id}
            src={
              isBackendProxyLikelyAvailable()
                ? apiUrl(`/api/proxy/stream?url=${encodeURIComponent(current.streamUrl)}`)
                : current.streamUrl
            }
            controls
            autoPlay
            loop
            playsInline
            style={{ width: "100%", height: "100%", objectFit: "cover" }}
          />
        )}

        <div
          style={{
            position: "absolute",
            right: 12,
            top: "50%",
            transform: "translateY(-50%)",
            display: "flex",
            flexDirection: "column",
            gap: 10,
          }}
        >
          <button
            type="button"
            className="pill-btn"
            aria-label="Previous reel"
            onClick={() => setActiveIndex((i) => (i - 1 + shorts.length) % shorts.length)}
          >
            <ChevronUp size={18} />
          </button>
          <button
            type="button"
            className="pill-btn"
            aria-label="Next reel"
            onClick={() => setActiveIndex((i) => (i + 1) % shorts.length)}
          >
            <ChevronDown size={18} />
          </button>
        </div>
      </div>

      <div
        style={{
          width: "100%",
          maxWidth: 420,
          marginTop: 12,
          display: "flex",
          alignItems: "center",
          justifyContent: "space-between",
          gap: 10,
        }}
      >
        <div>
          <div style={{ fontWeight: 700 }}>{current.name}</div>
          <div style={{ fontSize: 12, color: "var(--text-muted)" }}>
            {current.creatorHandle} • {current.language}
          </div>
        </div>
        <button type="button" className="pill-btn primary" onClick={() => onOpenPlayer(current)}>
          <Play size={14} /> Theater
        </button>
      </div>
    </div>
  );
}
