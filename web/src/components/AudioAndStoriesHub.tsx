import { useEffect, useMemo, useState } from "react";
import { BookOpen, Mic, Moon, Play, Radio, Square, Sun, Volume2 } from "lucide-react";
import { SAURATV_STORIES } from "../data/storiesCatalog";
import type { CatalogItem, StoryAudience, StoryEntry, StoryLanguage } from "../types";
import { buildFallbackThumbnail, normalizeArtworkUrl } from "../services/streamUtils";

interface AudioAndStoriesHubProps {
  radioStations: CatalogItem[];
  podcasts: CatalogItem[];
  activeAudio: CatalogItem | null;
  onPlayAudio: (item: CatalogItem) => void;
  onOpenWatchPlayer: (item: CatalogItem) => void;
}

type ReaderTheme = "MIDNIGHT" | "WARM_NIGHT" | "DAYLIGHT";

export function AudioAndStoriesHub({
  radioStations,
  podcasts,
  activeAudio,
  onPlayAudio,
  onOpenWatchPlayer,
}: AudioAndStoriesHubProps) {
  const [subTab, setSubTab] = useState<"RADIO" | "PODCASTS" | "STORIES">("RADIO");
  const [storyLang, setStoryLang] = useState<"ALL" | StoryLanguage>("ALL");
  const [storyAudience, setStoryAudience] = useState<"ALL" | StoryAudience>("ALL");
  const [activeStory, setActiveStory] = useState<StoryEntry | null>(SAURATV_STORIES[0]);
  const [readerTheme, setReaderTheme] = useState<ReaderTheme>("MIDNIGHT");
  const [fontSizePx, setFontSizePx] = useState(17);
  const [speakingIndex, setSpeakingIndex] = useState<number | null>(null);

  const filteredStories = useMemo(() => {
    return SAURATV_STORIES.filter((s) => {
      const langOk = storyLang === "ALL" || s.language === storyLang;
      const audOk = storyAudience === "ALL" || s.audience === storyAudience;
      return langOk && audOk;
    });
  }, [storyLang, storyAudience]);

  const stopSpeech = () => {
    if (typeof window !== "undefined" && "speechSynthesis" in window) {
      window.speechSynthesis.cancel();
    }
    setSpeakingIndex(null);
  };

  useEffect(() => {
    return () => stopSpeech();
  }, []);

  const readStoryAloud = (story: StoryEntry) => {
    if (typeof window === "undefined" || !("speechSynthesis" in window)) return;
    stopSpeech();
    const synth = window.speechSynthesis;
    const voices = synth.getVoices();
    const targetPrefix =
      story.language === "HINDI" ? "hi" : story.language === "NEPALI" ? "ne" : "en";
    const matchedVoice =
      voices.find((v) => v.lang.toLowerCase().startsWith(targetPrefix)) ||
      voices.find((v) => v.lang.toLowerCase().startsWith("hi")) ||
      voices.find((v) => v.lang.toLowerCase().startsWith("en"));

    story.paragraphs.forEach((paragraph, idx) => {
      const utt = new SpeechSynthesisUtterance(paragraph);
      if (matchedVoice) utt.voice = matchedVoice;
      utt.lang =
        story.language === "HINDI" ? "hi-IN" : story.language === "NEPALI" ? "ne-NP" : "en-US";
      utt.rate = story.audience === "DAILY_NIGHT" ? 0.9 : 0.96;
      utt.onstart = () => setSpeakingIndex(idx);
      if (idx === story.paragraphs.length - 1) {
        utt.onend = () => setSpeakingIndex(null);
      }
      synth.speak(utt);
    });
  };

  const readerColors =
    readerTheme === "DAYLIGHT"
      ? { bg: "#fdfaf3", fg: "#1e293b", border: "#e2d9c8" }
      : readerTheme === "WARM_NIGHT"
        ? { bg: "#1c1512", fg: "#f5e6d3", border: "#3e2f28" }
        : { bg: "#070c1a", fg: "#e2e8f0", border: "#1e325c" };

  return (
    <div className="page-container">
      <div className="section-header">
        <div>
          <h1 style={{ margin: 0, fontSize: 26 }}>Audio Hub & Night Stories</h1>
          <p style={{ margin: "4px 0 0", color: "var(--text-muted)", fontSize: 14 }}>
            Live FM Radio, Global Podcasts, and Bilingual Bedtime & Literary Stories with Voice Narration.
          </p>
        </div>
        <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
          <button
            type="button"
            className={`pill-btn ${subTab === "RADIO" ? "primary" : ""}`}
            onClick={() => setSubTab("RADIO")}
          >
            <Radio size={15} /> Live FM ({radioStations.length})
          </button>
          <button
            type="button"
            className={`pill-btn ${subTab === "PODCASTS" ? "primary" : ""}`}
            onClick={() => setSubTab("PODCASTS")}
          >
            <Mic size={15} /> Podcasts ({podcasts.length})
          </button>
          <button
            type="button"
            className={`pill-btn ${subTab === "STORIES" ? "primary" : ""}`}
            onClick={() => setSubTab("STORIES")}
          >
            <BookOpen size={15} /> Night Stories ({SAURATV_STORIES.length})
          </button>
        </div>
      </div>

      {subTab === "RADIO" && (
        <div className="media-grid">
          {radioStations.map((st) => {
            const isPlaying = activeAudio?.id === st.id;
            const art =
              normalizeArtworkUrl(st.logoUrl, "SQUARE_1_1") ||
              buildFallbackThumbnail(st.name, "LIVE FM", "SQUARE_1_1");
            return (
              <div
                key={st.id}
                className="media-card"
                onClick={() => onPlayAudio(st)}
                style={{ borderColor: isPlaying ? "var(--accent)" : undefined }}
              >
                <div className="thumb-wrap ratio-square">
                  <img src={art} alt={st.name} loading="lazy" />
                  <span className="badge live" style={{ position: "absolute", top: 10, left: 10 }}>
                    {isPlaying ? "PLAYING FM" : "LIVE FM"}
                  </span>
                </div>
                <div style={{ padding: 12 }}>
                  <div style={{ fontWeight: 700, fontSize: 15 }}>{st.name}</div>
                  <div style={{ fontSize: 12, color: "var(--text-muted)", marginTop: 4 }}>
                    {st.flagEmoji} {st.countryName} • {st.language}
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}

      {subTab === "PODCASTS" && (
        <div className="media-grid">
          {podcasts.map((pod) => {
            const art =
              normalizeArtworkUrl(pod.logoUrl, "SQUARE_1_1") ||
              buildFallbackThumbnail(pod.name, "PODCAST", "SQUARE_1_1");
            return (
              <div
                key={pod.id}
                className="media-card"
                onClick={() => onOpenWatchPlayer(pod)}
              >
                <div className="thumb-wrap ratio-square">
                  <img src={art} alt={pod.name} loading="lazy" />
                  <span className="badge quality" style={{ position: "absolute", top: 10, left: 10 }}>
                    PODCAST
                  </span>
                </div>
                <div style={{ padding: 12 }}>
                  <div style={{ fontWeight: 700, fontSize: 15 }}>{pod.name}</div>
                  <div style={{ fontSize: 12, color: "var(--text-muted)", marginTop: 4 }}>
                    {pod.creatorHandle} • {pod.category}
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}

      {subTab === "STORIES" && (
        <div>
          <div style={{ display: "flex", gap: 8, flexWrap: "wrap", marginBottom: 16 }}>
            {(["ALL", "ENGLISH", "HINDI", "NEPALI"] as const).map((lang) => (
              <button
                key={lang}
                type="button"
                className={`pill-btn ${storyLang === lang ? "primary" : ""}`}
                onClick={() => setStoryLang(lang)}
              >
                {lang}
              </button>
            ))}
            {(["ALL", "KIDS", "GENERAL", "DAILY_NIGHT"] as const).map((aud) => (
              <button
                key={aud}
                type="button"
                className={`pill-btn ${storyAudience === aud ? "primary" : ""}`}
                onClick={() => setStoryAudience(aud)}
              >
                {aud.replace("_", " ")}
              </button>
            ))}
          </div>

          <div style={{ display: "grid", gridTemplateColumns: "minmax(260px, 360px) 1fr", gap: 18 }}>
            <div style={{ display: "flex", flexDirection: "column", gap: 10 }}>
              {filteredStories.map((story) => (
                <div
                  key={story.id}
                  onClick={() => {
                    stopSpeech();
                    setActiveStory(story);
                  }}
                  style={{
                    padding: 14,
                    borderRadius: 14,
                    cursor: "pointer",
                    background: activeStory?.id === story.id ? "var(--surface-elevated)" : "var(--surface)",
                    border: `1px solid ${activeStory?.id === story.id ? "var(--accent)" : "var(--border)"}`,
                  }}
                >
                  <div style={{ fontSize: 11, color: "var(--accent-soft)", fontWeight: 700 }}>
                    {story.language} • {story.moodTag}
                  </div>
                  <div style={{ fontWeight: 700, fontSize: 15, marginTop: 4 }}>{story.title}</div>
                  <div style={{ fontSize: 12, color: "var(--text-muted)", marginTop: 4 }}>
                    {story.readMinutes} min read
                  </div>
                </div>
              ))}
            </div>

            {activeStory && (
              <div
                style={{
                  background: readerColors.bg,
                  color: readerColors.fg,
                  border: `1px solid ${readerColors.border}`,
                  borderRadius: 18,
                  padding: 26,
                }}
              >
                <div
                  style={{
                    display: "flex",
                    alignItems: "center",
                    justifyContent: "space-between",
                    flexWrap: "wrap",
                    gap: 10,
                    marginBottom: 16,
                  }}
                >
                  <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
                    <button
                      type="button"
                      className="pill-btn primary"
                      onClick={() =>
                        speakingIndex !== null ? stopSpeech() : readStoryAloud(activeStory)
                      }
                    >
                      {speakingIndex !== null ? <Square size={14} /> : <Volume2 size={14} />}
                      {speakingIndex !== null ? "Stop Narration" : "Listen with Voice"}
                    </button>
                    <button
                      type="button"
                      className="pill-btn"
                      onClick={() => setReaderTheme("MIDNIGHT")}
                    >
                      <Moon size={14} /> Midnight
                    </button>
                    <button
                      type="button"
                      className="pill-btn"
                      onClick={() => setReaderTheme("WARM_NIGHT")}
                    >
                      Warm
                    </button>
                    <button
                      type="button"
                      className="pill-btn"
                      onClick={() => setReaderTheme("DAYLIGHT")}
                    >
                      <Sun size={14} /> Daylight
                    </button>
                  </div>
                  <div style={{ display: "flex", alignItems: "center", gap: 8 }}>
                    <button
                      type="button"
                      className="pill-btn"
                      onClick={() => setFontSizePx((s) => Math.max(14, s - 2))}
                    >
                      A-
                    </button>
                    <button
                      type="button"
                      className="pill-btn"
                      onClick={() => setFontSizePx((s) => Math.min(24, s + 2))}
                    >
                      A+
                    </button>
                  </div>
                </div>

                <h2 style={{ marginTop: 0 }}>{activeStory.title}</h2>
                <p style={{ opacity: 0.8, marginTop: 0 }}>{activeStory.subtitle}</p>

                {activeStory.paragraphs.map((p, idx) => (
                  <p
                    key={idx}
                    style={{
                      fontSize: fontSizePx,
                      lineHeight: 1.75,
                      padding: speakingIndex === idx ? "8px 12px" : 0,
                      borderRadius: 10,
                      background:
                        speakingIndex === idx ? "rgba(5, 203, 253, 0.14)" : "transparent",
                    }}
                  >
                    {p}
                  </p>
                ))}

                <div
                  style={{
                    marginTop: 20,
                    paddingTop: 14,
                    borderTop: `1px solid ${readerColors.border}`,
                    fontSize: 13,
                    opacity: 0.85,
                  }}
                >
                  <Play size={12} style={{ verticalAlign: "middle", marginRight: 6 }} />
                  Moral: {activeStory.moral}
                </div>
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
