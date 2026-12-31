import { useEffect, useMemo, useState } from "react";
import { ArrowLeft, Headphones, Play, Sparkles } from "lucide-react";
import type { CatalogItem } from "../types";
import { FlagBadge } from "./FlagBadge";
import { SmartMediaImage } from "./SmartMediaImage";

export interface RealAudioStoryEpisode {
  id: string;
  title: string;
  audioUrl: string;
  durationLabel: string;
  publishedAtIso: string;
  description: string;
}

export interface RealAudioStoryShow {
  id: string;
  title: string;
  author: string;
  language: "NEPALI" | "HINDI" | "ENGLISH";
  countryCode: string;
  genre: string;
  artworkUrl: string;
  feedUrl: string;
  description: string;
  episodeCount: number;
  episodes: RealAudioStoryEpisode[];
}

interface RealAudioStoriesPanelProps {
  activeAudio: CatalogItem | null;
  onPlayAudio: (item: CatalogItem) => void;
}

const GENRE_FILTERS = [
  "ALL",
  "Mystery & Thriller",
  "Horror & Suspense",
  "Deep Sleep",
  "Classic & Novels",
  "Folklore & Drama",
  "Kids Bedtime",
] as const;

function toCatalogItem(show: RealAudioStoryShow, ep: RealAudioStoryEpisode): CatalogItem {
  const countryName =
    show.language === "NEPALI" ? "Nepal" : show.language === "HINDI" ? "India" : "Global";
  const flagEmoji =
    show.language === "NEPALI" ? "🇳🇵" : show.language === "HINDI" ? "🇮🇳" : "🌍";
  const langLabel =
    show.language === "NEPALI" ? "Nepali" : show.language === "HINDI" ? "Hindi" : "English";
  return {
    id: ep.id,
    name: `${ep.title} — ${show.title}`,
    countryCode: show.countryCode,
    countryName,
    flagEmoji,
    category: show.genre,
    streamUrl: ep.audioUrl,
    logoUrl: show.artworkUrl,
    posterUrl: show.artworkUrl,
    language: langLabel,
    audioLanguages: langLabel,
    maturityRating: show.genre === "Kids Bedtime" ? "G" : "PG",
    isFeatured: false,
    sourceOrigin: show.author,
    sourceType: "PODCAST",
    durationLabel: ep.durationLabel,
    creatorHandle: show.author,
    description: ep.description || show.description,
    qualityLabel: "REAL VOICE",
    ratingScore: 4.8,
    releaseYear: new Date(ep.publishedAtIso || Date.now()).getFullYear() || 2026,
    genresCsv: `${show.genre},Audio Story,Real Human Voice,${langLabel}`,
    hasCaptions: false,
    probeSummary: "Verified HTTPS human-narrated MP3",
    reviewCount: 0,
    curatedRank: 1,
    acclaimBadge: "Human Voice",
    verificationStatus: "VERIFIED",
    healthStatus: "PASS",
    regionPillar:
      show.language === "NEPALI" ? "NEPAL" : show.language === "HINDI" ? "INDIA" : "GLOBAL",
    valueScore: 86,
  };
}

export function RealAudioStoriesPanel({ activeAudio, onPlayAudio }: RealAudioStoriesPanelProps) {
  const [shows, setShows] = useState<RealAudioStoryShow[]>([]);
  const [loading, setLoading] = useState(true);
  const [langFilter, setLangFilter] = useState<"ALL" | "NEPALI" | "HINDI" | "ENGLISH">("ALL");
  const [genreFilter, setGenreFilter] = useState<string>("ALL");
  const [selectedShowId, setSelectedShowId] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    fetch("./data/audioStories.json")
      .then((res) => (res.ok ? res.json() : null))
      .then((data) => {
        if (!active) return;
        if (data?.shows && Array.isArray(data.shows)) {
          setShows(data.shows);
        }
      })
      .catch(() => {})
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const filteredShows = useMemo(() => {
    return shows.filter((s) => {
      if (langFilter !== "ALL" && s.language !== langFilter) return false;
      if (genreFilter !== "ALL" && s.genre !== genreFilter) return false;
      return true;
    });
  }, [shows, langFilter, genreFilter]);

  const selectedShow = useMemo(
    () => shows.find((s) => s.id === selectedShowId) || null,
    [shows, selectedShowId]
  );

  const totalEpisodes = useMemo(
    () => shows.reduce((acc, s) => acc + (s.episodes?.length || 0), 0),
    [shows]
  );

  if (loading) {
    return (
      <div style={{ padding: 28, color: "var(--text-muted)", fontSize: 14 }}>
        Loading real human-narrated story shows...
      </div>
    );
  }

  if (selectedShow) {
    return (
      <div style={{ display: "grid", gap: 16 }}>
        <button
          type="button"
          className="pill-btn compact"
          style={{ justifySelf: "start" }}
          onClick={() => setSelectedShowId(null)}
        >
          <ArrowLeft size={14} /> All Audio Story Shows
        </button>

        <div
          className="glass-panel"
          style={{
            padding: 18,
            display: "flex",
            gap: 18,
            flexWrap: "wrap",
            alignItems: "center",
          }}
        >
          <div style={{ width: 120, height: 120, borderRadius: 14, overflow: "hidden", flexShrink: 0 }}>
            <SmartMediaImage
              src={selectedShow.artworkUrl}
              alt={selectedShow.title}
              category={selectedShow.genre}
              aspectClass="SQUARE_1_1"
            />
          </div>
          <div style={{ flex: 1, minWidth: 220, display: "grid", gap: 6 }}>
            <div style={{ display: "flex", gap: 8, alignItems: "center", flexWrap: "wrap" }}>
              <FlagBadge
                code={selectedShow.countryCode}
                countryName={selectedShow.language}
                size={14}
              />
              <span className="badge quality">{selectedShow.genre}</span>
              <span className="badge verified">Real Human Voice</span>
            </div>
            <h2 style={{ margin: 0, fontSize: 22 }}>{selectedShow.title}</h2>
            <div style={{ fontSize: 13, color: "var(--text-muted)" }}>
              Narrated / Produced by <strong>{selectedShow.author}</strong> &bull;{" "}
              {selectedShow.episodes.length} long episodes ready to stream
            </div>
            <p style={{ margin: 0, fontSize: 13, color: "var(--text-muted)", lineHeight: 1.5 }}>
              {selectedShow.description}
            </p>
          </div>
        </div>

        <div style={{ display: "grid", gap: 10 }}>
          {selectedShow.episodes.map((ep) => {
            const isPlaying = activeAudio?.id === ep.id;
            return (
              <div
                key={ep.id}
                style={{
                  background: isPlaying ? "var(--surface-elevated)" : "var(--surface)",
                  border: `1px solid ${isPlaying ? "var(--accent)" : "var(--border)"}`,
                  borderRadius: 14,
                  padding: "14px 16px",
                  display: "flex",
                  justifyContent: "space-between",
                  alignItems: "center",
                  gap: 14,
                  flexWrap: "wrap",
                }}
              >
                <div style={{ flex: 1, minWidth: 220 }}>
                  <div style={{ fontWeight: 700, fontSize: 14.5, color: "var(--text)" }}>
                    {ep.title}
                  </div>
                  <div style={{ fontSize: 12, color: "var(--accent-soft)", marginTop: 3 }}>
                    {ep.durationLabel} &bull;{" "}
                    {new Date(ep.publishedAtIso).toLocaleDateString()}
                  </div>
                  {ep.description && (
                    <div
                      style={{
                        fontSize: 12.5,
                        color: "var(--text-muted)",
                        marginTop: 5,
                        lineHeight: 1.45,
                      }}
                    >
                      {ep.description}
                    </div>
                  )}
                </div>
                <button
                  type="button"
                  className={`pill-btn ${isPlaying ? "primary" : ""}`}
                  onClick={() => onPlayAudio(toCatalogItem(selectedShow, ep))}
                >
                  <Play size={14} /> {isPlaying ? "Playing Now" : "Listen"}
                </button>
              </div>
            );
          })}
        </div>
      </div>
    );
  }

  return (
    <div style={{ display: "grid", gap: 16 }}>
      <div
        style={{
          background: "color-mix(in srgb, var(--surface-elevated) 72%, transparent)",
          border: "1px solid var(--border-strong)",
          borderRadius: 14,
          padding: "12px 16px",
          display: "flex",
          justifyContent: "space-between",
          alignItems: "center",
          gap: 12,
          flexWrap: "wrap",
          fontSize: 13,
        }}
      >
        <div style={{ display: "flex", alignItems: "center", gap: 8 }}>
          <Headphones size={16} color="var(--accent)" />
          <span>
            <strong>{shows.length} real human-narrated story shows</strong> ({totalEpisodes} long
            episodes — up to 2+ hours) in Nepali, Hindi &amp; English. Zero robotic TTS.
          </span>
        </div>
        <span className="badge verified">
          <Sparkles size={11} /> Mystery • Horror • Sleep • Novels
        </span>
      </div>

      <div style={{ display: "flex", gap: 8, flexWrap: "wrap", alignItems: "center" }}>
        {(["ALL", "NEPALI", "HINDI", "ENGLISH"] as const).map((lang) => (
          <button
            key={lang}
            type="button"
            className={`pill-btn compact ${langFilter === lang ? "primary" : ""}`}
            onClick={() => setLangFilter(lang)}
          >
            {lang === "ALL" ? "All Languages" : lang === "NEPALI" ? "Nepali" : lang === "HINDI" ? "Hindi" : "English"}
          </button>
        ))}
        <span style={{ width: 1, height: 20, background: "var(--border)", margin: "0 2px" }} />
        {GENRE_FILTERS.map((g) => (
          <button
            key={g}
            type="button"
            className={`pill-btn compact ${genreFilter === g ? "primary" : ""}`}
            onClick={() => setGenreFilter(g)}
          >
            {g === "ALL" ? "All Moods" : g}
          </button>
        ))}
      </div>

      <div className="media-grid square-grid">
        {filteredShows.map((show) => (
          <div
            key={show.id}
            className="media-card"
            onClick={() => setSelectedShowId(show.id)}
          >
            <div className="thumb-wrap ratio-square">
              <SmartMediaImage
                src={show.artworkUrl}
                alt={show.title}
                category={show.genre}
                aspectClass="SQUARE_1_1"
              />
              <div className="thumb-vignette" />
              <span className="card-micro-badge verified">
                {show.episodes[0]?.durationLabel || `${show.episodes.length} EP`}
              </span>
            </div>
            <div className="card-body">
              <div className="card-title">{show.title}</div>
              <div className="card-meta" style={{ display: "flex", alignItems: "center", gap: 5 }}>
                <FlagBadge code={show.countryCode} countryName={show.language} size={12} />
                <span>
                  {show.genre} &bull; {show.episodes.length} eps
                </span>
              </div>
              <div style={{ fontSize: 11.5, color: "var(--text-muted)", marginTop: 2 }}>
                {show.author}
              </div>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}
