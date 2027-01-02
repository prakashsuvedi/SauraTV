import { useEffect, useMemo, useRef, useState } from "react";
import Hls from "hls.js";
import * as dashjs from "dashjs";
import {
  Activity,
  AlertTriangle,
  ExternalLink,
  Heart,
  Maximize2,
  Minimize2,
  Moon,
  Radio,
  RefreshCw,
  SkipForward,
  Star,
  Subtitles,
  Volume2,
  VolumeX,
  X,
} from "lucide-react";
import { FlagBadge } from "./FlagBadge";
import { SmartMediaImage } from "./SmartMediaImage";
import type { CatalogItem, UserRating } from "../types";
import { isBackendProxyLikelyAvailable } from "../services/apiClient";
import {
  buildFallbackThumbnail,
  buildProxyPlaybackUrl,
  buildTikTokEmbedUrl,
  buildYouTubeEmbedUrl,
  detectPlaybackEngine,
  extractTikTokVideoId,
  extractYouTubeVideoId,
  formatDurationMs,
} from "../services/streamUtils";

interface UnifiedPlayerProps {
  item: CatalogItem;
  resumePositionMs?: number;
  lowLatencyEnabled: boolean;
  isFavorite: boolean;
  userRating?: UserRating;
  nextEpisode?: CatalogItem | null;
  similarItems?: CatalogItem[];
  onClose: () => void;
  onToggleFavorite: (item: CatalogItem) => void;
  onSaveProgress: (item: CatalogItem, positionMs: number, durationMs: number) => void;
  onPlayItem: (item: CatalogItem) => void;
  onRateItem: (item: CatalogItem, rating: number) => void;
  onReportDeadStream?: (item: CatalogItem) => void;
  onAutoFailover?: (failedItem: CatalogItem, reason: string) => boolean;
  failoverNotice?: string | null;
}

export function UnifiedPlayer({
  item,
  resumePositionMs = 0,
  lowLatencyEnabled,
  isFavorite,
  userRating,
  nextEpisode,
  similarItems = [],
  onClose,
  onToggleFavorite,
  onSaveProgress,
  onPlayItem,
  onRateItem,
  onReportDeadStream,
  onAutoFailover,
  failoverNotice,
}: UnifiedPlayerProps) {
  const videoRef = useRef<HTMLVideoElement | null>(null);
  const stageRef = useRef<HTMLDivElement | null>(null);

  const [useProxy, setUseProxy] = useState(false);
  const triedProxyRef = useRef(false);
  const triedDirectRef = useRef(false);
  const [mirrorIndex, setMirrorIndex] = useState(0);
  const [statusLabel, setStatusLabel] = useState("Connecting stream...");
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [qualityLevels, setQualityLevels] = useState<Array<{ index: number; label: string }>>([]);
  const [selectedLevel, setSelectedLevel] = useState<number>(-1);
  const [muted, setMuted] = useState(false);
  const [isFullscreen, setIsFullscreen] = useState(false);
  const [progressMs, setProgressMs] = useState(resumePositionMs);
  const [durationMs, setDurationMs] = useState(0);
  const [upNextCountdown, setUpNextCountdown] = useState<number | null>(null);
  const [activeQualityText, setActiveQualityText] = useState<string>(item.qualityLabel || "HD");
  const [streamBytesPerSec, setStreamBytesPerSec] = useState<number>(0);
  const [streamBitrateMbps, setStreamBitrateMbps] = useState<number>(0);
  const [subtitleTracks, setSubtitleTracks] = useState<Array<{ index: number; label: string; kind: "hls" | "native" }>>([]);
  const [selectedSubtitle, setSelectedSubtitle] = useState<number>(-1);
  const [sleepMode, setSleepMode] = useState<"off" | "15" | "30" | "60" | "end">("off");
  const [sleepRemainingSec, setSleepRemainingSec] = useState<number | null>(null);
  const [sleepPausedOverlay, setSleepPausedOverlay] = useState(false);

  const hlsInstanceRef = useRef<Hls | null>(null);

  const formatQualityFromHeight = (h: number, fallback?: string): string => {
    if (h >= 2160) return "4K 2160p";
    if (h >= 1440) return "1440p QHD";
    if (h >= 1080) return "1080p FHD";
    if (h >= 720) return "720p HD";
    if (h >= 480) return "480p SD";
    if (h > 0) return `${h}p`;
    return fallback || "HD";
  };

  const formatSpeedDisplay = (bytesPerSec: number, mbps: number): string => {
    if (bytesPerSec > 0) {
      const mbPerSec = bytesPerSec / (1024 * 1024);
      const primary = mbPerSec >= 0.01 ? `${mbPerSec.toFixed(2)} MB/s` : `${Math.max(1, Math.round(bytesPerSec / 1024))} KB/s`;
      const effectiveMbps = mbps > 0 ? mbps : (bytesPerSec * 8) / 1_000_000;
      return `${primary} (${effectiveMbps.toFixed(1)} Mb/s)`;
    }
    return "Measuring MB/s...";
  };

  const mirrorUrls = useMemo(() => {
    const list = [item.streamUrl];
    if (item.backupStreamUrl && item.backupStreamUrl !== item.streamUrl) {
      list.push(item.backupStreamUrl);
    }
    return list;
  }, [item.streamUrl, item.backupStreamUrl]);

  const activeRawUrl = mirrorUrls[mirrorIndex] || item.streamUrl;
  const engine = useMemo(
    () => detectPlaybackEngine(activeRawUrl, item.sourceType),
    [activeRawUrl, item.sourceType]
  );

  // Reset attempt state whenever item changes
  useEffect(() => {
    const preferProxy =
      isBackendProxyLikelyAvailable() && (engine === "hls" || engine === "dash");
    setMirrorIndex(0);
    setUseProxy(preferProxy);
    triedProxyRef.current = preferProxy;
    triedDirectRef.current = !preferProxy;
    setErrorMsg(null);
    setQualityLevels([]);
    setSelectedLevel(-1);
    setUpNextCountdown(null);
    setActiveQualityText(
      engine === "native_audio" ? "Audio Stream" : item.qualityLabel || "HD"
    );
    setStreamBytesPerSec(0);
    setStreamBitrateMbps(0);
    setSubtitleTracks([]);
    setSelectedSubtitle(-1);
    setSleepPausedOverlay(false);
  }, [item.id, item.qualityLabel, engine]);

  useEffect(() => {
    const videoEl = videoRef.current;
    if (engine === "youtube" || engine === "tiktok" || engine === "portal") {
      setStatusLabel("Ready");
      setActiveQualityText(item.qualityLabel || "HD");
      const updateNetSpeed = () => {
        const conn = (navigator as unknown as { connection?: { downlink?: number } }).connection;
        const downlinkMbps = typeof conn?.downlink === "number" && conn.downlink > 0 ? conn.downlink : 0;
        if (downlinkMbps > 0) {
          setStreamBitrateMbps(downlinkMbps);
          setStreamBytesPerSec((downlinkMbps * 1_000_000) / 8);
        }
      };
      updateNetSpeed();
      const conn = (navigator as unknown as {
        connection?: { addEventListener?: (t: string, cb: () => void) => void; removeEventListener?: (t: string, cb: () => void) => void };
      }).connection;
      conn?.addEventListener?.("change", updateNetSpeed);
      const id = window.setInterval(updateNetSpeed, 2500);
      return () => {
        window.clearInterval(id);
        conn?.removeEventListener?.("change", updateNetSpeed);
      };
    }
    if (!videoEl) return;

    let destroyed = false;
    let hls: Hls | null = null;
    let dashPlayer: dashjs.MediaPlayerClass | null = null;

    const targetUrl = useProxy ? buildProxyPlaybackUrl(activeRawUrl, engine) : activeRawUrl;
    setErrorMsg(null);
    setStatusLabel(useProxy ? "Streaming via SauraTV CORS Proxy" : "Direct HTTPS Stream");

    let lastAdvanceAtMs = performance.now();
    let lastKnownTime = videoEl.currentTime || 0;
    let hasPlayedAnyFrame = false;

    const triggerFailover = (reason: string) => {
      if (destroyed) return;
      if (useProxy && !triedDirectRef.current) {
        triedDirectRef.current = true;
        setUseProxy(false);
        return;
      }
      if (!useProxy && isBackendProxyLikelyAvailable() && !triedProxyRef.current) {
        triedProxyRef.current = true;
        setUseProxy(true);
        return;
      }
      if (mirrorIndex + 1 < mirrorUrls.length) {
        const preferProxy =
          isBackendProxyLikelyAvailable() && (engine === "hls" || engine === "dash");
        triedProxyRef.current = preferProxy;
        triedDirectRef.current = !preferProxy;
        setUseProxy(preferProxy);
        setMirrorIndex((idx) => idx + 1);
        setStatusLabel("Switching to backup mirror...");
        return;
      }
      if (onAutoFailover && onAutoFailover(item, reason)) {
        return;
      }
      setErrorMsg(reason);
    };

    const markPlayingProgress = () => {
      hasPlayedAnyFrame = true;
      lastAdvanceAtMs = performance.now();
      lastKnownTime = videoEl.currentTime || 0;
    };
    const onTimeAdvance = () => {
      const t = videoEl.currentTime || 0;
      if (Math.abs(t - lastKnownTime) > 0.05) {
        hasPlayedAnyFrame = true;
        lastKnownTime = t;
        lastAdvanceAtMs = performance.now();
      }
    };
    videoEl.addEventListener("playing", markPlayingProgress);
    videoEl.addEventListener("timeupdate", onTimeAdvance);

    const stallWatchdog = window.setInterval(() => {
      if (destroyed || errorMsg) return;
      if (videoEl.paused && hasPlayedAnyFrame) {
        lastAdvanceAtMs = performance.now();
        return;
      }
      const elapsed = performance.now() - lastAdvanceAtMs;
      const thresholdMs = hasPlayedAnyFrame ? 12_500 : 10_000;
      if (elapsed >= thresholdMs && (videoEl.readyState < 3 || !hasPlayedAnyFrame)) {
        triggerFailover("Stream stalled or took too long to connect.");
      }
    }, 1500);

    let lastDecodedBytes = 0;
    let lastSampleAtMs = performance.now();

    const syncVideoResolution = () => {
      if (destroyed) return;
      if (engine === "native_audio") {
        setActiveQualityText(item.qualityLabel || "Audio Stream");
        return;
      }
      if (videoEl.videoHeight > 0) {
        setActiveQualityText(formatQualityFromHeight(videoEl.videoHeight, item.qualityLabel));
      }
    };
    videoEl.addEventListener("loadedmetadata", syncVideoResolution);
    videoEl.addEventListener("resize", syncVideoResolution);

    if (engine === "hls") {
      if (Hls.isSupported()) {
        hls = new Hls({
          lowLatencyMode: lowLatencyEnabled,
          enableWorker: true,
          backBufferLength: 60,
        });
        hlsInstanceRef.current = hls;
        hls.loadSource(targetUrl);
        hls.attachMedia(videoEl);
        hls.on(Hls.Events.MANIFEST_PARSED, (_evt, data) => {
          if (destroyed) return;
          const levels = data.levels.map((lvl, idx) => ({
            index: idx,
            label: lvl.height ? `${lvl.height}p` : `Tier ${idx + 1}`,
          }));
          setQualityLevels(levels);
          const hlsSubs = (hls?.subtitleTracks || []).map((t, idx) => ({
            index: idx,
            label: t.name || t.lang || `Subtitle ${idx + 1}`,
            kind: "hls" as const,
          }));
          setSubtitleTracks(hlsSubs);
          setStatusLabel("Live Adaptive HLS");
          const firstLvl = data.levels[hls?.currentLevel ?? 0] || data.levels[0];
          if (firstLvl?.height) {
            setActiveQualityText(formatQualityFromHeight(firstLvl.height, item.qualityLabel));
          }
          if (resumePositionMs > 3000 && item.sourceType !== "LIVE_TV") {
            videoEl.currentTime = resumePositionMs / 1000;
          }
          videoEl.play().catch(() => {});
        });
        hls.on(Hls.Events.LEVEL_SWITCHED, (_evt, data) => {
          if (destroyed || !hls) return;
          const lvl = hls.levels[data.level];
          if (lvl) {
            if (lvl.height > 0) {
              setActiveQualityText(formatQualityFromHeight(lvl.height, item.qualityLabel));
            }
            if (lvl.bitrate > 0) {
              setStreamBitrateMbps(lvl.bitrate / 1_000_000);
            }
          }
        });
        hls.on(Hls.Events.FRAG_LOADED, (_evt, data) => {
          if (destroyed) return;
          const stats = data.frag?.stats;
          const loadedBytes = stats?.loaded ?? 0;
          const loadStart = stats?.loading?.start ?? 0;
          const loadEnd = stats?.loading?.end ?? 0;
          const durationSec = Math.max(0.02, (loadEnd - loadStart) / 1000);
          if (loadedBytes > 0) {
            const sampleBps = loadedBytes / durationSec;
            setStreamBytesPerSec((prev) => (prev > 0 ? prev * 0.4 + sampleBps * 0.6 : sampleBps));
            const estMbps =
              hls && hls.bandwidthEstimate > 0
                ? hls.bandwidthEstimate / 1_000_000
                : (sampleBps * 8) / 1_000_000;
            setStreamBitrateMbps(estMbps);
          }
        });
        hls.on(Hls.Events.ERROR, (_evt, data) => {
          if (data.fatal) {
            triggerFailover(`HLS stream unreachable (${data.details})`);
          }
        });
      } else if (videoEl.canPlayType("application/vnd.apple.mpegurl")) {
        videoEl.src = targetUrl;
        videoEl.play().catch(() => {});
      } else {
        triggerFailover("HLS playback is unsupported in this browser.");
      }
    } else if (engine === "dash") {
      dashPlayer = dashjs.MediaPlayer().create();
      dashPlayer.initialize(videoEl, targetUrl, true);
      dashPlayer.on("error", () => {
        triggerFailover("MPEG-DASH stream failed to load.");
      });
      setStatusLabel("MPEG-DASH Adaptive");
    } else {
      videoEl.src = targetUrl;
      videoEl.onloadedmetadata = () => {
        syncVideoResolution();
        const nativeSubs: Array<{ index: number; label: string; kind: "native" }> = [];
        for (let i = 0; i < videoEl.textTracks.length; i += 1) {
          const tt = videoEl.textTracks[i];
          if (tt.kind === "subtitles" || tt.kind === "captions") {
            nativeSubs.push({ index: i, label: tt.label || tt.language || `CC ${i + 1}`, kind: "native" });
          }
        }
        if (nativeSubs.length > 0) setSubtitleTracks(nativeSubs);
        if (resumePositionMs > 3000 && item.sourceType !== "LIVE_TV" && Number.isFinite(videoEl.duration)) {
          videoEl.currentTime = Math.min(resumePositionMs / 1000, Math.max(0, videoEl.duration - 5));
        }
        videoEl.play().catch(() => {});
      };
      videoEl.onerror = () => {
        triggerFailover("Media stream could not be decoded or was blocked.");
      };
      setStatusLabel(engine === "native_audio" ? "Live Audio Stream" : "Direct HD Media");
    }

    const telemetryInterval = window.setInterval(() => {
      if (destroyed) return;
      syncVideoResolution();
      if (hls && hls.bandwidthEstimate > 0) {
        setStreamBytesPerSec((prev) => (prev > 0 ? prev : hls!.bandwidthEstimate / 8));
        setStreamBitrateMbps((prev) => (prev > 0 ? prev : hls!.bandwidthEstimate / 1_000_000));
        return;
      }
      if (dashPlayer) {
        const kbps = dashPlayer.getAverageThroughput("video");
        if (kbps > 0) {
          setStreamBytesPerSec((kbps * 1000) / 8);
          setStreamBitrateMbps(kbps / 1000);
          return;
        }
      }
      const mediaEl = videoEl as HTMLVideoElement & {
        webkitVideoDecodedByteCount?: number;
        webkitAudioDecodedByteCount?: number;
      };
      const totalDecoded =
        (mediaEl.webkitVideoDecodedByteCount || 0) + (mediaEl.webkitAudioDecodedByteCount || 0);
      const nowMs = performance.now();
      const dtSec = Math.max(0.25, (nowMs - lastSampleAtMs) / 1000);
      if (totalDecoded > lastDecodedBytes && lastDecodedBytes > 0) {
        const bps = (totalDecoded - lastDecodedBytes) / dtSec;
        setStreamBytesPerSec((prev) => (prev > 0 ? prev * 0.45 + bps * 0.55 : bps));
        setStreamBitrateMbps((bps * 8) / 1_000_000);
      } else {
        const conn = (navigator as unknown as { connection?: { downlink?: number } }).connection;
        if (typeof conn?.downlink === "number" && conn.downlink > 0) {
          setStreamBitrateMbps((prev) => (prev > 0 ? prev : conn.downlink!));
          setStreamBytesPerSec((prev) => (prev > 0 ? prev : (conn.downlink! * 1_000_000) / 8));
        }
      }
      lastDecodedBytes = totalDecoded;
      lastSampleAtMs = nowMs;
    }, 1000);

    return () => {
      destroyed = true;
      window.clearInterval(telemetryInterval);
      window.clearInterval(stallWatchdog);
      videoEl.removeEventListener("playing", markPlayingProgress);
      videoEl.removeEventListener("timeupdate", onTimeAdvance);
      videoEl.removeEventListener("loadedmetadata", syncVideoResolution);
      videoEl.removeEventListener("resize", syncVideoResolution);
      hlsInstanceRef.current = null;
      if (hls) hls.destroy();
      if (dashPlayer) dashPlayer.reset();
    };
  }, [activeRawUrl, engine, useProxy, mirrorIndex, mirrorUrls.length, lowLatencyEnabled, item.id]);

  // Watch progress heartbeat & Up Next countdown
  useEffect(() => {
    const videoEl = videoRef.current;
    if (!videoEl || engine === "youtube" || engine === "tiktok" || engine === "portal") return;

    const timer = window.setInterval(() => {
      if (!videoEl || videoEl.paused) return;
      const curMs = Math.floor(videoEl.currentTime * 1000);
      const durMs = Number.isFinite(videoEl.duration) ? Math.floor(videoEl.duration * 1000) : 0;
      setProgressMs(curMs);
      setDurationMs(durMs);
      onSaveProgress(item, curMs, durMs);

      if (nextEpisode && durMs > 15000 && durMs - curMs <= 10000) {
        const remaining = Math.max(1, Math.ceil((durMs - curMs) / 1000));
        setUpNextCountdown(remaining);
      }
    }, 2500);

    return () => {
      window.clearInterval(timer);
      if (videoEl) {
        const curMs = Math.floor(videoEl.currentTime * 1000);
        const durMs = Number.isFinite(videoEl.duration) ? Math.floor(videoEl.duration * 1000) : 0;
        if (curMs > 2000) onSaveProgress(item, curMs, durMs);
      }
    };
  }, [item, engine, nextEpisode, onSaveProgress]);

  useEffect(() => {
    if (upNextCountdown === 0 && nextEpisode && sleepMode !== "end") {
      onPlayItem(nextEpisode);
    }
  }, [upNextCountdown, nextEpisode, onPlayItem, sleepMode]);

  // Sleep Timer countdown
  useEffect(() => {
    if (sleepMode === "off" || sleepMode === "end") {
      setSleepRemainingSec(null);
      return;
    }
    const mins = Number.parseInt(sleepMode, 10);
    if (!Number.isFinite(mins) || mins <= 0) return;
    setSleepRemainingSec(mins * 60);
    const id = window.setInterval(() => {
      setSleepRemainingSec((prev) => {
        if (prev === null) return null;
        if (prev <= 1) {
          videoRef.current?.pause();
          setSleepPausedOverlay(true);
          setSleepMode("off");
          return null;
        }
        return prev - 1;
      });
    }, 1000);
    return () => window.clearInterval(id);
  }, [sleepMode]);

  const formatSleepCountdown = (sec: number): string => {
    const m = Math.floor(sec / 60);
    const s = sec % 60;
    return `${m}:${String(s).padStart(2, "0")}`;
  };

  // Keyboard shortcuts
  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      const target = e.target as HTMLElement | null;
      if (target && (target.tagName === "INPUT" || target.tagName === "TEXTAREA")) return;
      const videoEl = videoRef.current;
      if (e.key === "Escape") {
        onClose();
        return;
      }
      if (!videoEl) return;
      if (e.key === " " || e.key.toLowerCase() === "k") {
        e.preventDefault();
        if (videoEl.paused) videoEl.play().catch(() => {});
        else videoEl.pause();
      } else if (e.key.toLowerCase() === "m") {
        videoEl.muted = !videoEl.muted;
        setMuted(videoEl.muted);
      } else if (e.key === "ArrowRight" || e.key.toLowerCase() === "l") {
        videoEl.currentTime += 10;
      } else if (e.key === "ArrowLeft" || e.key.toLowerCase() === "j") {
        videoEl.currentTime = Math.max(0, videoEl.currentTime - 10);
      } else if (e.key.toLowerCase() === "f" && stageRef.current) {
        if (!document.fullscreenElement) {
          stageRef.current.requestFullscreen().catch(() => {});
          setIsFullscreen(true);
        } else {
          document.exitFullscreen().catch(() => {});
          setIsFullscreen(false);
        }
      }
    };
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [onClose]);

  const ytId = engine === "youtube" ? extractYouTubeVideoId(activeRawUrl) : null;
  const ttId = engine === "tiktok" ? extractTikTokVideoId(activeRawUrl) : null;

  return (
    <div className="modal-backdrop" role="dialog" aria-label={`Playing ${item.name}`}>
      <div className="modal-card">
        <div
          style={{
            display: "flex",
            alignItems: "center",
            justifyContent: "space-between",
            marginBottom: 12,
            gap: 12,
          }}
        >
          <div style={{ display: "flex", alignItems: "center", gap: 10, minWidth: 0 }}>
            <span className="badge live">{item.sourceType === "LIVE_TV" ? "LIVE" : item.qualityLabel}</span>
            <h2 style={{ margin: 0, fontSize: 18, overflow: "hidden", textOverflow: "ellipsis", whiteSpace: "nowrap" }}>
              {item.name}
            </h2>
          </div>
          <div style={{ display: "flex", alignItems: "center", gap: 8, flexWrap: "wrap", justifyContent: "flex-end" }}>
            {failoverNotice && (
              <span className="badge quality" title={failoverNotice}>
                {failoverNotice}
              </span>
            )}
            <span style={{ fontSize: 12, color: "var(--text-muted)" }}>{statusLabel}</span>
            <button type="button" className="pill-btn" onClick={onClose} aria-label="Close player">
              <X size={16} /> Close
            </button>
          </div>
        </div>

        <div
          ref={stageRef}
          style={{
            position: "relative",
            aspectRatio: "16 / 9",
            width: "100%",
            background: "#02050d",
            borderRadius: 14,
            overflow: "hidden",
            border: "1px solid var(--border)",
          }}
        >
          {engine === "youtube" && ytId ? (
            <iframe
              title={item.name}
              src={buildYouTubeEmbedUrl(ytId)}
              style={{ width: "100%", height: "100%", border: 0 }}
              allow="autoplay; encrypted-media; picture-in-picture; fullscreen"
              referrerPolicy="strict-origin-when-cross-origin"
              allowFullScreen
            />
          ) : engine === "tiktok" && ttId ? (
            <iframe
              title={item.name}
              src={buildTikTokEmbedUrl(ttId)}
              style={{ width: "100%", height: "100%", border: 0 }}
              referrerPolicy="strict-origin-when-cross-origin"
              allow="autoplay; encrypted-media"
              allowFullScreen
            />
          ) : engine === "portal" ? (
            <div
              style={{
                height: "100%",
                display: "flex",
                flexDirection: "column",
                alignItems: "center",
                justifyContent: "center",
                gap: 14,
                padding: 24,
                textAlign: "center",
              }}
            >
              <ExternalLink size={44} color="#05CBFD" />
              <h3 style={{ margin: 0 }}>Official Partner Broadcast Portal</h3>
              <p style={{ margin: 0, maxWidth: 460, color: "var(--text-muted)" }}>
                {item.name} streams directly through its official rights-holder portal.
              </p>
              <a
                href={item.streamUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="pill-btn primary"
                style={{ textDecoration: "none" }}
              >
                Open {item.creatorHandle} <ExternalLink size={15} />
              </a>
            </div>
          ) : (
            <>
              <video
                ref={videoRef}
                controls
                playsInline
                poster={item.logoUrl || buildFallbackThumbnail(item.name, item.category)}
                style={{ width: "100%", height: "100%", objectFit: "contain" }}
                onEnded={() => {
                  if (sleepMode === "end") {
                    setSleepPausedOverlay(true);
                    setSleepMode("off");
                    return;
                  }
                  if (nextEpisode) onPlayItem(nextEpisode);
                }}
              />
              {engine === "native_audio" && (
                <div
                  style={{
                    position: "absolute",
                    inset: 0,
                    pointerEvents: "none",
                    display: "flex",
                    flexDirection: "column",
                    alignItems: "center",
                    justifyContent: "center",
                    gap: 10,
                    background: "radial-gradient(circle, rgba(1,93,237,0.32), rgba(5,9,20,0.86))",
                  }}
                >
                  <Radio size={52} color="#05CBFD" />
                  <div style={{ fontWeight: 700, fontSize: 18 }}>{item.name}</div>
                  <div style={{ color: "var(--text-muted)", fontSize: 13 }}>{item.description}</div>
                </div>
              )}
            </>
          )}

          {errorMsg && (
            <div
              style={{
                position: "absolute",
                inset: 0,
                background: "rgba(5,9,20,0.92)",
                display: "flex",
                flexDirection: "column",
                alignItems: "center",
                justifyContent: "center",
                gap: 12,
                padding: 20,
                textAlign: "center",
              }}
            >
              <AlertTriangle size={38} color="#F5B731" />
              <div style={{ fontWeight: 700 }}>{errorMsg}</div>
              <div style={{ display: "flex", gap: 10, flexWrap: "wrap", justifyContent: "center" }}>
                <button
                  type="button"
                  className="pill-btn primary"
                  onClick={() => {
                    setErrorMsg(null);
                    setUseProxy((p) => !p);
                  }}
                >
                  <RefreshCw size={14} /> Toggle Proxy / Retry
                </button>
                {mirrorUrls.length > 1 && (
                  <button
                    type="button"
                    className="pill-btn"
                    onClick={() => {
                      setErrorMsg(null);
                      setMirrorIndex((i) => (i + 1) % mirrorUrls.length);
                    }}
                  >
                    Switch Mirror
                  </button>
                )}
                {onReportDeadStream && (
                  <button
                    type="button"
                    className="pill-btn"
                    onClick={() => onReportDeadStream(item)}
                  >
                    <SkipForward size={14} /> Report Dead &amp; Next Working
                  </button>
                )}
                <a
                  href={`https://www.youtube.com/results?search_query=${encodeURIComponent(`${item.name} live`)}`}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="pill-btn"
                  style={{ textDecoration: "none" }}
                >
                  <ExternalLink size={14} /> Search Official Live
                </a>
              </div>
            </div>
          )}
          {sleepPausedOverlay && (
            <div
              style={{
                position: "absolute",
                inset: 0,
                zIndex: 12,
                background: "rgba(4, 8, 20, 0.9)",
                display: "flex",
                flexDirection: "column",
                alignItems: "center",
                justifyContent: "center",
                gap: 12,
                padding: 20,
                textAlign: "center",
              }}
            >
              <Moon size={40} color="#38BDF8" />
              <div style={{ fontWeight: 700, fontSize: 18 }}>Sleep Timer Finished</div>
              <p style={{ margin: 0, color: "var(--text-muted)", fontSize: 13 }}>
                Playback paused gently so you can rest.
              </p>
              <div style={{ display: "flex", gap: 8 }}>
                <button
                  type="button"
                  className="pill-btn primary"
                  onClick={() => {
                    setSleepPausedOverlay(false);
                    videoRef.current?.play().catch(() => {});
                  }}
                >
                  Resume Playback
                </button>
                <button type="button" className="pill-btn" onClick={onClose}>
                  Close Player
                </button>
              </div>
            </div>
          )}
          {/* Persistent Lower-Left Quality & Running MB/s HUD (All Streams incl. Fullscreen) */}
          <div
            data-testid="player-lower-telemetry-hud"
            style={{
              position: "absolute",
              left: 10,
              bottom: engine === "youtube" || engine === "tiktok" ? 48 : 54,
              zIndex: 8,
              pointerEvents: "none",
              display: "inline-flex",
              alignItems: "center",
              gap: 8,
              padding: "4px 10px",
              borderRadius: 999,
              background: "rgba(4, 8, 20, 0.78)",
              backdropFilter: "blur(8px)",
              border: "1px solid rgba(5, 203, 253, 0.38)",
              color: "#F8FAFC",
              fontSize: 11.5,
              fontWeight: 700,
              fontVariantNumeric: "tabular-nums",
              maxWidth: "calc(100% - 20px)",
            }}
          >
            <span
              style={{
                width: 7,
                height: 7,
                borderRadius: "50%",
                background: streamBytesPerSec > 0 ? "#22C58B" : "#F5B731",
                flexShrink: 0,
              }}
            />
            <span style={{ color: "#38BDF8", fontWeight: 800 }}>{activeQualityText}</span>
            <span style={{ opacity: 0.45 }}>•</span>
            <span>{formatSpeedDisplay(streamBytesPerSec, streamBitrateMbps)}</span>
          </div>
        </div>

        {/* Lower Telemetry Bar directly beneath the video player (visible on ALL streams) */}
        <div
          style={{
            marginTop: 10,
            padding: "7px 12px",
            borderRadius: 10,
            background: "var(--surface)",
            border: "1px solid var(--border)",
            display: "flex",
            alignItems: "center",
            justifyContent: "space-between",
            flexWrap: "wrap",
            gap: 10,
            fontSize: 12.5,
            fontVariantNumeric: "tabular-nums",
          }}
        >
          <div style={{ display: "flex", alignItems: "center", gap: 8, flexWrap: "wrap" }}>
            <Activity size={14} color="var(--accent)" />
            <span style={{ color: "var(--text-muted)", fontWeight: 600 }}>Quality:</span>
            <span className="badge quality">{activeQualityText}</span>
            <span style={{ color: "var(--border-strong)" }}>|</span>
            <span style={{ color: "var(--text-muted)", fontWeight: 600 }}>Speed:</span>
            <strong style={{ color: streamBytesPerSec > 0 ? "#22C58B" : "var(--text)" }}>
              {formatSpeedDisplay(streamBytesPerSec, streamBitrateMbps)}
            </strong>
          </div>
          <span style={{ fontSize: 11.5, color: "var(--text-muted)" }}>
            {statusLabel} &bull; {engine.toUpperCase()}
          </span>
        </div>

        {/* YouTube Region-Block / Embed-Restriction Escape Helper */}
        {engine === "youtube" && ytId && (
          <div className="yt-region-bar">
            <span style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
              {item.sourceType === "LIVE_TV"
                ? "Official YouTube Live broadcast — direct HLS is geo-blocked/403."
                : "Video says unavailable or blocked in your region?"}
            </span>
            <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
              {item.lyngsatPageUrl && item.lyngsatPageUrl.startsWith("https://") && (
                <a
                  href={item.lyngsatPageUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="pill-btn compact primary"
                  style={{ textDecoration: "none" }}
                >
                  <ExternalLink size={12} /> Official Portal
                </a>
              )}
              <a
                href={`https://www.youtube.com/watch?v=${encodeURIComponent(ytId)}`}
                target="_blank"
                rel="noopener noreferrer"
                className="pill-btn compact"
                style={{ textDecoration: "none" }}
              >
                <ExternalLink size={12} /> Open on YouTube
              </a>
              {similarItems.length > 0 && (
                <button
                  type="button"
                  className="pill-btn compact primary"
                  onClick={() => onPlayItem(similarItems[0])}
                >
                  <SkipForward size={12} /> Play Similar
                </button>
              )}
              {onReportDeadStream && (
                <button
                  type="button"
                  className="pill-btn compact"
                  onClick={() => onReportDeadStream(item)}
                >
                  Hide / Report Blocked
                </button>
              )}
            </div>
          </div>
        )}

        {/* Player Controls Bar */}
        <div
          style={{
            display: "flex",
            flexWrap: "wrap",
            alignItems: "center",
            justifyContent: "space-between",
            gap: 10,
            marginTop: 12,
          }}
        >
          <div style={{ display: "flex", alignItems: "center", gap: 8, flexWrap: "wrap" }}>
            <button
              type="button"
              className="pill-btn"
              onClick={() => onToggleFavorite(item)}
            >
              <Heart size={15} fill={isFavorite ? "#FF3355" : "none"} color={isFavorite ? "#FF3355" : "currentColor"} />
              {isFavorite ? "In Favorites" : "Favorite"}
            </button>

            <button
              type="button"
              className="pill-btn"
              onClick={() => {
                if (videoRef.current) {
                  videoRef.current.muted = !videoRef.current.muted;
                  setMuted(videoRef.current.muted);
                }
              }}
            >
              {muted ? <VolumeX size={15} /> : <Volume2 size={15} />}
              {muted ? "Unmute" : "Mute"}
            </button>

            {qualityLevels.length > 0 && (
              <select
                aria-label="Stream Quality"
                value={selectedLevel}
                onChange={(e) => {
                  const lvl = Number.parseInt(e.target.value, 10);
                  setSelectedLevel(lvl);
                  if (hlsInstanceRef.current) {
                    hlsInstanceRef.current.currentLevel = lvl;
                  }
                }}
                className="pill-btn"
              >
                <option value={-1}>Auto Quality</option>
                {qualityLevels.map((q) => (
                  <option key={q.index} value={q.index}>
                    {q.label}
                  </option>
                ))}
              </select>
            )}

            {subtitleTracks.length > 0 && (
              <label style={{ display: "inline-flex", alignItems: "center", gap: 4 }}>
                <Subtitles size={14} color="var(--text-muted)" />
                <select
                  aria-label="Subtitles and captions"
                  value={selectedSubtitle}
                  onChange={(e) => {
                    const idx = Number.parseInt(e.target.value, 10);
                    setSelectedSubtitle(idx);
                    if (hlsInstanceRef.current) {
                      hlsInstanceRef.current.subtitleTrack = idx;
                    }
                    const vid = videoRef.current;
                    if (vid) {
                      for (let i = 0; i < vid.textTracks.length; i += 1) {
                        vid.textTracks[i].mode = i === idx ? "showing" : "disabled";
                      }
                    }
                  }}
                  className="pill-btn"
                >
                  <option value={-1}>Captions Off</option>
                  {subtitleTracks.map((t) => (
                    <option key={t.index} value={t.index}>
                      {t.label}
                    </option>
                  ))}
                </select>
              </label>
            )}

            <label style={{ display: "inline-flex", alignItems: "center", gap: 4 }}>
              <Moon size={14} color={sleepMode !== "off" ? "#38BDF8" : "var(--text-muted)"} />
              <select
                aria-label="Sleep Timer"
                value={sleepMode}
                onChange={(e) => {
                  const v = e.target.value as "off" | "15" | "30" | "60" | "end";
                  setSleepMode(v);
                  setSleepPausedOverlay(false);
                }}
                className="pill-btn"
              >
                <option value="off">Sleep Off</option>
                <option value="15">{sleepMode === "15" && sleepRemainingSec !== null ? `15m (${formatSleepCountdown(sleepRemainingSec)})` : "Sleep 15m"}</option>
                <option value="30">{sleepMode === "30" && sleepRemainingSec !== null ? `30m (${formatSleepCountdown(sleepRemainingSec)})` : "Sleep 30m"}</option>
                <option value="60">{sleepMode === "60" && sleepRemainingSec !== null ? `60m (${formatSleepCountdown(sleepRemainingSec)})` : "Sleep 60m"}</option>
                <option value="end">End of Episode</option>
              </select>
            </label>

            {mirrorUrls.length > 1 && (
              <button
                type="button"
                className="pill-btn"
                data-testid="switch-backup-feed-btn"
                onClick={() => {
                  setErrorMsg(null);
                  setMirrorIndex((i) => (i + 1) % mirrorUrls.length);
                  setStatusLabel(mirrorIndex === 0 ? "Switched to Backup Mirror" : "Switched to Primary Feed");
                }}
              >
                <RefreshCw size={14} /> {mirrorIndex === 0 ? "Backup Feed" : "Primary Feed"}
              </button>
            )}

            <button
              type="button"
              className="pill-btn"
              onClick={() => {
                if (!stageRef.current) return;
                if (!document.fullscreenElement) {
                  stageRef.current.requestFullscreen().catch(() => {});
                  setIsFullscreen(true);
                } else {
                  document.exitFullscreen().catch(() => {});
                  setIsFullscreen(false);
                }
              }}
            >
              {isFullscreen ? <Minimize2 size={15} /> : <Maximize2 size={15} />}
              Fullscreen
            </button>

            {durationMs > 0 && (
              <span className="tabular-nums" style={{ fontSize: 12, color: "var(--text-muted)" }}>
                {formatDurationMs(progressMs)} / {formatDurationMs(durationMs)}
              </span>
            )}
          </div>

          {/* 1-5 Star User Rating */}
          <div style={{ display: "flex", alignItems: "center", gap: 4 }}>
            <span style={{ fontSize: 12, color: "var(--text-muted)", marginRight: 4 }}>Rate:</span>
            {[1, 2, 3, 4, 5].map((star) => (
              <button
                key={star}
                type="button"
                aria-label={`Rate ${star} stars`}
                onClick={() => onRateItem(item, star)}
                style={{
                  background: "transparent",
                  border: "none",
                  cursor: "pointer",
                  padding: 4,
                  color: (userRating?.rating ?? 0) >= star ? "#F5B731" : "var(--text-muted)",
                }}
              >
                <Star size={16} fill={(userRating?.rating ?? 0) >= star ? "#F5B731" : "none"} />
              </button>
            ))}
          </div>
        </div>

        {/* Up Next Series Banner */}
        {nextEpisode && (
          <div
            style={{
              marginTop: 14,
              padding: 12,
              borderRadius: 12,
              background: "var(--surface)",
              border: "1px solid var(--border)",
              display: "flex",
              alignItems: "center",
              justifyContent: "space-between",
              gap: 12,
            }}
          >
            <div>
              <div style={{ fontSize: 12, color: "var(--accent)" }}>
                {upNextCountdown ? `Up Next in ${upNextCountdown}s` : "Next Episode"}
              </div>
              <div style={{ fontWeight: 700 }}>{nextEpisode.name}</div>
            </div>
            <button type="button" className="pill-btn primary" onClick={() => onPlayItem(nextEpisode)}>
              Play Next <SkipForward size={14} />
            </button>
          </div>
        )}

        {/* Synopsis & Similar Picks */}
        <p style={{ color: "var(--text-muted)", fontSize: 14, marginTop: 14, marginBottom: 8, display: "flex", alignItems: "center", flexWrap: "wrap", gap: 6 }}>
          <FlagBadge code={item.countryCode} countryName={item.countryName} showLabel size={14} />
          <span>
            • {item.language} • {item.genresCsv} — {item.description || item.probeSummary}
          </span>
        </p>

        {similarItems.length > 0 && (
          <div style={{ marginTop: 14 }}>
            <h4 style={{ margin: "0 0 8px", fontSize: 14 }}>More Like This</h4>
            <div className="rail-scroll">
              {similarItems.slice(0, 8).map((sim) => (
                <div
                  key={sim.id}
                  className="media-card"
                  onClick={() => onPlayItem(sim)}
                  role="button"
                  tabIndex={0}
                  onKeyDown={(e) => {
                    if (e.key === "Enter") onPlayItem(sim);
                  }}
                >
                  <div className="thumb-wrap ratio-wide">
                    <SmartMediaImage
                      src={sim.posterUrl || sim.logoUrl}
                      alt={sim.name}
                      category={sim.category}
                      aspectClass="WIDESCREEN_16_9"
                    />
                  </div>
                  <div className="card-body">
                    <div className="card-title">{sim.name}</div>
                    <div className="card-meta">
                      {sim.language} • {sim.category}
                    </div>
                  </div>
                </div>
              ))}
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
