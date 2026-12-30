import { useEffect, useMemo, useState, type CSSProperties } from "react";
import {
  buildFallbackThumbnail,
  normalizeArtworkUrl,
  type MediaAspectClass,
} from "../services/streamUtils";

interface SmartMediaImageProps {
  src?: string | null;
  alt: string;
  category?: string;
  aspectClass?: MediaAspectClass;
  className?: string;
  style?: CSSProperties;
  loading?: "lazy" | "eager";
}

const KNOWN_BAD_IMAGE_PATTERNS = [
  /lyngsat\.com\/logo\//i,
  /images\.icc-cricket\.com/i,
  /6-4K00Hb1x0/i,
  /archive\.org\/services\/img\/Charade_1963_restored/i,
];

function isKnownBadUrl(url: string): boolean {
  return KNOWN_BAD_IMAGE_PATTERNS.some((re) => re.test(url));
}

function isLikelyDeadPlaceholder(img: HTMLImageElement, currentSrc: string): boolean {
  const w = img.naturalWidth;
  const h = img.naturalHeight;
  if (w < 24 || h < 24) return true;
  // YouTube returns a 120x90 grey "..." placeholder image with HTTP 200 when a video/thumb is missing.
  if (/(?:ytimg\.com|youtube\.com)/i.test(currentSrc) && w <= 120 && h <= 90) {
    return true;
  }
  return false;
}

export function SmartMediaImage({
  src,
  alt,
  category = "SauraTV",
  aspectClass = "WIDESCREEN_16_9",
  className,
  style,
  loading = "lazy",
}: SmartMediaImageProps) {
  const fallback = useMemo(
    () => buildFallbackThumbnail(alt, category, aspectClass),
    [alt, category, aspectClass]
  );

  const normalized = useMemo(() => {
    const clean = normalizeArtworkUrl(src, aspectClass);
    if (!clean || isKnownBadUrl(clean)) return "";
    return clean;
  }, [src, aspectClass]);

  const [useFallback, setUseFallback] = useState(!normalized);

  useEffect(() => {
    setUseFallback(!normalized);
  }, [normalized]);

  const effectiveSrc = useFallback || !normalized ? fallback : normalized;

  return (
    <img
      src={effectiveSrc}
      alt={alt}
      className={className}
      style={style}
      loading={loading}
      referrerPolicy="no-referrer"
      decoding="async"
      onError={() => {
        if (!useFallback) setUseFallback(true);
      }}
      onLoad={(e) => {
        if (useFallback) return;
        const img = e.currentTarget;
        if (isLikelyDeadPlaceholder(img, effectiveSrc)) {
          setUseFallback(true);
        }
      }}
    />
  );
}
