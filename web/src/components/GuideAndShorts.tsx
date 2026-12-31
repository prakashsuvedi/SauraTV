import { useEffect, useMemo, useState } from "react";
import { Bell, ChevronDown, ChevronUp, Clock, Play, Search, Tv } from "lucide-react";
import type { CatalogItem, EpgProgram, ReminderItem } from "../types";
import { apiUrl, isBackendProxyLikelyAvailable } from "../services/apiClient";
import { buildYouTubeEmbedUrl, extractYouTubeVideoId } from "../services/streamUtils";
import { FlagBadge } from "./FlagBadge";
import { SmartMediaImage } from "./SmartMediaImage";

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
  const [filterCountry, setFilterCountry] = useState("ALL");
  const [localQuery, setLocalQuery] = useState("");
  const [visibleLimit, setVisibleLimit] = useState(50);
  const [nowMs, setNowMs] = useState(() => Date.now());

  useEffect(() => {
    const id = window.setInterval(() => setNowMs(Date.now()), 60_000);
    return () => window.clearInterval(id);
  }, []);

  const epgByChannelId = useMemo(() => {
    const map = new Map<string, EpgProgram[]>();
    for (const p of programs) {
      const list = map.get(p.channelId);
      if (list) list.push(p);
      else map.set(p.channelId, [p]);
    }
    return map;
  }, [programs]);

  const allLive = useMemo(
    () => channels.filter((c) => c.sourceType === "LIVE_TV"),
    [channels]
  );

  const filteredLive = useMemo(() => {
    const q = localQuery.trim().toLowerCase();
    return allLive.filter((ch) => {
      const catOk =
        filterCat === "ALL" || ch.category.toLowerCase() === filterCat.toLowerCase();
      const countryOk =
        filterCountry === "ALL" ||
        (filterCountry === "NP" &&
          (ch.countryCode === "np" || ch.language.toLowerCase().includes("nepali"))) ||
        (filterCountry === "IN" && ch.countryCode === "in") ||
        (filterCountry === "US" && ch.countryCode === "us") ||
        (filterCountry === "GB" && ch.countryCode === "gb") ||
        (filterCountry === "GL" && ch.countryCode === "gl");
      const qOk =
        !q ||
        `${ch.name} ${ch.category} ${ch.language} ${ch.countryName}`.toLowerCase().includes(q);
      return catOk && countryOk && qOk;
    });
  }, [allLive, filterCat, filterCountry, localQuery]);

  const displayedLive = filteredLive.slice(0, visibleLimit);
  const categories = ["ALL", "News", "Entertainment", "Sports", "Movies", "Music", "Devotional", "Kids"];
  const countries = [
    { code: "ALL", label: "All Regions", flag: "" },
    { code: "NP", label: "Nepal", flag: "np" },
    { code: "IN", label: "India", flag: "in" },
    { code: "US", label: "USA", flag: "us" },
    { code: "GB", label: "UK", flag: "gb" },
    { code: "GL", label: "Global", flag: "" },
  ];
  const reminderIds = useMemo(() => new Set(reminders.map((r) => r.programId)), [reminders]);

  return (
    <div className="page-container">
      <div className="section-header" style={{ alignItems: "flex-start" }}>
        <div>
          <h1 style={{ margin: 0, fontSize: 28 }}>Live TV & Program Guide</h1>
          <p style={{ margin: "4px 0 0", color: "var(--text-muted)", fontSize: 14 }}>
            Showing {displayedLive.length} of {filteredLive.length} verified Live TV channels ({allLive.length} total available).
          </p>
        </div>
        <div className="search-box" style={{ maxWidth: 300 }}>
          <Search size={15} color="var(--text-muted)" />
          <input
            type="search"
            value={localQuery}
            onChange={(e) => {
              setLocalQuery(e.target.value);
              setVisibleLimit(50);
            }}
            placeholder="Filter guide channels..."
          />
        </div>
      </div>

      <div style={{ display: "flex", gap: 8, flexWrap: "wrap", marginBottom: 10 }}>
        {countries.map((c) => (
          <button
            key={c.code}
            type="button"
            className={`pill-btn compact ${filterCountry === c.code ? "primary" : ""}`}
            onClick={() => {
              setFilterCountry(c.code);
              setVisibleLimit(50);
            }}
          >
            {c.code !== "ALL" && <FlagBadge code={c.flag} countryName={c.label} size={13} />}
            <span>{c.label}</span>
          </button>
        ))}
      </div>
      <div style={{ display: "flex", gap: 8, flexWrap: "wrap", marginBottom: 18 }}>
        {categories.map((cat) => (
          <button
            key={cat}
            type="button"
            className={`pill-btn compact ${filterCat === cat ? "primary" : ""}`}
            onClick={() => {
              setFilterCat(cat);
              setVisibleLimit(50);
            }}
          >
            {cat}
          </button>
        ))}
      </div>

      <div style={{ display: "flex", flexDirection: "column", gap: 10 }}>
        {displayedLive.map((ch) => {
          const chProgs = (epgByChannelId.get(ch.id) || []).slice(0, 3);
          return (
            <div key={ch.id} className="guide-row-card">
              <div style={{ display: "flex", alignItems: "center", gap: 12, minWidth: 0 }}>
                <div className="guide-logo-plate">
                  <SmartMediaImage
                    src={ch.logoUrl}
                    alt={ch.name}
                    category={ch.category}
                    aspectClass="WIDESCREEN_16_9"
                  />
                </div>
                <div style={{ minWidth: 0, flex: 1 }}>
                  <div className="card-title" style={{ whiteSpace: "nowrap", overflow: "hidden", textOverflow: "ellipsis" }}>
                    {ch.name}
                  </div>
                  <div className="card-meta" style={{ marginTop: 2, display: "flex", alignItems: "center", gap: 5 }}>
                    <FlagBadge code={ch.countryCode} countryName={ch.countryName} size={12} />
                    <span>{ch.language} • {ch.category}</span>
                  </div>
                  <button
                    type="button"
                    className="pill-btn primary compact"
                    style={{ marginTop: 7 }}
                    onClick={() => onPlayChannel(ch)}
                  >
                    <Tv size={12} /> Watch Live
                  </button>
                </div>
              </div>

              <div className="guide-slots-grid">
                {chProgs.length === 0 ? (
                  <div className="guide-slot-card now">
                    <div className="guide-slot-head live">
                      <span className="live-dot" /> ON NOW • 24/7
                    </div>
                    <div style={{ fontWeight: 600, fontSize: 13, marginTop: 4 }}>
                      {ch.name} Live Stream
                    </div>
                    <div className="card-meta" style={{ marginTop: 3 }}>
                      {ch.countryName} • {ch.qualityLabel}
                    </div>
                  </div>
                ) : (
                  chProgs.map((prog) => {
                    const isNow = nowMs >= prog.startTimeMillis && nowMs <= prog.endTimeMillis;
                    const pct = isNow
                      ? Math.min(
                          100,
                          Math.max(
                            6,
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
                      <div key={prog.id} className={`guide-slot-card ${isNow ? "now" : ""}`}>
                        <div className={`guide-slot-head ${isNow ? "live" : ""}`}>
                          <span className="tabular-nums" style={{ display: "inline-flex", alignItems: "center", gap: 5 }}>
                            {isNow ? <span className="live-dot" /> : <Clock size={11} />}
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

      {filteredLive.length > visibleLimit && (
        <div style={{ textAlign: "center", marginTop: 22 }}>
          <button
            type="button"
            className="pill-btn primary"
            onClick={() => setVisibleLimit((n) => n + 60)}
          >
            Load More Channels ({filteredLive.length - visibleLimit} remaining)
          </button>
        </div>
      )}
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
        <h2>Short Reels</h2>
        <p style={{ color: "var(--text-muted)" }}>No short clips available right now.</p>
      </div>
    );
  }

  const ytId = extractYouTubeVideoId(current.streamUrl);

  return (
    <div
      className="page-container"
      style={{ display: "flex", flexDirection: "column", alignItems: "center", gap: 16 }}
    >
      <div style={{ textAlign: "center" }}>
        <h1 style={{ margin: 0, fontSize: 24 }}>Reels & Bite-Size Clips</h1>
        <p style={{ margin: "4px 0 0", color: "var(--text-muted)", fontSize: 13 }}>
          Short entertainment clips only — courses and full movies stay in their own tabs.
        </p>
      </div>

      <div
        style={{
          position: "relative",
          width: "min(410px, 100%)",
          aspectRatio: "9 / 16",
          maxHeight: "74vh",
          borderRadius: 24,
          overflow: "hidden",
          border: "1px solid var(--border)",
          background: "#02050d",
          boxShadow: "0 20px 44px rgba(0,0,0,0.6)",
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
            left: 0,
            right: 0,
            bottom: 0,
            padding: 18,
            background: "linear-gradient(180deg, transparent, rgba(2,6,18,0.94))",
            pointerEvents: "none",
          }}
        >
          <span className="badge quality">{current.language} • {current.category}</span>
          <h3 style={{ margin: "8px 0 4px", fontSize: 18 }}>{current.name}</h3>
          <p style={{ margin: 0, fontSize: 12, color: "var(--text-muted)" }}>
            {current.creatorHandle} • Clip {activeIndex + 1} of {shorts.length}
          </p>
        </div>
      </div>

      <div style={{ display: "flex", gap: 10 }}>
        <button
          type="button"
          className="pill-btn"
          onClick={() => setActiveIndex((i) => Math.max(0, i - 1))}
          disabled={activeIndex === 0}
        >
          <ChevronUp size={16} /> Previous
        </button>
        <button
          type="button"
          className="pill-btn primary"
          onClick={() => onOpenPlayer(current)}
        >
          <Play size={14} /> Full Player
        </button>
        <button
          type="button"
          className="pill-btn"
          onClick={() => setActiveIndex((i) => Math.min(shorts.length - 1, i + 1))}
          disabled={activeIndex >= shorts.length - 1}
        >
          Next <ChevronDown size={16} />
        </button>
      </div>
    </div>
  );
}
