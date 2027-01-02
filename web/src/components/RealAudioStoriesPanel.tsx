import { useEffect, useMemo, useState } from "react";
import {
  ArrowLeft,
  CheckCircle2,
  Download,
  Headphones,
  Loader2,
  Moon,
  Pause,
  Play,
  RotateCcw,
  RotateCw,
  Sparkles,
  Trash2,
  Volume2,
} from "lucide-react";
import type { CatalogItem } from "../types";
import { formatOfflineBytes, type OfflineAudioEntry } from "../services/offlineAudio";
import { FlagBadge } from "./FlagBadge";
import { SmartMediaImage } from "./SmartMediaImage";
import { SpoilerRecapBox } from "./SpoilerRecapBox";

export type RealAudioLanguage =
  | "NEPALI"
  | "HINDI"
  | "BENGALI"
  | "MALAYALAM"
  | "TAMIL"
  | "TELUGU"
  | "ENGLISH";

export interface AudioProgressEntry {
  posSec: number;
  durSec: number;
  updatedAtMs: number;
}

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
  language: RealAudioLanguage;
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
  isAudioPlaying?: boolean;
  audioCurrentSec?: number;
  audioDurationSec?: number;
  audioProgress?: Record<string, AudioProgressEntry>;
  offlineAudioMap?: Record<string, OfflineAudioEntry>;
  downloadingAudioMap?: Record<string, number>;
  sleepPresetMin?: number | null;
  sleepEndOfEpisode?: boolean;
  sleepRemainingSec?: number | null;
  onSetSleepTimerMinutes?: (minutes: number) => void;
  onSetSleepTimerEndOfEpisode?: (enabled: boolean) => void;
  onDownloadOfflineEpisode?: (show: RealAudioStoryShow, ep: RealAudioStoryEpisode) => void;
  onDeleteOfflineEpisode?: (episodeId: string, audioUrl: string) => void;
  onPlayAudio: (item: CatalogItem) => void;
  onPlayAudioWithQueue?: (item: CatalogItem, queue: CatalogItem[]) => void;
  onToggleAudioPlayPause?: () => void;
  onSeekAudioRelative?: (deltaSec: number) => void;
}

const LANGUAGE_FILTERS: Array<{ id: "ALL" | RealAudioLanguage; label: string }> = [
  { id: "ALL", label: "All Languages" },
  { id: "NEPALI", label: "Nepali" },
  { id: "HINDI", label: "Hindi" },
  { id: "BENGALI", label: "Bengali" },
  { id: "MALAYALAM", label: "Malayalam" },
  { id: "TAMIL", label: "Tamil" },
  { id: "TELUGU", label: "Telugu" },
  { id: "ENGLISH", label: "English" },
];

const GENRE_FILTERS = [
  "ALL",
  "Mystery & Thriller",
  "Horror & Suspense",
  "Deep Sleep",
  "Classic & Novels",
  "Folklore & Drama",
  "Kids Bedtime",
] as const;

const LANGUAGE_META: Record<
  RealAudioLanguage,
  { countryName: string; flagEmoji: string; label: string; region: "NEPAL" | "INDIA" | "GLOBAL" }
> = {
  NEPALI: { countryName: "Nepal", flagEmoji: "🇳🇵", label: "Nepali", region: "NEPAL" },
  HINDI: { countryName: "India", flagEmoji: "🇮🇳", label: "Hindi", region: "INDIA" },
  BENGALI: { countryName: "India", flagEmoji: "🇮🇳", label: "Bengali", region: "INDIA" },
  MALAYALAM: { countryName: "India", flagEmoji: "🇮🇳", label: "Malayalam", region: "INDIA" },
  TAMIL: { countryName: "India", flagEmoji: "🇮🇳", label: "Tamil", region: "INDIA" },
  TELUGU: { countryName: "India", flagEmoji: "🇮🇳", label: "Telugu", region: "INDIA" },
  ENGLISH: { countryName: "Global", flagEmoji: "🌍", label: "English", region: "GLOBAL" },
};

function cleanPlainText(raw?: string): string {
  if (!raw) return "";
  let out = raw;
  for (let i = 0; i < 3; i += 1) {
    const next = out
      .replace(/<!\[CDATA\[([\s\S]*?)\]\]>/g, "$1")
      .replace(/&nbsp;/gi, " ")
      .replace(/&amp;/gi, "&")
      .replace(/&lt;/gi, "<")
      .replace(/&gt;/gi, ">")
      .replace(/&quot;/gi, '"')
      .replace(/&#39;|&apos;/gi, "'")
      .replace(/&#(\d+);/g, (_, n) => String.fromCharCode(Number(n)))
      .replace(/&#x([0-9a-fA-F]+);/g, (_, h) => String.fromCharCode(parseInt(h, 16)));
    if (next === out) break;
    out = next;
  }
  return out
    .replace(/<br\s*\/?>/gi, " ")
    .replace(/<[^>]+>/g, " ")
    .replace(/\s+/g, " ")
    .trim();
}

function formatClock(sec: number): string {
  const s = Math.max(0, Math.floor(sec));
  const h = Math.floor(s / 3600);
  const m = Math.floor((s % 3600) / 60);
  const rem = s % 60;
  if (h > 0) {
    return `${h}:${String(m).padStart(2, "0")}:${String(rem).padStart(2, "0")}`;
  }
  return `${m}:${String(rem).padStart(2, "0")}`;
}

function toCatalogItem(show: RealAudioStoryShow, ep: RealAudioStoryEpisode): CatalogItem {
  const meta = LANGUAGE_META[show.language] || LANGUAGE_META.ENGLISH;
  return {
    id: ep.id,
    name: `${ep.title} — ${show.title}`,
    countryCode: show.countryCode,
    countryName: meta.countryName,
    flagEmoji: meta.flagEmoji,
    category: show.genre,
    streamUrl: ep.audioUrl,
    logoUrl: show.artworkUrl,
    posterUrl: show.artworkUrl,
    language: meta.label,
    audioLanguages: meta.label,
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
    genresCsv: `${show.genre},Audio Story,Real Human Voice,${meta.label}`,
    hasCaptions: false,
    probeSummary: "Verified HTTPS human-narrated MP3",
    reviewCount: 0,
    curatedRank: 1,
    acclaimBadge: "Human Voice",
    verificationStatus: "VERIFIED",
    healthStatus: "PASS",
    regionPillar: meta.region,
    valueScore: 86,
  };
}

export function RealAudioStoriesPanel({
  activeAudio,
  isAudioPlaying = false,
  audioCurrentSec = 0,
  audioDurationSec = 0,
  audioProgress = {},
  offlineAudioMap = {},
  downloadingAudioMap = {},
  sleepPresetMin = null,
  sleepEndOfEpisode = false,
  sleepRemainingSec = null,
  onSetSleepTimerMinutes,
  onSetSleepTimerEndOfEpisode,
  onDownloadOfflineEpisode,
  onDeleteOfflineEpisode,
  onPlayAudio,
  onPlayAudioWithQueue,
  onToggleAudioPlayPause,
  onSeekAudioRelative,
}: RealAudioStoriesPanelProps) {
  const [shows, setShows] = useState<RealAudioStoryShow[]>([]);
  const [loading, setLoading] = useState(true);
  const [langFilter, setLangFilter] = useState<"ALL" | RealAudioLanguage>("ALL");
  const [genreFilter, setGenreFilter] = useState<string>("ALL");
  const [offlineOnlyFilter, setOfflineOnlyFilter] = useState(false);
  const [selectedShowId, setSelectedShowId] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    fetch("./data/audioStories.json")
      .then((res) => (res.ok ? res.json() : null))
      .then((data) => {
        if (!active) return;
        if (data?.shows && Array.isArray(data.shows)) {
          setShows(
            data.shows.map((s: RealAudioStoryShow) => ({
              ...s,
              title: cleanPlainText(s.title),
              author: cleanPlainText(s.author),
              description: cleanPlainText(s.description),
              episodes: (s.episodes || []).map((ep) => ({
                ...ep,
                title: cleanPlainText(ep.title),
                description: cleanPlainText(ep.description),
              })),
            }))
          );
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

  const offlineEntries = useMemo(() => Object.values(offlineAudioMap), [offlineAudioMap]);
  const offlineCount = offlineEntries.length;

  const languageCounts = useMemo(() => {
    const map: Record<string, number> = { ALL: shows.length };
    for (const s of shows) {
      map[s.language] = (map[s.language] || 0) + 1;
    }
    return map;
  }, [shows]);

  const showsForLanguage = useMemo(() => {
    if (langFilter === "ALL") return shows;
    return shows.filter((s) => s.language === langFilter);
  }, [shows, langFilter]);

  const availableGenres = useMemo(() => {
    const present = new Set(showsForLanguage.map((s) => s.genre));
    return GENRE_FILTERS.filter((g) => g === "ALL" || present.has(g));
  }, [showsForLanguage]);

  const filteredShows = useMemo(() => {
    const byGenre =
      genreFilter === "ALL"
        ? showsForLanguage
        : showsForLanguage.filter((s) => s.genre === genreFilter);
    if (!offlineOnlyFilter) return byGenre;
    return byGenre.filter((s) => s.episodes.some((ep) => Boolean(offlineAudioMap[ep.id])));
  }, [showsForLanguage, genreFilter, offlineOnlyFilter, offlineAudioMap]);

  const selectedShow = useMemo(
    () => shows.find((s) => s.id === selectedShowId) || null,
    [shows, selectedShowId]
  );

  const totalEpisodes = useMemo(
    () => shows.reduce((acc, s) => acc + (s.episodes?.length || 0), 0),
    [shows]
  );

  const playEpisodeFromShow = (show: RealAudioStoryShow, epIndex: number) => {
    const ep = show.episodes[epIndex];
    if (!ep) return;
    const item = toCatalogItem(show, ep);
    const remaining = show.episodes.slice(epIndex + 1).map((next) => toCatalogItem(show, next));
    if (onPlayAudioWithQueue) {
      onPlayAudioWithQueue(item, remaining);
    } else {
      onPlayAudio(item);
    }
  };

  const nowPlayingBanner = activeAudio ? (
    <div
      style={{
        background:
          "linear-gradient(135deg, color-mix(in srgb, var(--primary) 16%, var(--surface-elevated)), var(--surface))",
        border: "1px solid var(--accent)",
        borderRadius: 16,
        padding: "12px 16px",
        display: "grid",
        gap: 10,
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
        <div style={{ display: "flex", alignItems: "center", gap: 10, minWidth: 0, flex: "1 1 240px" }}>
          <Volume2 size={18} color="var(--accent)" style={{ flexShrink: 0 }} />
          <div style={{ minWidth: 0 }}>
            <div style={{ fontSize: 11, fontWeight: 800, color: "var(--accent)", textTransform: "uppercase", letterSpacing: "0.04em" }}>
              {isAudioPlaying ? "Now Playing Story" : "Paused Story"}
              {offlineAudioMap[activeAudio.id] ? " • Offline Ready" : ""}
            </div>
            <div style={{ fontWeight: 700, fontSize: 13.5, overflow: "hidden", textOverflow: "ellipsis", whiteSpace: "nowrap" }}>
              {activeAudio.name}
            </div>
            {audioDurationSec > 0 && (
              <div style={{ fontSize: 11.5, color: "var(--text-muted)", fontVariantNumeric: "tabular-nums" }}>
                {formatClock(audioCurrentSec)} / {formatClock(audioDurationSec)}
              </div>
            )}
          </div>
        </div>
        <div style={{ display: "flex", gap: 8, alignItems: "center", flexWrap: "wrap" }}>
          {onSeekAudioRelative && (
            <button
              type="button"
              className="pill-btn compact"
              onClick={() => onSeekAudioRelative(-15)}
              title="Rewind 15 seconds"
            >
              <RotateCcw size={13} /> 15s
            </button>
          )}
          <button
            type="button"
            className="pill-btn primary"
            onClick={() => onToggleAudioPlayPause?.()}
            data-testid="story-section-pause-resume"
          >
            {isAudioPlaying ? <Pause size={14} /> : <Play size={14} />}
            {isAudioPlaying ? "Pause" : "Resume"}
          </button>
          {onSeekAudioRelative && (
            <button
              type="button"
              className="pill-btn compact"
              onClick={() => onSeekAudioRelative(30)}
              title="Forward 30 seconds"
            >
              <RotateCw size={13} /> 30s
            </button>
          )}
        </div>
      </div>

      {onSetSleepTimerMinutes && (
        <div
          style={{
            display: "flex",
            alignItems: "center",
            justifyContent: "space-between",
            flexWrap: "wrap",
            gap: 8,
            paddingTop: 8,
            borderTop: "1px solid var(--border)",
          }}
        >
          <div style={{ display: "flex", alignItems: "center", gap: 6, fontSize: 12, color: "var(--text-muted)", fontWeight: 600 }}>
            <Moon size={13} color="var(--accent)" />
            <span>
              {sleepRemainingSec !== null && sleepRemainingSec > 0
                ? `Fade-out pause in ${formatClock(sleepRemainingSec)}`
                : sleepEndOfEpisode
                ? "Auto-pause at end of episode"
                : "Sleep Timer (with 8s fade-out)"}
            </span>
          </div>
          <div style={{ display: "flex", gap: 6, flexWrap: "wrap", alignItems: "center" }}>
            {[15, 30, 60].map((min) => (
              <button
                key={min}
                type="button"
                className={`pill-btn compact ${sleepPresetMin === min ? "primary" : ""}`}
                onClick={() => onSetSleepTimerMinutes(sleepPresetMin === min ? 0 : min)}
              >
                {min}m
              </button>
            ))}
            {onSetSleepTimerEndOfEpisode && (
              <button
                type="button"
                className={`pill-btn compact ${sleepEndOfEpisode ? "primary" : ""}`}
                onClick={() => onSetSleepTimerEndOfEpisode(!sleepEndOfEpisode)}
              >
                End of Ep
              </button>
            )}
            {(sleepPresetMin !== null || sleepEndOfEpisode) && (
              <button
                type="button"
                className="pill-btn compact"
                onClick={() => {
                  onSetSleepTimerMinutes(0);
                  onSetSleepTimerEndOfEpisode?.(false);
                }}
              >
                Off
              </button>
            )}
          </div>
        </div>
      )}
    </div>
  ) : null;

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

        {nowPlayingBanner}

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
          <div
            style={{
              width: 124,
              height: 124,
              borderRadius: 16,
              overflow: "hidden",
              flexShrink: 0,
              border: "1px solid var(--border-strong)",
              boxShadow: "var(--shadow-card)",
              background:
                "radial-gradient(circle at 30% 25%, color-mix(in srgb, var(--primary) 28%, transparent), var(--surface-elevated))",
            }}
          >
            <SmartMediaImage
              src={selectedShow.artworkUrl}
              alt={selectedShow.title}
              category={selectedShow.genre}
              aspectClass="SQUARE_1_1"
              style={{ width: "100%", height: "100%", objectFit: "cover", display: "block" }}
            />
          </div>
          <div style={{ flex: 1, minWidth: 200, display: "grid", gap: 6 }}>
            <div style={{ display: "flex", gap: 8, alignItems: "center", flexWrap: "wrap" }}>
              <FlagBadge
                code={selectedShow.countryCode}
                countryName={LANGUAGE_META[selectedShow.language]?.label || selectedShow.language}
                size={14}
              />
              <span className="badge quality">{selectedShow.genre}</span>
              <span className="badge verified">Real Human Voice</span>
            </div>
            <h2 style={{ margin: 0, fontSize: 22, overflowWrap: "anywhere" }}>{selectedShow.title}</h2>
            <div style={{ fontSize: 13, color: "var(--text-muted)" }}>
              Narrated / Produced by <strong>{selectedShow.author}</strong> &bull;{" "}
              {selectedShow.episodes.length} episodes &bull; auto-plays next episode
            </div>
            <p style={{ margin: 0, fontSize: 13, color: "var(--text-muted)", lineHeight: 1.5, overflowWrap: "anywhere" }}>
              {selectedShow.description}
            </p>
            <div style={{ marginTop: 4 }}>
              <SpoilerRecapBox
                itemId={selectedShow.id}
                title={selectedShow.title}
                description={`${selectedShow.description} ${selectedShow.episodes.slice(0, 3).map((e) => `${e.title}: ${e.description || ""}`).join(" ")}`}
                compact
              />
            </div>
          </div>
        </div>

        <div style={{ display: "grid", gap: 10, minWidth: 0 }}>
          {[...selectedShow.episodes]
            .sort((a, b) => (Date.parse(b.publishedAtIso || "") || 0) - (Date.parse(a.publishedAtIso || "") || 0))
            .map((ep, epIndex) => {
            const isLoaded = activeAudio?.id === ep.id;
            const isActivelyPlaying = isLoaded && isAudioPlaying;
            const prog = audioProgress[ep.id];
            const hasResume =
              Boolean(prog) && prog.posSec >= 10 && (prog.durSec <= 0 || prog.posSec < prog.durSec - 15);
            const pct =
              hasResume && prog.durSec > 0
                ? Math.min(100, Math.round((prog.posSec / prog.durSec) * 100))
                : 0;
            const offlineSaved = offlineAudioMap[ep.id];
            const downloadPct = downloadingAudioMap[ep.id];
            const isDownloading = typeof downloadPct === "number";

            return (
              <div
                key={ep.id}
                style={{
                  background: isLoaded
                    ? "linear-gradient(135deg, color-mix(in srgb, var(--primary) 14%, var(--surface-elevated)), var(--surface))"
                    : "linear-gradient(180deg, color-mix(in srgb, var(--surface-elevated) 35%, var(--surface)), var(--surface))",
                  border: `1px solid ${isLoaded ? "var(--accent)" : "var(--border)"}`,
                  boxShadow: isLoaded ? "var(--shadow-card), var(--rim-highlight)" : "var(--rim-highlight)",
                  borderRadius: 16,
                  padding: "14px 16px",
                  display: "grid",
                  gap: 10,
                  minWidth: 0,
                  maxWidth: "100%",
                  overflow: "hidden",
                  transition: "border-color 0.18s ease, background 0.18s ease",
                }}
              >
                <div
                  style={{
                    display: "flex",
                    justifyContent: "space-between",
                    alignItems: "center",
                    gap: 14,
                    flexWrap: "wrap",
                    minWidth: 0,
                  }}
                >
                  <div style={{ flex: "1 1 260px", minWidth: 0 }}>
                    <div style={{ fontWeight: 700, fontSize: 14.5, color: "var(--text)", overflowWrap: "anywhere", display: "flex", alignItems: "center", gap: 7, flexWrap: "wrap" }}>
                      <span
                        style={{
                          fontSize: 11,
                          fontWeight: 800,
                          color: "var(--accent)",
                          background: "color-mix(in srgb, var(--accent) 14%, transparent)",
                          padding: "2px 7px",
                          borderRadius: 999,
                          flexShrink: 0,
                        }}
                      >
                        Ep {selectedShow.episodes.length - epIndex}
                      </span>
                      <span>{ep.title}</span>
                    </div>
                    <div
                      style={{
                        fontSize: 12,
                        color: "var(--accent-soft)",
                        marginTop: 3,
                        display: "flex",
                        gap: 8,
                        alignItems: "center",
                        flexWrap: "wrap",
                      }}
                    >
                      <span>
                        {ep.durationLabel} &bull; {new Date(ep.publishedAtIso).toLocaleDateString()}
                      </span>
                      {offlineSaved && (
                        <span
                          style={{
                            color: "#22C58B",
                            fontWeight: 700,
                            background: "rgba(34, 197, 139, 0.14)",
                            padding: "2px 7px",
                            borderRadius: 999,
                            fontSize: 11,
                          }}
                        >
                          Offline • {formatOfflineBytes(offlineSaved.bytes)}
                        </span>
                      )}
                      {isLoaded && (
                        <span
                          style={{
                            color: isActivelyPlaying ? "#22C58B" : "#F5B731",
                            fontWeight: 800,
                            background: isActivelyPlaying
                              ? "rgba(34, 197, 139, 0.14)"
                              : "rgba(245, 183, 49, 0.16)",
                            padding: "2px 7px",
                            borderRadius: 999,
                            fontSize: 11,
                          }}
                        >
                          {isActivelyPlaying ? "Playing Now" : "Paused"}
                        </span>
                      )}
                      {hasResume && (
                        <span
                          style={{
                            color: "var(--accent)",
                            fontWeight: 700,
                            background: "color-mix(in srgb, var(--accent) 14%, transparent)",
                            padding: "2px 7px",
                            borderRadius: 999,
                            fontSize: 11,
                          }}
                        >
                          Resume {formatClock(prog.posSec)}
                          {prog.durSec > 0 ? ` (${pct}%)` : ""}
                        </span>
                      )}
                    </div>
                    {ep.description && (
                      <div
                        style={{
                          fontSize: 12.5,
                          color: "var(--text-muted)",
                          marginTop: 5,
                          lineHeight: 1.45,
                          overflowWrap: "anywhere",
                        }}
                      >
                        {ep.description}
                      </div>
                    )}
                  </div>
                  <div style={{ display: "flex", gap: 8, alignItems: "center", flexWrap: "wrap" }}>
                    {onDownloadOfflineEpisode && (
                      offlineSaved ? (
                        <button
                          type="button"
                          className="pill-btn compact"
                          title="Remove offline download"
                          onClick={() => onDeleteOfflineEpisode?.(ep.id, ep.audioUrl)}
                          style={{ color: "#22C58B", borderColor: "rgba(34, 197, 139, 0.45)" }}
                        >
                          <CheckCircle2 size={13} /> Saved <Trash2 size={12} style={{ opacity: 0.7 }} />
                        </button>
                      ) : (
                        <button
                          type="button"
                          className="pill-btn compact"
                          disabled={isDownloading}
                          title="Save episode for offline listening"
                          onClick={() => onDownloadOfflineEpisode(selectedShow, ep)}
                        >
                          {isDownloading ? (
                            <>
                              <Loader2 size={13} /> {downloadPct}%
                            </>
                          ) : (
                            <>
                              <Download size={13} /> Save Offline
                            </>
                          )}
                        </button>
                      )
                    )}
                    <button
                      type="button"
                      className={`pill-btn ${isLoaded || hasResume ? "primary" : ""}`}
                      onClick={() => {
                        if (isLoaded && onToggleAudioPlayPause) {
                          onToggleAudioPlayPause();
                        } else {
                          playEpisodeFromShow(selectedShow, epIndex);
                        }
                      }}
                    >
                      {isActivelyPlaying ? <Pause size={14} /> : <Play size={14} />}{" "}
                      {isActivelyPlaying
                        ? "Pause"
                        : isLoaded
                        ? "Resume"
                        : hasResume
                        ? `Resume ${formatClock(prog.posSec)}`
                        : "Listen"}
                    </button>
                  </div>
                </div>
                {hasResume && pct > 0 && (
                  <div
                    style={{
                      width: "100%",
                      height: 4,
                      borderRadius: 999,
                      background: "color-mix(in srgb, var(--text-muted) 22%, transparent)",
                      overflow: "hidden",
                    }}
                  >
                    <div
                      style={{
                        width: `${pct}%`,
                        height: "100%",
                        background: "var(--accent)",
                      }}
                    />
                  </div>
                )}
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
            episodes — up to 2+ hours) with offline downloads, exact resume &amp; sleep fade-out.
          </span>
        </div>
        <span className="badge verified">
          <Sparkles size={11} /> Mystery &bull; Horror &bull; Offline &bull; Kids
        </span>
      </div>

      {nowPlayingBanner}

      <div style={{ display: "flex", gap: 8, flexWrap: "wrap", alignItems: "center" }}>
        <button
          type="button"
          className={`pill-btn compact ${offlineOnlyFilter ? "primary" : ""}`}
          onClick={() => setOfflineOnlyFilter((v) => !v)}
        >
          <Download size={12} /> Saved Offline ({offlineCount})
        </button>
        <span style={{ width: 1, height: 20, background: "var(--border)", margin: "0 2px" }} />
        {LANGUAGE_FILTERS.map((lang) => {
          const count = languageCounts[lang.id] ?? 0;
          if (lang.id !== "ALL" && count === 0) return null;
          return (
            <button
              key={lang.id}
              type="button"
              className={`pill-btn compact ${langFilter === lang.id ? "primary" : ""}`}
              onClick={() => {
                setLangFilter(lang.id);
                setGenreFilter("ALL");
              }}
            >
              {lang.label} ({count})
            </button>
          );
        })}
        <span style={{ width: 1, height: 20, background: "var(--border)", margin: "0 2px" }} />
        {availableGenres.map((g) => {
          const count =
            g === "ALL"
              ? showsForLanguage.length
              : showsForLanguage.filter((s) => s.genre === g).length;
          return (
            <button
              key={g}
              type="button"
              className={`pill-btn compact ${genreFilter === g ? "primary" : ""}`}
              onClick={() => setGenreFilter(g)}
            >
              {g === "ALL" ? `All Moods (${count})` : `${g} (${count})`}
            </button>
          );
        })}
      </div>

      {offlineOnlyFilter && offlineEntries.length > 0 && (
        <div style={{ display: "grid", gap: 8 }}>
          <div style={{ fontSize: 13, fontWeight: 700, color: "var(--accent)" }}>
            Downloaded Episodes Ready Offline ({offlineEntries.length})
          </div>
          <div style={{ display: "grid", gap: 8 }}>
            {offlineEntries.map((entry) => {
              const matchedShow = shows.find((s) => s.id === entry.showId);
              const matchedIndex = matchedShow?.episodes.findIndex((e) => e.id === entry.episodeId) ?? -1;
              const isLoaded = activeAudio?.id === entry.episodeId;
              const isActivelyPlaying = isLoaded && isAudioPlaying;
              return (
                <div
                  key={`offline_${entry.episodeId}`}
                  className="glass-panel"
                  style={{
                    padding: "10px 14px",
                    display: "flex",
                    alignItems: "center",
                    justifyContent: "space-between",
                    gap: 12,
                    flexWrap: "wrap",
                  }}
                >
                  <div style={{ minWidth: 0, flex: "1 1 220px" }}>
                    <div style={{ fontWeight: 700, fontSize: 13.5, overflow: "hidden", textOverflow: "ellipsis", whiteSpace: "nowrap" }}>
                      {entry.title}
                    </div>
                    <div style={{ fontSize: 11.5, color: "var(--text-muted)" }}>
                      {entry.showTitle} &bull; {entry.durationLabel} &bull; {formatOfflineBytes(entry.bytes)}
                    </div>
                  </div>
                  <div style={{ display: "flex", gap: 8, alignItems: "center" }}>
                    <button
                      type="button"
                      className="pill-btn compact"
                      onClick={() => onDeleteOfflineEpisode?.(entry.episodeId, entry.audioUrl)}
                      title="Delete offline copy"
                    >
                      <Trash2 size={13} />
                    </button>
                    <button
                      type="button"
                      className="pill-btn compact primary"
                      onClick={() => {
                        if (isLoaded && onToggleAudioPlayPause) {
                          onToggleAudioPlayPause();
                        } else if (matchedShow && matchedIndex >= 0) {
                          playEpisodeFromShow(matchedShow, matchedIndex);
                        } else {
                          onPlayAudio({
                            id: entry.episodeId,
                            name: `${entry.title} — ${entry.showTitle}`,
                            countryCode: "in",
                            countryName: "Offline",
                            flagEmoji: "🎧",
                            category: entry.genre,
                            streamUrl: entry.audioUrl,
                            logoUrl: entry.artworkUrl,
                            posterUrl: entry.artworkUrl,
                            language: entry.language,
                            audioLanguages: entry.language,
                            maturityRating: "PG",
                            isFeatured: false,
                            sourceOrigin: entry.author,
                            sourceType: "PODCAST",
                            durationLabel: entry.durationLabel,
                            creatorHandle: entry.author,
                            description: "",
                            qualityLabel: "OFFLINE",
                            ratingScore: 4.8,
                            releaseYear: 2026,
                            genresCsv: entry.genre,
                            hasCaptions: false,
                            probeSummary: "Saved Offline",
                            reviewCount: 0,
                            curatedRank: 1,
                            acclaimBadge: "Offline",
                            verificationStatus: "VERIFIED",
                            healthStatus: "PASS",
                            regionPillar: "GLOBAL",
                          });
                        }
                      }}
                    >
                      {isActivelyPlaying ? <Pause size={13} /> : <Play size={13} />}
                      {isActivelyPlaying ? "Pause" : isLoaded ? "Resume" : "Play Offline"}
                    </button>
                  </div>
                </div>
              );
            })}
          </div>
        </div>
      )}

      {filteredShows.length === 0 ? (
        <div
          className="glass-panel"
          style={{ padding: 28, textAlign: "center", color: "var(--text-muted)", fontSize: 13.5 }}
        >
          {offlineOnlyFilter
            ? "No offline episodes saved yet. Open any story show and tap Save Offline on an episode to listen without internet."
            : "No matching story shows found for this filter."}
        </div>
      ) : (
        <div className="media-grid square-grid" key={`story-grid-${langFilter}-${genreFilter}-${offlineOnlyFilter}`}>
          {filteredShows.map((show) => {
            const inProgressCount = show.episodes.filter((ep) => {
              const p = audioProgress[ep.id];
              return Boolean(p) && p.posSec >= 10 && (p.durSec <= 0 || p.posSec < p.durSec - 15);
            }).length;
            const savedShowCount = show.episodes.filter((ep) => Boolean(offlineAudioMap[ep.id])).length;
            const isActiveShow = Boolean(
              activeAudio && show.episodes.some((ep) => ep.id === activeAudio.id)
            );
            return (
              <div
                key={`${langFilter}-${genreFilter}-${show.id}`}
                className="media-card"
                onClick={() => setSelectedShowId(show.id)}
                style={{ borderColor: isActiveShow ? "var(--accent)" : undefined }}
              >
                <div className="thumb-wrap ratio-square">
                  <SmartMediaImage
                    key={`${show.id}-${show.artworkUrl}`}
                    src={show.artworkUrl}
                    alt={show.title}
                    category={show.genre}
                    aspectClass="SQUARE_1_1"
                  />
                  <div className="thumb-vignette" />
                  <span className="card-micro-badge verified">
                    {isActiveShow
                      ? isAudioPlaying
                        ? "Playing"
                        : "Paused"
                      : savedShowCount > 0
                      ? `${savedShowCount} Offline`
                      : inProgressCount > 0
                      ? `${inProgressCount} Resuming`
                      : show.episodes[0]?.durationLabel || `${show.episodes.length} EP`}
                  </span>
                </div>
                <div className="card-body">
                  <div className="card-title">{show.title}</div>
                  <div className="card-meta" style={{ display: "flex", alignItems: "center", gap: 5 }}>
                    <FlagBadge
                      code={show.countryCode}
                      countryName={LANGUAGE_META[show.language]?.label || show.language}
                      size={12}
                    />
                    <span>
                      {show.genre} &bull; {show.episodes.length} eps
                    </span>
                  </div>
                  <div style={{ fontSize: 11.5, color: "var(--text-muted)", marginTop: 2 }}>
                    {show.author}
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
