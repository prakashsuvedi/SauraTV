import type { ContentSourceType } from "../types";
import { apiUrl } from "./apiClient";

export type PlaybackEngineKind =
  | "hls"
  | "dash"
  | "native_video"
  | "native_audio"
  | "youtube"
  | "tiktok"
  | "portal";

const YT_REGEX =
  /(?:youtube\.com\/(?:watch\?(?:.*&)?v=|embed\/|v\/|live\/|shorts\/)|youtu\.be\/)([A-Za-z0-9_-]{11})/i;
const TIKTOK_REGEX = /tiktok\.com\/@[^/]+\/video\/(\d+)/i;

export function extractYouTubeVideoId(rawUrl: string): string | null {
  const trimmed = rawUrl.trim();
  const match = YT_REGEX.exec(trimmed);
  if (match?.[1]) return match[1];
  try {
    const parsed = new URL(trimmed);
    const v = parsed.searchParams.get("v");
    return v && v.length === 11 ? v : null;
  } catch {
    return null;
  }
}

export function buildYouTubeEmbedUrl(videoId: string): string {
  return `https://www.youtube-nocookie.com/embed/${videoId}?autoplay=1&playsinline=1&rel=0&modestbranding=1&enablejsapi=1`;
}

export function extractTikTokVideoId(rawUrl: string): string | null {
  return TIKTOK_REGEX.exec(rawUrl.trim())?.[1] ?? null;
}

export function buildTikTokEmbedUrl(videoId: string): string {
  return `https://www.tiktok.com/embed/v2/${videoId}`;
}

export function isLivePortalUrl(rawUrl: string): boolean {
  const lower = rawUrl.trim().toLowerCase();
  return (
    lower.includes("icc.tv") ||
    lower.includes("plus.fifa.com") ||
    lower.includes("fifa.com/fifaplus") ||
    lower.includes("olympics.com/en/live")
  );
}

export function isAudioStreamUrl(rawUrl: string): boolean {
  const lower = rawUrl.trim().toLowerCase().split("?")[0];
  return (
    lower.endsWith(".mp3") ||
    lower.endsWith(".aac") ||
    lower.endsWith(".aacp") ||
    lower.endsWith(".m4a") ||
    lower.endsWith(".ogg") ||
    lower.endsWith(".opus") ||
    lower.endsWith(".flac") ||
    lower.includes("icecast") ||
    lower.includes("shoutcast") ||
    lower.includes("streamtheworld") ||
    lower.includes("zeno.fm") ||
    lower.includes("bbcmedia")
  );
}

export function detectPlaybackEngine(
  rawUrl: string,
  sourceType: ContentSourceType
): PlaybackEngineKind {
  const lower = rawUrl.trim().toLowerCase();
  if (isLivePortalUrl(lower)) return "portal";
  if (lower.includes(".mpd") || lower.includes("/dash/")) return "dash";
  if (lower.includes(".m3u8")) return "hls";
  if (extractYouTubeVideoId(rawUrl) || sourceType === "YOUTUBE") return "youtube";
  if (extractTikTokVideoId(rawUrl) || sourceType === "TIKTOK") return "tiktok";
  if (sourceType === "RADIO_FM" || sourceType === "PODCAST" || isAudioStreamUrl(lower)) {
    return "native_audio";
  }
  return "native_video";
}

export function buildProxyPlaybackUrl(rawUrl: string, engine: PlaybackEngineKind): string {
  if (engine === "hls" || engine === "dash") {
    return apiUrl(`/api/proxy/manifest?url=${encodeURIComponent(rawUrl)}`);
  }
  return apiUrl(`/api/proxy/stream?url=${encodeURIComponent(rawUrl)}`);
}

export function formatDurationMs(rawMs: number): string {
  const totalSeconds = Math.max(0, Math.floor(rawMs / 1000));
  const hours = Math.floor(totalSeconds / 3600);
  const minutes = Math.floor((totalSeconds % 3600) / 60);
  const seconds = totalSeconds % 60;
  if (hours > 0) {
    return `${hours}:${String(minutes).padStart(2, "0")}:${String(seconds).padStart(2, "0")}`;
  }
  return `${minutes}:${String(seconds).padStart(2, "0")}`;
}

export type MediaAspectClass =
  | "POSTER_2_3"
  | "WIDESCREEN_16_9"
  | "SQUARE_1_1"
  | "VERTICAL_9_16";

export function resolveMediaAspectClass(sourceType: ContentSourceType): MediaAspectClass {
  switch (sourceType) {
    case "VOD":
      return "POSTER_2_3";
    case "TIKTOK":
      return "VERTICAL_9_16";
    case "RADIO_FM":
    case "PODCAST":
      return "SQUARE_1_1";
    case "LIVE_TV":
    case "YOUTUBE":
    default:
      return "WIDESCREEN_16_9";
  }
}

export function normalizeArtworkUrl(
  rawUrl: string | undefined | null,
  aspectClass: MediaAspectClass = "WIDESCREEN_16_9"
): string {
  const trimmed = String(rawUrl || "").trim();
  if (!trimmed) return "";
  if (trimmed.toLowerCase().includes("lyngsat.com/logo/")) return "";

  const safeHttps =
    trimmed.startsWith("http://") &&
    /tmdb\.org|archive\.org|imgur\.com|ibb\.co|ytimg\.com|youtube\.com/i.test(trimmed)
      ? `https://${trimmed.slice(7)}`
      : trimmed;

  if (/image\.tmdb\.org\/t\/p\//i.test(safeHttps)) {
    const targetTier = aspectClass === "WIDESCREEN_16_9" ? "/t/p/w1280/" : "/t/p/w500/";
    return safeHttps.replace(/\/t\/p\/(?:w\d+|original)\//i, targetTier);
  }

  if (/(?:img\.youtube\.com|i\.ytimg\.com)\/vi\//i.test(safeHttps)) {
    return safeHttps
      .replace(/\/default\.jpg$/i, "/hqdefault.jpg")
      .replace(/\/mqdefault\.jpg$/i, "/hqdefault.jpg");
  }

  return safeHttps;
}

export function buildFallbackThumbnail(
  itemName: string,
  category: string,
  aspectClass: MediaAspectClass = "WIDESCREEN_16_9"
): string {
  const initials = itemName
    .split(/\s+/)
    .slice(0, 2)
    .map((w) => w[0]?.toUpperCase() || "")
    .join("");
  const label = initials || "STV";
  const dims =
    aspectClass === "POSTER_2_3"
      ? { w: 500, h: 750, cyTitle: 360, cySub: 420 }
      : aspectClass === "SQUARE_1_1"
      ? { w: 480, h: 480, cyTitle: 235, cySub: 285 }
      : aspectClass === "VERTICAL_9_16"
      ? { w: 540, h: 960, cyTitle: 470, cySub: 530 }
      : { w: 640, h: 360, cyTitle: 175, cySub: 222 };
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" width="${dims.w}" height="${dims.h}" viewBox="0 0 ${dims.w} ${dims.h}"><defs><linearGradient id="g" x1="0" y1="0" x2="1" y2="1"><stop offset="0%" stop-color="#050914"/><stop offset="55%" stop-color="#015DED"/><stop offset="100%" stop-color="#05CBFD"/></linearGradient></defs><rect width="${dims.w}" height="${dims.h}" fill="url(#g)"/><text x="${dims.w / 2}" y="${dims.cyTitle}" text-anchor="middle" fill="#ffffff" font-family="Plus Jakarta Sans,sans-serif" font-size="60" font-weight="800">${label}</text><text x="${dims.w / 2}" y="${dims.cySub}" text-anchor="middle" fill="#dbeafe" font-family="Inter,sans-serif" font-size="20" font-weight="600">${category.slice(0, 24)}</text></svg>`;
  return `data:image/svg+xml;charset=utf-8,${encodeURIComponent(svg)}`;
}
