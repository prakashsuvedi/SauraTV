import { useEffect, useMemo, useState, type CSSProperties } from "react";
import {
  buildFallbackThumbnail,
  isYouTubeThumbnailUrl,
  normalizeArtworkUrl,
  tryUpgradeYouTubeToMaxRes,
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
];

function isKnownBadUrl(url: string): boolean {
  return KNOWN_BAD_IMAGE_PATTERNS.some((re) => re.test(url));
}

function isLikelyDeadPlaceholder(img: HTMLImageElement, currentSrc: string): boolean {
  const w = img.naturalWidth;
  const h = img.naturalHeight;
  if (w < 24 || h < 24) return true;
  // YouTube returns a 120x90 grey "..." placeholder image when maxresdefault or video thumb is missing.
  if (/(?:ytimg\.com|youtube\.com)/i.test(currentSrc) && w <= 160 && h <= 120) {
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

  const baseNormalized = useMemo(() => {
    const clean = normalizeArtworkUrl(src, aspectClass);
    if (!clean || isKnownBadUrl(clean)) return "";
    return clean;
  }, [src, aspectClass]);

  const isYtThumb = useMemo(() => isYouTubeThumbnailUrl(baseNormalized), [baseNormalized]);
  const maxResCandidate = useMemo(() => {
    if (isYtThumb && aspectClass === "WIDESCREEN_16_9") {
      return tryUpgradeYouTubeToMaxRes(baseNormalized);
    }
    return baseNormalized;
  }, [baseNormalized, aspectClass, isYtThumb]);

  // Step 0: maxres (if widescreen YT) -> Step 1: baseNormalized (hqdefault) -> Step 2: SVG fallback
  const [tier, setTier] = useState<0 | 1 | 2>(() => {
    if (!baseNormalized) return 2;
    return maxResCandidate !== baseNormalized ? 0 : 1;
  });

  useEffect(() => {
    if (!baseNormalized) setTier(2);
    else setTier(maxResCandidate !== baseNormalized ? 0 : 1);
  }, [baseNormalized, maxResCandidate]);

  const effectiveSrc =
    tier === 2 || !baseNormalized
      ? fallback
      : tier === 0
      ? maxResCandidate
      : baseNormalized;

  const isPortraitSlot = aspectClass === "POSTER_2_3" || aspectClass === "VERTICAL_9_16";
  const useLetterboxSafeFit = isYtThumb && isPortraitSlot && tier !== 2;

  const handleDowngrade = () => {
    if (tier === 0 && baseNormalized) setTier(1);
    else if (tier !== 2) setTier(2);
  };

  if (useLetterboxSafeFit) {
    return (
      <span
        className="yt-portrait-safe-wrap"
        style={{ position: "relative", display: "block", width: "100%", height: "100%", overflow: "hidden", background: "#07090f", ...style }}
      >
        <img
          src={effectiveSrc}
          alt=""
          aria-hidden="true"
          loading={loading}
          referrerPolicy="no-referrer"
          decoding="async"
          style={{
            position: "absolute",
            inset: 0,
            width: "100%",
            height: "100%",
            objectFit: "cover",
            opacity: 0.28,
            filter: "blur(8px) brightness(0.65)",
            transform: "scale(1.12)",
          }}
        />
        <img
          src={effectiveSrc}
          alt={alt}
          className={className}
          loading={loading}
          referrerPolicy="no-referrer"
          decoding="async"
          style={{
            position: "relative",
            width: "100%",
            height: "100%",
            objectFit: "contain",
            display: "block",
            zIndex: 1,
          }}
          onError={handleDowngrade}
          onLoad={(e) => {
            if (isLikelyDeadPlaceholder(e.currentTarget, effectiveSrc)) {
              handleDowngrade();
            }
          }}
        />
      </span>
    );
  }

  return (
    <img
      src={effectiveSrc}
      alt={alt}
      className={className}
      style={style}
      loading={loading}
      referrerPolicy="no-referrer"
      decoding="async"
      onError={handleDowngrade}
      onLoad={(e) => {
        if (tier === 2) return;
        if (isLikelyDeadPlaceholder(e.currentTarget, effectiveSrc)) {
          handleDowngrade();
        }
      }}
    />
  );
}
