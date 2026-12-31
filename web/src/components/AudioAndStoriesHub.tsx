import { useEffect, useMemo, useRef, useState } from "react";
import {
  BookOpen,
  CloudRain,
  Mic,
  Moon,
  Pause,
  Play,
  Radio,
  RefreshCw,
  Sparkles,
  Square,
  Sun,
  Timer,
  Volume2,
  Wind,
} from "lucide-react";
import { SAURATV_STORIES } from "../data/storiesCatalog";
import type {
  CatalogItem,
  PodcastEpisode,
  PodcastShow,
  StoryAudience,
  StoryEntry,
  StoryLanguage,
} from "../types";
import { FlagBadge } from "./FlagBadge";
import { PodcastHubView } from "./PodcastHubView";
import {
  RealAudioStoriesPanel,
  type AudioProgressEntry,
  type RealAudioStoryEpisode,
  type RealAudioStoryShow,
} from "./RealAudioStoriesPanel";
import type { OfflineAudioEntry } from "../services/offlineAudio";
import { SmartMediaImage } from "./SmartMediaImage";

interface AudioAndStoriesHubProps {
  radioStations: CatalogItem[];
  podcasts: CatalogItem[];
  podcastShows?: PodcastShow[];
  followedIds?: Set<string>;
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
  onOpenWatchPlayer: (item: CatalogItem) => void;
  onToggleFollow?: (id: string, label: string) => void;
  onPlayPodcastEpisode?: (show: PodcastShow, episode: PodcastEpisode) => void;
  onEnqueueEpisode?: (show: PodcastShow, episode: PodcastEpisode) => void;
  onShare?: (title: string, id: string) => void;
  selectedPodcastShow?: PodcastShow | null;
  onSelectPodcastShow?: (show: PodcastShow | null) => void;
  onRefreshLiveRadio?: () => void;
  liveRadioRefreshing?: boolean;
  initialSubTab?: "RADIO" | "PODCASTS" | "STORIES";
}

type ReaderTheme = "MIDNIGHT" | "WARM_NIGHT" | "DAYLIGHT";
type AmbientSound = "OFF" | "RAIN" | "WIND" | "DRONE";

function splitIntoCalmSentences(text: string): string[] {
  const parts = text
    .split(/(?<=[.!?।|])\s+/)
    .map((s) => s.trim())
    .filter(Boolean);
  return parts.length > 0 ? parts : [text];
}

function pickSleepyVoice(
  voices: SpeechSynthesisVoice[],
  lang: StoryLanguage,
  preferredName: string
): SpeechSynthesisVoice | undefined {
  if (preferredName) {
    const manual = voices.find((v) => v.name === preferredName);
    if (manual) return manual;
  }
  const prefix = lang === "HINDI" ? "hi" : lang === "NEPALI" ? "ne" : "en";
  const langMatches = voices.filter((v) => v.lang.toLowerCase().startsWith(prefix));
  const pool =
    langMatches.length > 0
      ? langMatches
      : lang === "NEPALI"
      ? voices.filter((v) => v.lang.toLowerCase().startsWith("hi"))
      : voices;

  const softKeywords = [
    "natural",
    "neural",
    "samantha",
    "moira",
    "karen",
    "serena",
    "aria",
    "jenny",
    "sonia",
    "neerja",
    "heera",
    "lekha",
    "google uk english female",
    "female",
    "soft",
  ];
  for (const kw of softKeywords) {
    const found = pool.find((v) => v.name.toLowerCase().includes(kw));
    if (found) return found;
  }
  return pool[0] || voices[0];
}

class SleepAmbientSynth {
  private ctx: AudioContext | null = null;
  private gain: GainNode | null = null;
  private cleanupNodes: Array<AudioNode> = [];

  start(mode: AmbientSound, volume: number) {
    this.stop();
    if (mode === "OFF" || typeof window === "undefined") return;
    const AudioCtx =
      window.AudioContext ||
      (window as unknown as { webkitAudioContext?: typeof AudioContext }).webkitAudioContext;
    if (!AudioCtx) return;

    const ctx = new AudioCtx();
    const masterGain = ctx.createGain();
    masterGain.gain.setValueAtTime(0.001, ctx.currentTime);
    masterGain.gain.exponentialRampToValueAtTime(Math.max(0.01, volume * 0.35), ctx.currentTime + 1.8);
    masterGain.connect(ctx.destination);

    if (mode === "RAIN" || mode === "WIND") {
      const bufferSize = ctx.sampleRate * 3;
      const buffer = ctx.createBuffer(1, bufferSize, ctx.sampleRate);
      const data = buffer.getChannelData(0);
      let b0 = 0, b1 = 0, b2 = 0, b3 = 0, b4 = 0, b5 = 0, b6 = 0;
      for (let i = 0; i < bufferSize; i += 1) {
        const white = Math.random() * 2 - 1;
        b0 = 0.99886 * b0 + white * 0.0555179;
        b1 = 0.99332 * b1 + white * 0.0750759;
        b2 = 0.96900 * b2 + white * 0.1538520;
        b3 = 0.86650 * b3 + white * 0.3104856;
        b4 = 0.55000 * b4 + white * 0.5329522;
        b5 = -0.7616 * b5 - white * 0.0168980;
        data[i] = (b0 + b1 + b2 + b3 + b4 + b5 + b6 + white * 0.5362) * 0.04;
        b6 = white * 0.115926;
      }
      const noise = ctx.createBufferSource();
      noise.buffer = buffer;
      noise.loop = true;

      const filter = ctx.createBiquadFilter();
      filter.type = mode === "RAIN" ? "lowpass" : "bandpass";
      filter.frequency.value = mode === "RAIN" ? 1150 : 320;
      filter.Q.value = mode === "RAIN" ? 0.5 : 1.1;

      if (mode === "WIND") {
        const lfo = ctx.createOscillator();
        const lfoGain = ctx.createGain();
        lfo.frequency.value = 0.09;
        lfoGain.gain.value = 140;
        lfo.connect(lfoGain);
        lfoGain.connect(filter.frequency);
        lfo.start();
        this.cleanupNodes.push(lfo, lfoGain);
      }

      noise.connect(filter);
      filter.connect(masterGain);
      noise.start();
      this.cleanupNodes.push(noise, filter);
    } else if (mode === "DRONE") {
      const osc1 = ctx.createOscillator();
      const osc2 = ctx.createOscillator();
      const filter = ctx.createBiquadFilter();
      osc1.type = "sine";
      osc2.type = "sine";
      osc1.frequency.value = 110;
      osc2.frequency.value = 164.81;
      filter.type = "lowpass";
      filter.frequency.value = 260;
      osc1.connect(filter);
      osc2.connect(filter);
      filter.connect(masterGain);
      osc1.start();
      osc2.start();
      this.cleanupNodes.push(osc1, osc2, filter);
    }

    this.ctx = ctx;
    this.gain = masterGain;
  }

  setVolume(volume: number) {
    if (this.ctx && this.gain) {
      this.gain.gain.setTargetAtTime(Math.max(0.001, volume * 0.35), this.ctx.currentTime, 0.25);
    }
  }

  stop() {
    if (this.ctx && this.gain) {
      try {
        this.gain.gain.setTargetAtTime(0.0001, this.ctx.currentTime, 0.2);
      } catch {
        // ignore
      }
      const oldCtx = this.ctx;
      const nodes = this.cleanupNodes;
      window.setTimeout(() => {
        nodes.forEach((n) => {
          try {
            if ("stop" in n && typeof (n as OscillatorNode).stop === "function") {
              (n as OscillatorNode).stop();
            }
            n.disconnect();
          } catch {
            // ignore
          }
        });
        oldCtx.close().catch(() => {});
      }, 450);
    }
    this.ctx = null;
    this.gain = null;
    this.cleanupNodes = [];
  }
}

export function AudioAndStoriesHub({
  radioStations,
  podcasts,
  podcastShows = [],
  followedIds = new Set(),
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
  onOpenWatchPlayer,
  onToggleFollow,
  onPlayPodcastEpisode,
  onEnqueueEpisode,
  onShare,
  selectedPodcastShow = null,
  onSelectPodcastShow,
  onRefreshLiveRadio,
  liveRadioRefreshing = false,
  initialSubTab = "RADIO",
}: AudioAndStoriesHubProps) {
  const [subTab, setSubTab] = useState<"RADIO" | "PODCASTS" | "STORIES">(initialSubTab);
  const [storiesMode, setStoriesMode] = useState<"REAL_AUDIO" | "READ_ALONG">("REAL_AUDIO");
  const [internalSelectedShow, setInternalSelectedShow] = useState<PodcastShow | null>(null);
  const [storyLang, setStoryLang] = useState<"ALL" | StoryLanguage>("ALL");
  const [storyAudience, setStoryAudience] = useState<"ALL" | StoryAudience>("ALL");
  const [activeStory, setActiveStory] = useState<StoryEntry | null>(SAURATV_STORIES[0]);
  const [readerTheme, setReaderTheme] = useState<ReaderTheme>("MIDNIGHT");
  const [fontSizePx, setFontSizePx] = useState(18);

  // Sleepy narration controls
  const [speakingIndex, setSpeakingIndex] = useState<number | null>(null);
  const [isNarrating, setIsNarrating] = useState(false);
  const [isNarrationPaused, setIsNarrationPaused] = useState(false);
  const [sleepRate, setSleepRate] = useState(0.68);
  const [sleepPitch, setSleepPitch] = useState(0.78);
  const [pauseMs, setPauseMs] = useState(1450);
  const [voiceVolume, setVoiceVolume] = useState(0.75);
  const [voices, setVoices] = useState<SpeechSynthesisVoice[]>([]);
  const [selectedVoiceName, setSelectedVoiceName] = useState("");
  const [ambient, setAmbient] = useState<AmbientSound>("OFF");
  const [ambientVolume, setAmbientVolume] = useState(0.45);
  const [sleepTimerMin, setSleepTimerMin] = useState<number>(0);
  const [sleepSecondsLeft, setSleepSecondsLeft] = useState<number>(0);

  const narrateSessionRef = useRef(0);
  const pauseTimerRef = useRef<number | null>(null);
  const ambientSynthRef = useRef<SleepAmbientSynth | null>(null);
  const storiesListRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    setSubTab(initialSubTab);
  }, [initialSubTab]);

  useEffect(() => {
    if (typeof window === "undefined" || !("speechSynthesis" in window)) return;
    const loadVoices = () => setVoices(window.speechSynthesis.getVoices());
    loadVoices();
    window.speechSynthesis.addEventListener("voiceschanged", loadVoices);
    return () => {
      window.speechSynthesis.removeEventListener("voiceschanged", loadVoices);
    };
  }, []);

  useEffect(() => {
    if (!ambientSynthRef.current) {
      ambientSynthRef.current = new SleepAmbientSynth();
    }
    ambientSynthRef.current.start(ambient, ambientVolume);
    return () => {
      ambientSynthRef.current?.stop();
    };
  }, [ambient]);

  useEffect(() => {
    ambientSynthRef.current?.setVolume(ambientVolume);
  }, [ambientVolume]);

  useEffect(() => {
    if (sleepTimerMin <= 0) {
      setSleepSecondsLeft(0);
      return;
    }
    setSleepSecondsLeft(sleepTimerMin * 60);
    const id = window.setInterval(() => {
      setSleepSecondsLeft((prev) => {
        if (prev <= 1) {
          stopSpeech();
          setAmbient("OFF");
          setSleepTimerMin(0);
          return 0;
        }
        return prev - 1;
      });
    }, 1000);
    return () => window.clearInterval(id);
  }, [sleepTimerMin]);

  const filteredStories = useMemo(() => {
    return SAURATV_STORIES.filter((s) => {
      const langOk = storyLang === "ALL" || s.language === storyLang;
      const audOk = storyAudience === "ALL" || s.audience === storyAudience;
      return langOk && audOk;
    });
  }, [storyLang, storyAudience]);

  const stopSpeech = () => {
    narrateSessionRef.current += 1;
    if (pauseTimerRef.current !== null) {
      window.clearTimeout(pauseTimerRef.current);
      pauseTimerRef.current = null;
    }
    if (typeof window !== "undefined" && "speechSynthesis" in window) {
      window.speechSynthesis.cancel();
    }
    setSpeakingIndex(null);
    setIsNarrating(false);
    setIsNarrationPaused(false);
  };

  const togglePauseSpeech = () => {
    if (typeof window === "undefined" || !("speechSynthesis" in window)) return;
    if (window.speechSynthesis.paused || isNarrationPaused) {
      window.speechSynthesis.resume();
      setIsNarrationPaused(false);
    } else {
      window.speechSynthesis.pause();
      setIsNarrationPaused(true);
    }
  };

  useEffect(() => {
    return () => {
      stopSpeech();
      ambientSynthRef.current?.stop();
    };
  }, []);

  const startSleepyNarration = (story: StoryEntry) => {
    if (typeof window === "undefined" || !("speechSynthesis" in window)) return;
    stopSpeech();
    const sessionId = narrateSessionRef.current;
    const synth = window.speechSynthesis;
    const available = synth.getVoices();
    const voice = pickSleepyVoice(available, story.language, selectedVoiceName);
    const queue: Array<{ paragraphIdx: number; text: string; isParaEnd: boolean }> = [];

    story.paragraphs.forEach((p, idx) => {
      const sentences = splitIntoCalmSentences(p);
      sentences.forEach((s, si) => {
        queue.push({
          paragraphIdx: idx,
          text: s,
          isParaEnd: si === sentences.length - 1,
        });
      });
    });

    setIsNarrating(true);
    let cursor = 0;

    const speakNext = () => {
      if (narrateSessionRef.current !== sessionId) return;
      if (cursor >= queue.length) {
        setSpeakingIndex(null);
        setIsNarrating(false);
        return;
      }
      const chunk = queue[cursor];
      cursor += 1;

      const utt = new SpeechSynthesisUtterance(chunk.text);
      if (voice) utt.voice = voice;
      utt.lang =
        story.language === "HINDI" ? "hi-IN" : story.language === "NEPALI" ? "ne-NP" : "en-US";
      // Very calm, sleepy bedtime voice tuning
      utt.rate = story.audience === "DAILY_NIGHT" ? sleepRate : Math.min(0.95, sleepRate + 0.08);
      utt.pitch = sleepPitch;
      utt.volume = voiceVolume;

      utt.onstart = () => {
        if (narrateSessionRef.current === sessionId) {
          setSpeakingIndex(chunk.paragraphIdx);
        }
      };
      utt.onend = () => {
        if (narrateSessionRef.current !== sessionId) return;
        const delay = chunk.isParaEnd ? Math.max(pauseMs * 1.9, 2400) : pauseMs;
        pauseTimerRef.current = window.setTimeout(speakNext, delay);
      };
      utt.onerror = () => {
        if (narrateSessionRef.current !== sessionId) return;
        pauseTimerRef.current = window.setTimeout(speakNext, 600);
      };
      synth.speak(utt);
    };

    speakNext();
  };

  const applyDeepSleepPreset = () => {
    setSleepRate(0.62);
    setSleepPitch(0.74);
    setPauseMs(1800);
    setVoiceVolume(0.68);
    if (ambient === "OFF") setAmbient("RAIN");
    if (sleepTimerMin === 0) setSleepTimerMin(30);
  };

  const readerColors =
    readerTheme === "DAYLIGHT"
      ? { bg: "#fdfaf3", fg: "#1e293b", border: "#e2d9c8" }
      : readerTheme === "WARM_NIGHT"
        ? { bg: "#1c130f", fg: "#f6e5cf", border: "#3d2c23" }
        : { bg: "#050916", fg: "#e2e8f0", border: "#1e325c" };

  const formatTimer = (secs: number) => {
    const m = Math.floor(secs / 60);
    const s = secs % 60;
    return `${String(m).padStart(2, "0")}:${String(s).padStart(2, "0")}`;
  };

  const nightCount = SAURATV_STORIES.filter((s) => s.audience === "DAILY_NIGHT").length;

  return (
    <div className="page-container">
      <div className="section-header" style={{ minWidth: 0 }}>
        <div style={{ flex: "1 1 320px", minWidth: 0 }}>
          <h1 style={{ margin: 0, fontSize: 28 }}>Audio Hub &amp; Real Audio Stories</h1>
          <p style={{ margin: "4px 0 0", color: "var(--text-muted)", fontSize: 14 }}>
            {radioStations.length} Live FM stations, {podcastShows.length || podcasts.length} Podcast Shows, and 33 Human-Narrated Long Story Shows (Mystery, Horror, Thriller, LibriVox Classics &amp; Deep Sleep).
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
            <Mic size={15} /> Podcasts ({podcastShows.length || podcasts.length})
          </button>
          <button
            type="button"
            className={`pill-btn ${subTab === "STORIES" ? "primary" : ""}`}
            onClick={() => setSubTab("STORIES")}
          >
            <BookOpen size={15} /> Stories &amp; Mystery
          </button>
        </div>
      </div>

      {subTab === "RADIO" && (
        <div>
          {onRefreshLiveRadio && (
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 14, flexWrap: "wrap", gap: 10 }}>
              <span style={{ fontSize: 13, color: "var(--text-muted)" }}>
                Live directory powered by Radio Browser with verified HTTPS audio streams.
              </span>
              <button
                type="button"
                className="pill-btn compact"
                disabled={liveRadioRefreshing}
                onClick={onRefreshLiveRadio}
              >
                <RefreshCw size={13} />
                {liveRadioRefreshing ? "Refreshing..." : "Refresh Live Radio"}
              </button>
            </div>
          )}
          <div className="media-grid square-grid">
            {radioStations.map((st) => {
              const isPlaying = activeAudio?.id === st.id;
              return (
                <div
                  key={st.id}
                  className="media-card"
                  onClick={() => onPlayAudio(st)}
                  style={{ borderColor: isPlaying ? "var(--accent)" : undefined }}
                >
                  <div className="thumb-wrap ratio-square">
                    <SmartMediaImage
                      src={st.logoUrl}
                      alt={st.name}
                      category="LIVE FM"
                      aspectClass="SQUARE_1_1"
                    />
                    <div className="thumb-vignette" />
                    <span className="card-micro-badge live">
                      {isPlaying ? "PLAYING" : "FM"}
                    </span>
                  </div>
                  <div className="card-body">
                    <div className="card-title">{st.name}</div>
                    <div className="card-meta" style={{ display: "flex", alignItems: "center", gap: 5 }}>
                      <FlagBadge code={st.countryCode} countryName={st.countryName} size={12} />
                      <span>{st.countryName} • {st.language}</span>
                    </div>
                  </div>
                </div>
              );
            })}
          </div>
        </div>
      )}

      {subTab === "PODCASTS" && (
        podcastShows.length > 0 && onPlayPodcastEpisode && onEnqueueEpisode ? (
          <PodcastHubView
            shows={podcastShows}
            followedIds={followedIds}
            activeAudioUrl={activeAudio?.streamUrl}
            onToggleFollow={onToggleFollow || (() => {})}
            onPlayEpisode={onPlayPodcastEpisode}
            onEnqueueEpisode={onEnqueueEpisode}
            onShare={onShare || (() => {})}
            selectedShow={onSelectPodcastShow ? selectedPodcastShow : internalSelectedShow}
            onSelectShow={onSelectPodcastShow || setInternalSelectedShow}
          />
        ) : (
          <div className="media-grid square-grid">
            {podcasts.map((pod) => (
              <div
                key={pod.id}
                className="media-card"
                onClick={() => onOpenWatchPlayer(pod)}
              >
                <div className="thumb-wrap ratio-square">
                  <SmartMediaImage
                    src={pod.logoUrl}
                    alt={pod.name}
                    category="PODCAST"
                    aspectClass="SQUARE_1_1"
                  />
                  <div className="thumb-vignette" />
                  <span className="card-micro-badge">PODCAST</span>
                </div>
                <div className="card-body">
                  <div className="card-title">{pod.name}</div>
                  <div className="card-meta">
                    {pod.creatorHandle} • {pod.category}
                  </div>
                </div>
              </div>
            ))}
          </div>
        )
      )}

      {subTab === "STORIES" && (
        <div>
          <div style={{ display: "flex", gap: 8, flexWrap: "wrap", marginBottom: 16, alignItems: "center" }}>
            <button
              type="button"
              className={`pill-btn ${storiesMode === "REAL_AUDIO" ? "primary" : ""}`}
              onClick={() => {
                stopSpeech();
                setStoriesMode("REAL_AUDIO");
              }}
            >
              🎧 Real Human Audio (Long &amp; Mystery)
            </button>
            <button
              type="button"
              className={`pill-btn ${storiesMode === "READ_ALONG" ? "primary" : ""}`}
              onClick={() => setStoriesMode("READ_ALONG")}
            >
              📖 Written Tales ({SAURATV_STORIES.length} • {nightCount} Night)
            </button>
          </div>

          {storiesMode === "REAL_AUDIO" ? (
            <RealAudioStoriesPanel
              activeAudio={activeAudio}
              isAudioPlaying={isAudioPlaying}
              audioCurrentSec={audioCurrentSec}
              audioDurationSec={audioDurationSec}
              audioProgress={audioProgress}
              offlineAudioMap={offlineAudioMap}
              downloadingAudioMap={downloadingAudioMap}
              sleepPresetMin={sleepPresetMin}
              sleepEndOfEpisode={sleepEndOfEpisode}
              sleepRemainingSec={sleepRemainingSec}
              onSetSleepTimerMinutes={onSetSleepTimerMinutes}
              onSetSleepTimerEndOfEpisode={onSetSleepTimerEndOfEpisode}
              onDownloadOfflineEpisode={onDownloadOfflineEpisode}
              onDeleteOfflineEpisode={onDeleteOfflineEpisode}
              onPlayAudio={onPlayAudio}
              onPlayAudioWithQueue={onPlayAudioWithQueue}
              onToggleAudioPlayPause={onToggleAudioPlayPause}
              onSeekAudioRelative={onSeekAudioRelative}
            />
          ) : (
            <div>
          <div style={{ display: "flex", gap: 8, flexWrap: "wrap", marginBottom: 16, alignItems: "center" }}>
            {(["ALL", "ENGLISH", "HINDI", "NEPALI"] as const).map((lang) => {
              const count =
                lang === "ALL"
                  ? SAURATV_STORIES.length
                  : SAURATV_STORIES.filter((s) => s.language === lang).length;
              return (
                <button
                  key={lang}
                  type="button"
                  className={`pill-btn ${storyLang === lang ? "primary" : ""}`}
                  onClick={() => {
                    setStoryLang(lang);
                    setStoryAudience("ALL");
                    storiesListRef.current?.scrollTo({ top: 0 });
                  }}
                >
                  {lang} ({count})
                </button>
              );
            })}
            <span style={{ width: 1, height: 22, background: "var(--border)", margin: "0 4px" }} />
            {(["ALL", "DAILY_NIGHT", "KIDS", "GENERAL"] as const).map((aud) => (
              <button
                key={aud}
                type="button"
                className={`pill-btn ${storyAudience === aud ? "primary" : ""}`}
                onClick={() => {
                  setStoryAudience(aud);
                  storiesListRef.current?.scrollTo({ top: 0 });
                }}
              >
                {aud === "DAILY_NIGHT" ? "🌙 Deep Sleep Night" : aud.replace("_", " ")}
              </button>
            ))}
          </div>

          <div className="stories-layout">
            <div className="stories-list" ref={storiesListRef} key={`written-${storyLang}-${storyAudience}`}>
              {filteredStories.map((story) => {
                const selected = activeStory?.id === story.id;
                return (
                  <button
                    key={story.id}
                    type="button"
                    className={`story-list-item ${selected ? "selected" : ""}`}
                    onClick={() => {
                      stopSpeech();
                      setActiveStory(story);
                    }}
                  >
                    <div style={{ fontSize: 11, color: "var(--accent-soft)", fontWeight: 700, display: "flex", justifyContent: "space-between" }}>
                      <span>{story.language} • {story.moodTag}</span>
                      {story.audience === "DAILY_NIGHT" && <span>🌙</span>}
                    </div>
                    <div style={{ fontWeight: 700, fontSize: 15, marginTop: 4, color: "var(--text)" }}>
                      {story.title}
                    </div>
                    <div style={{ fontSize: 12, color: "var(--text-muted)", marginTop: 3 }}>
                      {story.readMinutes} min calm listen • {story.paragraphs.length} parts
                    </div>
                  </button>
                );
              })}
            </div>

            {activeStory && (
              <div
                className={`sleep-reader-card ${isNarrating && !isNarrationPaused ? "breathing" : ""}`}
                style={{
                  background:
                    readerTheme === "MIDNIGHT"
                      ? "radial-gradient(circle at top right, rgba(5, 203, 253, 0.12), transparent 45%), #050916"
                      : readerColors.bg,
                  color: readerColors.fg,
                  border: `1px solid ${readerColors.border}`,
                }}
              >
                {/* Narration toolbar */}
                <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", flexWrap: "wrap", gap: 10, marginBottom: 14 }}>
                  <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
                    {isNarrating ? (
                      <>
                        <button
                          type="button"
                          className="pill-btn primary"
                          onClick={togglePauseSpeech}
                        >
                          {isNarrationPaused ? <Play size={14} /> : <Pause size={14} />}
                          {isNarrationPaused ? "Resume" : "Pause"}
                        </button>
                        <button
                          type="button"
                          className="pill-btn"
                          onClick={stopSpeech}
                        >
                          <Square size={14} /> Stop
                        </button>
                      </>
                    ) : (
                      <button
                        type="button"
                        className="pill-btn primary"
                        onClick={() => startSleepyNarration(activeStory)}
                      >
                        <Volume2 size={14} /> Listen • Sleepy Voice
                      </button>
                    )}
                    <button
                      type="button"
                      className="pill-btn"
                      onClick={applyDeepSleepPreset}
                      title="Slow whispery pace + soft rain + 30m sleep timer"
                    >
                      <Sparkles size={14} /> Deep Sleep Mode
                    </button>
                    <button type="button" className="pill-btn" onClick={() => setReaderTheme("MIDNIGHT")}>
                      <Moon size={14} /> Midnight
                    </button>
                    <button type="button" className="pill-btn" onClick={() => setReaderTheme("WARM_NIGHT")}>
                      Warm
                    </button>
                    <button type="button" className="pill-btn" onClick={() => setReaderTheme("DAYLIGHT")}>
                      <Sun size={14} /> Daylight
                    </button>
                  </div>
                  <div style={{ display: "flex", alignItems: "center", gap: 6 }}>
                    <button type="button" className="pill-btn" onClick={() => setFontSizePx((s) => Math.max(15, s - 2))}>
                      A-
                    </button>
                    <button type="button" className="pill-btn" onClick={() => setFontSizePx((s) => Math.min(26, s + 2))}>
                      A+
                    </button>
                  </div>
                </div>

                {/* Sleepy voice tuning + ambient soundscape + sleep timer */}
                <div className="sleep-controls-panel">
                  <div className="sleep-control-item">
                    <label>Pace: <strong>{sleepRate.toFixed(2)}x</strong> (slower = sleepier)</label>
                    <input
                      type="range"
                      min={0.5}
                      max={1.0}
                      step={0.02}
                      value={sleepRate}
                      onChange={(e) => setSleepRate(Number(e.target.value))}
                    />
                  </div>
                  <div className="sleep-control-item">
                    <label>Pitch: <strong>{sleepPitch.toFixed(2)}</strong> (lower = warmer)</label>
                    <input
                      type="range"
                      min={0.6}
                      max={1.0}
                      step={0.02}
                      value={sleepPitch}
                      onChange={(e) => setSleepPitch(Number(e.target.value))}
                    />
                  </div>
                  <div className="sleep-control-item">
                    <label>Breath Pause: <strong>{(pauseMs / 1000).toFixed(1)}s</strong></label>
                    <input
                      type="range"
                      min={500}
                      max={2800}
                      step={100}
                      value={pauseMs}
                      onChange={(e) => setPauseMs(Number(e.target.value))}
                    />
                  </div>
                  <div className="sleep-control-item">
                    <label>Voice Volume: <strong>{Math.round(voiceVolume * 100)}%</strong></label>
                    <input
                      type="range"
                      min={0.3}
                      max={1.0}
                      step={0.05}
                      value={voiceVolume}
                      onChange={(e) => setVoiceVolume(Number(e.target.value))}
                    />
                  </div>

                  {voices.length > 0 && (
                    <div className="sleep-control-item" style={{ gridColumn: "1 / -1" }}>
                      <label>Narrator Voice (auto-picks softest available)</label>
                      <select
                        value={selectedVoiceName}
                        onChange={(e) => setSelectedVoiceName(e.target.value)}
                        className="sleep-select"
                      >
                        <option value="">Auto — Calmest Voice for {activeStory.language}</option>
                        {voices.map((v) => (
                          <option key={v.name} value={v.name}>
                            {v.name} ({v.lang})
                          </option>
                        ))}
                      </select>
                    </div>
                  )}

                  <div className="sleep-control-row" style={{ gridColumn: "1 / -1" }}>
                    <div style={{ display: "flex", gap: 6, flexWrap: "wrap", alignItems: "center" }}>
                      <span style={{ fontSize: 12, opacity: 0.78, fontWeight: 600 }}>Ambient:</span>
                      {(
                        [
                          { id: "OFF", label: "Off", icon: Square },
                          { id: "RAIN", label: "Soft Rain", icon: CloudRain },
                          { id: "WIND", label: "Night Breeze", icon: Wind },
                          { id: "DRONE", label: "Warm Drone", icon: Moon },
                        ] as const
                      ).map((snd) => {
                        const Icon = snd.icon;
                        return (
                          <button
                            key={snd.id}
                            type="button"
                            className={`pill-btn compact ${ambient === snd.id ? "primary" : ""}`}
                            onClick={() => setAmbient(snd.id)}
                          >
                            <Icon size={12} /> {snd.label}
                          </button>
                        );
                      })}
                      {ambient !== "OFF" && (
                        <input
                          type="range"
                          min={0.1}
                          max={1.0}
                          step={0.05}
                          value={ambientVolume}
                          onChange={(e) => setAmbientVolume(Number(e.target.value))}
                          style={{ width: 90 }}
                          aria-label="Ambient sound volume"
                        />
                      )}
                    </div>

                    <div style={{ display: "flex", gap: 6, flexWrap: "wrap", alignItems: "center" }}>
                      <Timer size={13} />
                      <span style={{ fontSize: 12, opacity: 0.78, fontWeight: 600 }}>
                        {sleepSecondsLeft > 0 ? formatTimer(sleepSecondsLeft) : "Sleep Timer:"}
                      </span>
                      {[0, 15, 30, 45, 60].map((m) => (
                        <button
                          key={m}
                          type="button"
                          className={`pill-btn compact ${sleepTimerMin === m ? "primary" : ""}`}
                          onClick={() => setSleepTimerMin(m)}
                        >
                          {m === 0 ? "Off" : `${m}m`}
                        </button>
                      ))}
                    </div>
                  </div>
                </div>

                <div style={{ display: "flex", gap: 8, alignItems: "center", marginBottom: 8 }}>
                  <span className="badge quality">{activeStory.language}</span>
                  <span className="badge verified">{activeStory.moodTag}</span>
                  <span style={{ fontSize: 12, opacity: 0.75 }}>{activeStory.readMinutes} min read</span>
                </div>
                <h2 style={{ marginTop: 0, fontSize: 28 }}>{activeStory.title}</h2>
                <p style={{ opacity: 0.8, marginTop: 0, fontSize: 15 }}>{activeStory.subtitle}</p>

                {activeStory.paragraphs.map((p, idx) => (
                  <p
                    key={idx}
                    style={{
                      fontSize: fontSizePx,
                      lineHeight: 1.88,
                      padding: speakingIndex === idx ? "10px 14px" : "2px 0",
                      borderRadius: 12,
                      transition: "all 0.35s ease",
                      background:
                        speakingIndex === idx ? "color-mix(in srgb, var(--accent) 16%, transparent)" : "transparent",
                      borderLeft:
                        speakingIndex === idx ? "3px solid var(--accent)" : "3px solid transparent",
                    }}
                  >
                    {p}
                  </p>
                ))}

                <div
                  style={{
                    marginTop: 22,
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
      )}
    </div>
  );
}
