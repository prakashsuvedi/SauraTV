export interface OfflineAudioEntry {
  episodeId: string;
  showId: string;
  showTitle: string;
  title: string;
  author: string;
  artworkUrl: string;
  language: string;
  genre: string;
  durationLabel: string;
  audioUrl: string;
  bytes: number;
  downloadedAtMs: number;
}

const OFFLINE_AUDIO_CACHE_NAME = "sauratv-offline-audio-v1";
const OFFLINE_AUDIO_META_KEY = "sauratv_offline_audio_meta_v1";

export function isOfflineAudioSupported(): boolean {
  return typeof window !== "undefined" && "caches" in window;
}

export function loadOfflineAudioIndex(): Record<string, OfflineAudioEntry> {
  if (typeof window === "undefined") return {};
  try {
    const raw = window.localStorage.getItem(OFFLINE_AUDIO_META_KEY);
    if (!raw) return {};
    const parsed = JSON.parse(raw);
    return parsed && typeof parsed === "object" ? (parsed as Record<string, OfflineAudioEntry>) : {};
  } catch {
    return {};
  }
}

function saveOfflineAudioIndex(index: Record<string, OfflineAudioEntry>): void {
  if (typeof window === "undefined") return;
  try {
    window.localStorage.setItem(OFFLINE_AUDIO_META_KEY, JSON.stringify(index));
  } catch {
    // ignore storage quota edge cases cleanly
  }
}

export function formatOfflineBytes(bytes: number): string {
  if (!Number.isFinite(bytes) || bytes <= 0) return "Saved";
  const mb = bytes / (1024 * 1024);
  if (mb >= 1) return `${mb.toFixed(1)} MB`;
  const kb = Math.max(1, Math.round(bytes / 1024));
  return `${kb} KB`;
}

export async function downloadAudioOffline(
  entry: Omit<OfflineAudioEntry, "bytes" | "downloadedAtMs">,
  proxyUrlBuilder?: (rawUrl: string) => string | null,
  onProgress?: (pct: number) => void
): Promise<OfflineAudioEntry> {
  if (!isOfflineAudioSupported()) {
    throw new Error("Offline audio cache is not supported in this browser.");
  }
  const cache = await window.caches.open(OFFLINE_AUDIO_CACHE_NAME);

  const fetchCandidate = async (url: string): Promise<Response> => {
    const res = await fetch(url, { mode: "cors" });
    if (!res.ok) throw new Error(`HTTP ${res.status}`);
    return res;
  };

  let res: Response;
  try {
    res = await fetchCandidate(entry.audioUrl);
  } catch (directErr) {
    const fallbackUrl = proxyUrlBuilder?.(entry.audioUrl) || null;
    if (!fallbackUrl) throw directErr;
    res = await fetchCandidate(fallbackUrl);
  }

  const totalBytesHeader = Number(res.headers.get("content-length") || "0");
  let blob: Blob;
  if (res.body && typeof res.body.getReader === "function") {
    const reader = res.body.getReader();
    const chunks: Uint8Array[] = [];
    let received = 0;
    while (true) {
      const { done, value } = await reader.read();
      if (done) break;
      if (value) {
        chunks.push(value);
        received += value.byteLength;
        if (totalBytesHeader > 0 && onProgress) {
          onProgress(Math.min(99, Math.round((received / totalBytesHeader) * 100)));
        }
      }
    }
    const contentType = res.headers.get("content-type") || "audio/mpeg";
    blob = new Blob(chunks as unknown as BlobPart[], { type: contentType });
  } else {
    blob = await res.blob();
  }

  const finalBytes = blob.size || totalBytesHeader || 0;
  const cachedResponse = new Response(blob, {
    status: 200,
    statusText: "OK",
    headers: {
      "Content-Type": blob.type || "audio/mpeg",
      "Content-Length": String(finalBytes),
    },
  });
  await cache.put(entry.audioUrl, cachedResponse);
  onProgress?.(100);

  const completeEntry: OfflineAudioEntry = {
    ...entry,
    bytes: finalBytes,
    downloadedAtMs: Date.now(),
  };
  const nextIndex = {
    ...loadOfflineAudioIndex(),
    [entry.episodeId]: completeEntry,
  };
  saveOfflineAudioIndex(nextIndex);
  return completeEntry;
}

export async function deleteOfflineAudio(
  episodeId: string,
  audioUrl?: string
): Promise<Record<string, OfflineAudioEntry>> {
  const cur = loadOfflineAudioIndex();
  const targetUrl = audioUrl || cur[episodeId]?.audioUrl;
  if (isOfflineAudioSupported() && targetUrl) {
    try {
      const cache = await window.caches.open(OFFLINE_AUDIO_CACHE_NAME);
      await cache.delete(targetUrl);
    } catch {
      // ignore cache cleanup error
    }
  }
  const next = { ...cur };
  delete next[episodeId];
  saveOfflineAudioIndex(next);
  return next;
}

export async function resolveOfflineAudioObjectUrl(audioUrl: string): Promise<string | null> {
  if (!isOfflineAudioSupported() || !audioUrl) return null;
  try {
    const cache = await window.caches.open(OFFLINE_AUDIO_CACHE_NAME);
    const match = await cache.match(audioUrl);
    if (!match) return null;
    const blob = await match.blob();
    if (!blob || blob.size <= 0) return null;
    return URL.createObjectURL(blob);
  } catch {
    return null;
  }
}
