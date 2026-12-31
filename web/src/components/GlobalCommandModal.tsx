import { useEffect, useMemo, useRef, useState } from "react";
import { Film, Mic, Newspaper, Play, Radio, Search, Tv, X } from "lucide-react";
import type { CatalogItem, CriticReviewFeedItem, PodcastShow, SeriesShowGroup } from "../types";

interface GlobalCommandModalProps {
  open: boolean;
  onClose: () => void;
  items: CatalogItem[];
  series: SeriesShowGroup[];
  podcasts: PodcastShow[];
  reviews: CriticReviewFeedItem[];
  onPlayItem: (item: CatalogItem) => void;
  onOpenSeries: (show: SeriesShowGroup) => void;
  onOpenPodcast: (show: PodcastShow) => void;
  onSelectMood: (mood: string) => void;
}

const MOODS = [
  { id: "15m", label: "15-Min Break" },
  { id: "date_night", label: "Date Night" },
  { id: "late_night", label: "Late Night Chill" },
  { id: "learn", label: "Learn Something" },
  { id: "news", label: "Breaking News" },
  { id: "family", label: "Family Safe" },
];

export function GlobalCommandModal({
  open,
  onClose,
  items,
  series,
  podcasts,
  reviews,
  onPlayItem,
  onOpenSeries,
  onOpenPodcast,
  onSelectMood,
}: GlobalCommandModalProps) {
  const [query, setQuery] = useState("");
  const inputRef = useRef<HTMLInputElement | null>(null);

  useEffect(() => {
    if (open) {
      setQuery("");
      window.setTimeout(() => inputRef.current?.focus(), 40);
    }
  }, [open]);

  const results = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) {
      return {
        media: items.slice(0, 6),
        series: series.slice(0, 4),
        podcasts: podcasts.slice(0, 4),
        reviews: reviews.slice(0, 3),
      };
    }
    return {
      media: items
        .filter((i) => `${i.name} ${i.category} ${i.language} ${i.genresCsv}`.toLowerCase().includes(q))
        .slice(0, 8),
      series: series
        .filter((s) => `${s.title} ${s.category} ${s.language}`.toLowerCase().includes(q))
        .slice(0, 5),
      podcasts: podcasts
        .filter((p) => `${p.title} ${p.author} ${p.category} ${p.language}`.toLowerCase().includes(q))
        .slice(0, 5),
      reviews: reviews
        .filter((r) => `${r.title} ${r.sourceName} ${r.language}`.toLowerCase().includes(q))
        .slice(0, 4),
    };
  }, [query, items, series, podcasts, reviews]);

  if (!open) return null;

  return (
    <div
      className="modal-backdrop"
      role="dialog"
      aria-modal="true"
      aria-label="Global SauraTV Command Search"
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
    >
      <div className="command-palette">
        <div className="command-input-row">
          <Search size={18} color="var(--accent)" />
          <input
            ref={inputRef}
            type="text"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Jump to any movie, series, Live TV channel, podcast, or critic review..."
            onKeyDown={(e) => {
              if (e.key === "Escape") onClose();
            }}
          />
          <button type="button" className="sidebar-toggle-btn" onClick={onClose} aria-label="Close search">
            <X size={16} />
          </button>
        </div>

        <div style={{ display: "flex", gap: 6, flexWrap: "wrap", padding: "10px 16px", borderBottom: "1px solid var(--border)" }}>
          {MOODS.map((m) => (
            <button
              key={m.id}
              type="button"
              className="pill-btn compact"
              onClick={() => {
                onSelectMood(m.id);
                onClose();
              }}
            >
              {m.label}
            </button>
          ))}
        </div>

        <div className="command-results">
          {results.media.length > 0 && (
            <div className="command-group">
              <div className="command-group-label">Movies, Live TV & Audio</div>
              {results.media.map((item) => (
                <button
                  key={item.id}
                  type="button"
                  className="command-row"
                  onClick={() => {
                    onPlayItem(item);
                    onClose();
                  }}
                >
                  {item.sourceType === "LIVE_TV" ? (
                    <Tv size={15} color="#05CBFD" />
                  ) : item.sourceType === "RADIO_FM" ? (
                    <Radio size={15} color="#22C58B" />
                  ) : (
                    <Film size={15} color="#6AD8FF" />
                  )}
                  <span className="command-row-title">{item.name}</span>
                  <span className="command-row-meta">
                    {item.language} • {Math.round(item.valueScore || 75)} val
                  </span>
                  <Play size={13} />
                </button>
              ))}
            </div>
          )}

          {results.series.length > 0 && (
            <div className="command-group">
              <div className="command-group-label">Series Shows</div>
              {results.series.map((s) => (
                <button
                  key={s.seriesId}
                  type="button"
                  className="command-row"
                  onClick={() => {
                    onOpenSeries(s);
                    onClose();
                  }}
                >
                  <Film size={15} color="#F5B731" />
                  <span className="command-row-title">{s.title}</span>
                  <span className="command-row-meta">
                    {s.episodeCount} eps • {s.language}
                  </span>
                </button>
              ))}
            </div>
          )}

          {results.podcasts.length > 0 && (
            <div className="command-group">
              <div className="command-group-label">Podcast Shows</div>
              {results.podcasts.map((p) => (
                <button
                  key={p.id}
                  type="button"
                  className="command-row"
                  onClick={() => {
                    onOpenPodcast(p);
                    onClose();
                  }}
                >
                  <Mic size={15} color="#22C58B" />
                  <span className="command-row-title">{p.title}</span>
                  <span className="command-row-meta">
                    {p.category} • {p.language}
                  </span>
                </button>
              ))}
            </div>
          )}

          {results.reviews.length > 0 && (
            <div className="command-group">
              <div className="command-group-label">Latest Critic Reviews</div>
              {results.reviews.map((r) => (
                <a
                  key={r.id}
                  href={r.url}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="command-row"
                  style={{ textDecoration: "none" }}
                >
                  <Newspaper size={15} color="#93A9CF" />
                  <span className="command-row-title">{r.title}</span>
                  <span className="command-row-meta">{r.sourceName}</span>
                </a>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
