function resolveTargetUrl(candidate: string, baseUrl: string): string {
  return new URL(candidate.trim(), baseUrl).toString();
}

function isLikelyPlaylistUrl(resolvedUrl: string): boolean {
  const lower = resolvedUrl.toLowerCase();
  return lower.includes(".m3u8") || lower.includes("/manifest") || lower.includes("playlist.m3u");
}

export function buildProxyManifestPath(targetUrl: string): string {
  return `/api/proxy/manifest?url=${encodeURIComponent(targetUrl)}`;
}

export function buildProxyStreamPath(targetUrl: string): string {
  return `/api/proxy/stream?url=${encodeURIComponent(targetUrl)}`;
}

/**
 * Rewrites HLS master & media playlists (.m3u8) so nested playlists flow back
 * through /api/proxy/manifest and segments/keys/subtitles flow through /api/proxy/stream.
 */
export function rewriteHlsManifest(manifestText: string, baseUrl: string): string {
  const lines = manifestText.split(/\r?\n/);
  const output: string[] = [];

  for (let i = 0; i < lines.length; i += 1) {
    const line = lines[i];
    const trimmed = line.trim();

    if (!trimmed) {
      output.push(line);
      continue;
    }

    if (trimmed.startsWith("#")) {
      // Rewrite URI="..." attributes inside tags like #EXT-X-KEY, #EXT-X-MAP, #EXT-X-MEDIA
      const rewrittenTag = line.replace(/URI="([^"]+)"/gi, (_full, rawUri: string) => {
        try {
          const resolved = resolveTargetUrl(rawUri, baseUrl);
          const proxied = isLikelyPlaylistUrl(resolved)
            ? buildProxyManifestPath(resolved)
            : buildProxyStreamPath(resolved);
          return `URI="${proxied}"`;
        } catch {
          return `URI="${rawUri}"`;
        }
      });
      output.push(rewrittenTag);
      continue;
    }

    // Non-comment URI line (variant playlist or media segment)
    try {
      const resolved = resolveTargetUrl(trimmed, baseUrl);
      const prevLine = i > 0 ? lines[i - 1].trim() : "";
      const isVariantPlaylist =
        prevLine.startsWith("#EXT-X-STREAM-INF") || isLikelyPlaylistUrl(resolved);
      output.push(
        isVariantPlaylist
          ? buildProxyManifestPath(resolved)
          : buildProxyStreamPath(resolved)
      );
    } catch {
      output.push(line);
    }
  }

  return output.join("\n");
}

/**
 * Rewrites MPEG-DASH MPD <BaseURL> elements to route segment fetches cleanly
 * through the backend range/stream proxy without CORS blocks.
 */
export function rewriteDashManifest(mpdText: string, baseUrl: string): string {
  const hasBaseUrl = /<BaseURL[^>]*>[\s\S]*?<\/BaseURL>/i.test(mpdText);
  if (hasBaseUrl) {
    return mpdText.replace(
      /(<BaseURL[^>]*>)([^<]+)(<\/BaseURL>)/gi,
      (_full, open: string, inner: string, close: string) => {
        try {
          const resolved = resolveTargetUrl(inner, baseUrl);
          return `${open}${buildProxyStreamPath(resolved)}${close}`;
        } catch {
          return `${open}${inner}${close}`;
        }
      }
    );
  }

  // If no explicit BaseURL is present, inject a root BaseURL pointing to the base directory
  const baseDir = new URL(".", baseUrl).toString();
  return mpdText.replace(
    /(<MPD\b[^>]*>)/i,
    `$1\n  <BaseURL>${buildProxyStreamPath(baseDir)}</BaseURL>`
  );
}
