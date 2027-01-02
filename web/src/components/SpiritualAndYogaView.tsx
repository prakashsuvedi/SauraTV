import { useMemo, useState } from "react";
import { Sparkles, Sun, Moon, Play, Heart, Compass, CheckCircle2 } from "lucide-react";
import type { CatalogItem, SeriesShowGroup } from "../types";
import { SmartMediaImage } from "./SmartMediaImage";
import { isSpiritualContent, isYogaWellnessContent } from "../services/contentClassifier";

interface SpiritualAndYogaViewProps {
  catalog: CatalogItem[];
  seriesShows?: SeriesShowGroup[];
  onPlayItem: (item: CatalogItem) => void;
  onOpenSeries?: (show: SeriesShowGroup) => void;
  onAddToWatchlist?: (item: CatalogItem) => void;
}

type SpiritualSubCategory = "ALL" | "EPICS" | "SPIRITUAL" | "YOGA" | "PRANAYAMA" | "MEDITATION";

export function SpiritualAndYogaView({
  catalog,
  seriesShows = [],
  onPlayItem,
  onOpenSeries,
  onAddToWatchlist,
}: SpiritualAndYogaViewProps) {
  const [selectedSubTab, setSelectedSubTab] = useState<SpiritualSubCategory>("ALL");
  const [searchFilter, setSearchFilter] = useState("");

  const devotionalEpicSeries = useMemo(() => {
    return seriesShows.filter(
      (s) =>
        s.seriesKind === "DEVOTIONAL_EPIC" ||
        /^series_(ramayan|mahabharat|shri_krishna|vishnu|shiv)/.test(s.seriesId)
    );
  }, [seriesShows]);

  const spiritualAndYogaItems = useMemo(() => {
    return catalog.filter((item) => {
      if (item.healthStatus === "QUARANTINED") return false;
      if (item.seriesId && /^series_(ramayan|mahabharat|shri_krishna)/.test(item.seriesId)) return false;
      return isSpiritualContent(item) || isYogaWellnessContent(item);
    });
  }, [catalog]);

  const filteredItems = useMemo(() => {
    let list = spiritualAndYogaItems;
    if (selectedSubTab === "SPIRITUAL") {
      list = list.filter((item) => isSpiritualContent(item));
    } else if (selectedSubTab === "YOGA") {
      list = list.filter((item) => {
        const hay = `${item.name} ${item.genresCsv}`.toLowerCase();
        return isYogaWellnessContent(item) && (hay.includes("yoga") || hay.includes("surya") || hay.includes("asana"));
      });
    } else if (selectedSubTab === "PRANAYAMA") {
      list = list.filter((item) => {
        const hay = `${item.name} ${item.genresCsv}`.toLowerCase();
        return hay.includes("pranayama") || hay.includes("breath") || hay.includes("vilom") || hay.includes("kapalbhati");
      });
    } else if (selectedSubTab === "MEDITATION") {
      list = list.filter((item) => {
        const hay = `${item.name} ${item.genresCsv}`.toLowerCase();
        return hay.includes("meditation") || hay.includes("mindful") || hay.includes("sound") || hay.includes("singing bowl") || hay.includes("peace");
      });
    }

    if (searchFilter.trim()) {
      const q = searchFilter.trim().toLowerCase();
      list = list.filter((item) =>
        `${item.name} ${item.category} ${item.genresCsv} ${item.sourceOrigin}`.toLowerCase().includes(q)
      );
    }
    return list;
  }, [spiritualAndYogaItems, selectedSubTab, searchFilter]);

  return (
    <div className="spiritual-view" style={{ display: "grid", gap: 24, paddingBottom: 64 }}>
      {/* Calm Hero Banner */}
      <div
        style={{
          position: "relative",
          borderRadius: 20,
          padding: "36px 28px",
          background: "linear-gradient(135deg, #09121d 0%, #111d2e 45%, #18283f 100%)",
          border: "1px solid rgba(56, 189, 248, 0.2)",
          boxShadow: "0 16px 40px rgba(0, 0, 0, 0.6)",
          overflow: "hidden",
        }}
      >
        <div
          style={{
            position: "absolute",
            top: -60,
            right: -40,
            width: 240,
            height: 240,
            borderRadius: "50%",
            background: "radial-gradient(circle, rgba(56, 189, 248, 0.15) 0%, transparent 70%)",
            pointerEvents: "none",
          }}
        />
        <div style={{ maxWidth: 640, position: "relative", zIndex: 1 }}>
          <div
            style={{
              display: "inline-flex",
              alignItems: "center",
              gap: 6,
              padding: "4px 12px",
              borderRadius: 20,
              background: "rgba(56, 189, 248, 0.15)",
              border: "1px solid rgba(56, 189, 248, 0.35)",
              color: "#7dd3fc",
              fontSize: 12,
              fontWeight: 800,
              marginBottom: 14,
            }}
          >
            <Sparkles size={13} /> SACRED DARSHAN &amp; MINDFUL LIVING
          </div>
          <h1
            style={{
              margin: "0 0 10px",
              fontSize: 28,
              fontWeight: 800,
              letterSpacing: "-0.03em",
              color: "#f8fafc",
            }}
          >
            Spiritual Sanctuary &amp; Mindful Yoga
          </h1>
          <p style={{ margin: 0, color: "#94a3b8", fontSize: 14, lineHeight: 1.6 }}>
            Immerse in daily sacred Aarti darshan from Pashupatinath, soulful Vedic kirtans, peaceful Buddhist chanting, Sri Harmandir Sahib Gurbani, and guided Himalayan Yoga &amp; Pranayama breathwork.
          </p>
        </div>
      </div>

      {/* Filter Row */}
      <div
        style={{
          display: "flex",
          alignItems: "center",
          justifyContent: "space-between",
          gap: 12,
          flexWrap: "wrap",
        }}
      >
        <div className="segmented-control" role="group" aria-label="Spiritual Categories">
          {(
            [
              { id: "ALL", label: `All Calm (${spiritualAndYogaItems.length + devotionalEpicSeries.length})` },
              { id: "EPICS", label: `Epic Series (${devotionalEpicSeries.length})` },
              { id: "SPIRITUAL", label: "Aarti & Kirtan" },
              { id: "YOGA", label: "Yoga Asanas" },
              { id: "PRANAYAMA", label: "Pranayama Breath" },
              { id: "MEDITATION", label: "Meditation & Sound" },
            ] as const
          ).map((tab) => (
            <button
              key={tab.id}
              type="button"
              className={`seg-btn ${selectedSubTab === tab.id ? "active" : ""}`}
              onClick={() => setSelectedSubTab(tab.id)}
            >
              {tab.label}
            </button>
          ))}
        </div>

        <input
          type="search"
          placeholder="Search Ramayan, Mahabharat, aarti, yoga..."
          value={searchFilter}
          onChange={(e) => setSearchFilter(e.target.value)}
          style={{
            padding: "8px 14px",
            borderRadius: 12,
            background: "var(--stage)",
            border: "1px solid var(--border)",
            color: "var(--text)",
            fontSize: 13,
            minWidth: 240,
          }}
        />
      </div>

      {/* Epic Devotional Series Playlists (Episode-wise) */}
      {(selectedSubTab === "ALL" || selectedSubTab === "EPICS") && devotionalEpicSeries.length > 0 && (
        <section style={{ display: "grid", gap: 12 }}>
          <div style={{ display: "flex", alignItems: "baseline", justifyContent: "space-between", flexWrap: "wrap", gap: 8 }}>
            <h2 style={{ margin: 0, fontSize: 19, fontWeight: 800 }}>
              🕉️ Epic Devotional Series — Episode-Wise Playlists
            </h2>
            <span style={{ fontSize: 12, color: "var(--text-muted)" }}>
              Official Tilak &amp; Pen Bhakti HQ sequences
            </span>
          </div>
          <div className="media-grid wide-grid">
            {devotionalEpicSeries.map((show) => (
              <div
                key={show.seriesId}
                className="media-card"
                onClick={() => onOpenSeries?.(show)}
                role="button"
                tabIndex={0}
                onKeyDown={(e) => {
                  if (e.key === "Enter") onOpenSeries?.(show);
                }}
              >
                <div className="thumb-wrap ratio-wide" style={{ position: "relative" }}>
                  <SmartMediaImage
                    src={show.posterUrl || show.backdropUrl}
                    alt={show.title}
                    category={show.category}
                    aspectClass="WIDESCREEN_16_9"
                  />
                  <span className="card-micro-badge verified" style={{ top: 8, left: 8 }}>
                    {show.seasonCount}S • {show.episodeCount} Episodes
                  </span>
                </div>
                <div style={{ padding: "12px 14px 14px" }}>
                  <div style={{ fontSize: 14, fontWeight: 700, color: "var(--text)", marginBottom: 4 }}>
                    {show.title}
                  </div>
                  <div style={{ fontSize: 12, color: "var(--text-muted)", display: "flex", justifyContent: "space-between" }}>
                    <span>{show.language} • {show.releaseYear}</span>
                    <span style={{ color: "#38bdf8", fontWeight: 700 }}>★ {show.ratingScore.toFixed(1)}</span>
                  </div>
                </div>
              </div>
            ))}
          </div>
        </section>
      )}

      {/* Grid of Aarti, Kirtan & Yoga Content */}
      {selectedSubTab !== "EPICS" && (
        <div className="media-grid wide-grid">
          {filteredItems.map((item) => (
            <div
              key={item.id}
              className="media-card"
              onClick={() => onPlayItem(item)}
              role="button"
              tabIndex={0}
              onKeyDown={(e) => {
                if (e.key === "Enter") onPlayItem(item);
              }}
            >
              <div className="thumb-wrap ratio-wide" style={{ position: "relative" }}>
                <SmartMediaImage
                  src={item.posterUrl || item.backdropUrl || item.logoUrl}
                  alt={item.name}
                  category={item.category}
                  aspectClass="WIDESCREEN_16_9"
                />
                <span className="card-micro-badge verified" style={{ top: 8, left: 8 }}>
                  {isSpiritualContent(item) ? "🕉️ Devotional" : "🧘 Wellness"}
                </span>
                <span
                  className="badge quality"
                  style={{
                    position: "absolute",
                    bottom: 8,
                    right: 8,
                    background: "rgba(0,0,0,0.75)",
                    fontSize: 11,
                  }}
                >
                  {item.durationLabel}
                </span>
              </div>

              <div style={{ padding: "12px 14px 14px" }}>
                <div
                  style={{
                    fontSize: 14,
                    fontWeight: 700,
                    color: "var(--text)",
                    lineHeight: 1.4,
                    marginBottom: 6,
                    display: "-webkit-box",
                    WebkitLineClamp: 2,
                    WebkitBoxOrient: "vertical",
                    overflow: "hidden",
                  }}
                >
                  {item.name}
                </div>
                <div
                  style={{
                    display: "flex",
                    alignItems: "center",
                    justifyContent: "space-between",
                    fontSize: 12,
                    color: "var(--text-muted)",
                  }}
                >
                  <span>{item.sourceOrigin}</span>
                  <span style={{ color: "#38bdf8", fontWeight: 700 }}>
                    ★ {item.ratingScore.toFixed(1)}
                  </span>
                </div>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
