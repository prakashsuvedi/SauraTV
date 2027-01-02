import { useMemo, useState } from "react";
import { Bell, CheckCircle2, ListPlus, Mic, Play, Search, Share2, X } from "lucide-react";
import { formatRelativeTime, regionFlagCode, regionLabel, searchLiveItunesPodcasts } from "../services/shardClient";
import type { PodcastEpisode, PodcastShow, RegionFilterMode } from "../types";
import { FlagBadge } from "./FlagBadge";
import { SmartMediaImage } from "./SmartMediaImage";

interface PodcastHubViewProps {
  shows: PodcastShow[];
  followedIds: Set<string>;
  activeAudioUrl?: string;
  onToggleFollow: (id: string, label: string) => void;
  onPlayEpisode: (show: PodcastShow, episode: PodcastEpisode) => void;
  onEnqueueEpisode: (show: PodcastShow, episode: PodcastEpisode) => void;
  onShare: (title: string, id: string) => void;
  selectedShow: PodcastShow | null;
  onSelectShow: (show: PodcastShow | null) => void;
}

function showCountryCode(show: PodcastShow): string {
  return show.countryCode || regionFlagCode(show.regionPillar);
}

export function PodcastHubView({
  shows,
  followedIds,
  activeAudioUrl,
  onToggleFollow,
  onPlayEpisode,
  onEnqueueEpisode,
  onShare,
  selectedShow,
  onSelectShow,
}: PodcastHubViewProps) {
  const [regionFilter, setRegionFilter] = useState<RegionFilterMode>("BALANCED_QUOTA");
  const [catFilter, setCatFilter] = useState("ALL");
  const [liveQuery, setLiveQuery] = useState("");
  const [liveResults, setLiveResults] = useState<
    Array<{ id: string; title: string; author: string; artworkUrl: string; feedUrl: string; genre: string }>
  >([]);
  const [searching, setSearching] = useState(false);

  const categories = useMemo(() => {
    const s = new Set<string>(["ALL"]);
    for (const show of shows) s.add(show.category);
    return Array.from(s);
  }, [shows]);

  const filteredShows = useMemo(() => {
    return shows.filter((sh) => {
      if (regionFilter !== "BALANCED_QUOTA" && sh.regionPillar !== regionFilter) return false;
      if (catFilter !== "ALL" && sh.category !== catFilter) return false;
      return true;
    });
  }, [shows, regionFilter, catFilter]);

  const runLiveSearch = async () => {
    if (!liveQuery.trim()) return;
    setSearching(true);
    const hits = await searchLiveItunesPodcasts(
      liveQuery,
      regionFilter === "NEPAL" ? "NP" : regionFilter === "INDIA" ? "IN" : "US"
    );
    setLiveResults(hits);
    setSearching(false);
  };

  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 18 }}>
      <div className="section-header" style={{ marginTop: 0 }}>
        <div>
          <h2 style={{ margin: 0, fontSize: 21 }}>Podcast Shows & Fresh Episodes</h2>
          <div style={{ fontSize: 13, color: "var(--text-muted)", marginTop: 3 }}>
            {filteredShows.length} organized shows across Nepal, India, West & Global with direct playable audio episodes.
          </div>
        </div>
        <div className="segmented-control" role="group" aria-label="Podcast region filter">
          {(
            [
              ["BALANCED_QUOTA", "Balanced", ""],
              ["NEPAL", "Nepal", "np"],
              ["INDIA", "India", "in"],
              ["WEST", "West", "us"],
              ["GLOBAL", "Global", ""],
            ] as Array<[RegionFilterMode, string, string]>
          ).map(([code, label, flagCode]) => (
            <button
              key={code}
              type="button"
              className={`seg-btn ${regionFilter === code ? "active" : ""}`}
              onClick={() => setRegionFilter(code)}
              style={{ display: "inline-flex", alignItems: "center", gap: 5 }}
            >
              {code !== "BALANCED_QUOTA" && <FlagBadge code={flagCode} countryName={label} size={13} />}
              <span>{label}</span>
            </button>
          ))}
        </div>
      </div>

      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", gap: 12, flexWrap: "wrap" }}>
        <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
          {categories.map((c) => (
            <button
              key={c}
              type="button"
              className={`pill-btn compact ${catFilter === c ? "primary" : ""}`}
              onClick={() => setCatFilter(c)}
            >
              {c}
            </button>
          ))}
        </div>

        <form
          onSubmit={(e) => {
            e.preventDefault();
            void runLiveSearch();
          }}
          style={{ display: "flex", gap: 6, alignItems: "center" }}
        >
          <div className="search-box" style={{ maxWidth: 250, padding: "6px 12px" }}>
            <Search size={14} color="var(--text-muted)" />
            <input
              type="search"
              value={liveQuery}
              onChange={(e) => setLiveQuery(e.target.value)}
              placeholder="Live iTunes search..."
            />
          </div>
          <button type="submit" className="pill-btn compact primary" disabled={searching}>
            {searching ? "..." : "Find"}
          </button>
        </form>
      </div>

      {liveResults.length > 0 && (
        <div className="glass-panel" style={{ padding: 14 }}>
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 10 }}>
            <strong style={{ fontSize: 13 }}>Live iTunes Directory Results ({liveResults.length})</strong>
            <button type="button" className="pill-btn compact" onClick={() => setLiveResults([])}>
              Clear
            </button>
          </div>
          <div className="rail-scroll square-rail">
            {liveResults.map((r) => (
              <div key={r.id} className="media-card" style={{ cursor: "default" }}>
                <div className="thumb-wrap ratio-square">
                  <SmartMediaImage src={r.artworkUrl} alt={r.title} category={r.genre} aspectClass="SQUARE_1_1" />
                </div>
                <div className="card-body">
                  <div className="card-title">{r.title}</div>
                  <div className="card-meta">{r.author}</div>
                  <a
                    href={r.feedUrl}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="pill-btn compact"
                    style={{ marginTop: 6, textDecoration: "none", alignSelf: "flex-start" }}
                  >
                    RSS Feed
                  </a>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {selectedShow ? (
        <div className="glass-panel" style={{ padding: 18 }}>
          <div style={{ display: "flex", gap: 18, flexWrap: "wrap", alignItems: "flex-start" }}>
            <div style={{ width: 148, flexShrink: 0, borderRadius: 14, overflow: "hidden", border: "1px solid var(--border)" }}>
              <SmartMediaImage
                src={selectedShow.artworkUrl}
                alt={selectedShow.title}
                category={selectedShow.category}
                aspectClass="SQUARE_1_1"
                style={{ width: "100%", height: 148, objectFit: "cover", display: "block" }}
              />
            </div>
            <div style={{ flex: 1, minWidth: 240 }}>
              <div style={{ display: "flex", justifyContent: "space-between", alignItems: "flex-start", gap: 8 }}>
                <div>
                  <span className="badge verified" style={{ marginBottom: 8, gap: 6 }}>
                    <FlagBadge code={showCountryCode(selectedShow)} countryName={regionLabel(selectedShow.regionPillar)} size={13} />
                    <span>{regionLabel(selectedShow.regionPillar)} • {selectedShow.language} • {selectedShow.category}</span>
                  </span>
                  <h2 style={{ margin: "4px 0", fontSize: 22 }}>{selectedShow.title}</h2>
                  <div style={{ fontSize: 13, color: "var(--accent-soft)" }}>{selectedShow.author}</div>
                </div>
                <button type="button" className="sidebar-toggle-btn" onClick={() => onSelectShow(null)} aria-label="Close show">
                  <X size={16} />
                </button>
              </div>
              <p style={{ fontSize: 13, color: "var(--text-muted)", lineHeight: 1.5, margin: "10px 0 12px" }}>
                {selectedShow.description}
              </p>
              <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
                {selectedShow.episodes[0] && (
                  <button
                    type="button"
                    className="pill-btn primary compact"
                    onClick={() => onPlayEpisode(selectedShow, selectedShow.episodes[0])}
                  >
                    <Play size={13} fill="currentColor" /> Play Latest
                  </button>
                )}
                <button
                  type="button"
                  className="pill-btn compact"
                  onClick={() => onToggleFollow(selectedShow.id, selectedShow.title)}
                >
                  {followedIds.has(selectedShow.id) ? (
                    <>
                      <CheckCircle2 size={13} color="#22C58B" /> Following
                    </>
                  ) : (
                    <>
                      <Bell size={13} /> Follow Show
                    </>
                  )}
                </button>
                <button
                  type="button"
                  className="pill-btn compact"
                  onClick={() => onShare(selectedShow.title, selectedShow.id)}
                >
                  <Share2 size={13} /> Share
                </button>
              </div>
            </div>
          </div>

          <div style={{ marginTop: 18, display: "flex", flexDirection: "column", gap: 8 }}>
            <h3 style={{ margin: "0 0 4px", fontSize: 15 }}>
              Episodes — Newest to Oldest ({selectedShow.episodes.length})
            </h3>
            {selectedShow.episodes.map((ep, epIdx) => {
              const isPlaying = activeAudioUrl === ep.audioUrl;
              const epNum = selectedShow.episodes.length - epIdx;
              return (
                <div
                  key={ep.id}
                  style={{
                    display: "flex",
                    alignItems: "center",
                    justifyContent: "space-between",
                    gap: 12,
                    padding: "11px 14px",
                    borderRadius: 12,
                    background: isPlaying ? "rgba(1,93,237,0.18)" : "var(--surface)",
                    border: `1px solid ${isPlaying ? "var(--accent)" : "var(--border)"}`,
                    flexWrap: "wrap",
                  }}
                >
                  <div style={{ flex: 1, minWidth: 220 }}>
                    <div style={{ fontWeight: 700, fontSize: 13.5, display: "flex", alignItems: "center", gap: 6, flexWrap: "wrap" }}>
                      <span
                        style={{
                          fontSize: 10.5,
                          fontWeight: 800,
                          color: "var(--accent)",
                          background: "color-mix(in srgb, var(--accent) 14%, transparent)",
                          padding: "2px 7px",
                          borderRadius: 999,
                        }}
                      >
                        Ep {epNum}
                      </span>
                      {ep.isNew && <span className="badge verified" style={{ fontSize: 9, padding: "2px 6px" }}>NEW</span>}
                      <span>{ep.title}</span>
                    </div>
                    <div className="card-meta" style={{ marginTop: 3 }}>
                      {formatRelativeTime(ep.publishedAtIso)} • {ep.durationLabel}
                    </div>
                  </div>
                  <div style={{ display: "flex", gap: 6 }}>
                    <button
                      type="button"
                      className="pill-btn compact"
                      onClick={() => onEnqueueEpisode(selectedShow, ep)}
                      title="Add to Play Next queue"
                    >
                      <ListPlus size={13} /> Queue
                    </button>
                    <button
                      type="button"
                      className="pill-btn compact primary"
                      onClick={() => onPlayEpisode(selectedShow, ep)}
                    >
                      <Play size={12} fill="currentColor" /> {isPlaying ? "Playing" : "Play"}
                    </button>
                  </div>
                </div>
              );
            })}
          </div>
        </div>
      ) : null}

      <div className="media-grid square-grid">
        {filteredShows.map((show) => {
          const hasNew = show.episodes.some((e) => e.isNew);
          const isFollowed = followedIds.has(show.id);
          return (
            <div key={show.id} className="media-card" onClick={() => onSelectShow(show)}>
              <div className="thumb-wrap ratio-square">
                <SmartMediaImage
                  src={show.artworkUrl}
                  alt={show.title}
                  category={show.category}
                  aspectClass="SQUARE_1_1"
                />
                <div className="thumb-vignette" />
                {hasNew ? (
                  <span className="card-micro-badge verified">NEW</span>
                ) : (
                  <span className="card-micro-badge">{show.episodes.length} EP</span>
                )}
              </div>
              <div className="card-body">
                <div className="card-title">{show.title}</div>
                <div className="card-meta" style={{ display: "flex", alignItems: "center", gap: 5 }}>
                  <FlagBadge code={showCountryCode(show)} countryName={regionLabel(show.regionPillar)} size={12} />
                  <Mic size={11} />
                  <span>
                    {show.language} • {show.category}
                    {isFollowed ? " • ✓" : ""}
                  </span>
                </div>
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
}
