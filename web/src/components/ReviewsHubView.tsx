import { useMemo, useState } from "react";
import { Eye, MessageSquarePlus, Play, Star, ThumbsUp } from "lucide-react";
import type {
  CatalogItem,
  MediaReviewAggregate,
  MediaReviewEntry,
  ReleaseRadarItem,
  UserRating,
  VerdictTag,
} from "../types";
import { normalizeArtworkUrl } from "../services/streamUtils";
import { SmartMediaImage } from "./SmartMediaImage";

interface ReviewsHubViewProps {
  recentPositiveMovies: CatalogItem[];
  allPlayableMovies: CatalogItem[];
  radarItems: ReleaseRadarItem[];
  reviews: MediaReviewEntry[];
  aggregates: Record<string, MediaReviewAggregate>;
  userRatings: Record<string, UserRating>;
  onPlayItem: (item: CatalogItem) => void;
  onSubmitReview: (input: {
    streamId: string;
    streamTitle: string;
    posterUrl?: string;
    starRating: number;
    headline: string;
    reviewText: string;
    containsSpoilers: boolean;
    verdictTag: VerdictTag;
  }) => Promise<void>;
  onVoteHelpful: (streamId: string, ownerUid: string) => void;
}

const VERDICT_LABELS: Record<VerdictTag, string> = {
  MUST_WATCH: "Must Watch",
  HIDDEN_GEM: "Hidden Gem",
  SOLID_WATCH: "Solid Watch",
  MIXED: "Mixed",
  SKIP: "Skip",
};

export function ReviewsHubView({
  recentPositiveMovies,
  allPlayableMovies,
  radarItems,
  reviews,
  aggregates,
  userRatings,
  onPlayItem,
  onSubmitReview,
  onVoteHelpful,
}: ReviewsHubViewProps) {
  const [verdictFilter, setVerdictFilter] = useState<"ALL" | VerdictTag>("ALL");
  const [revealedSpoilers, setRevealedSpoilers] = useState<Set<string>>(() => new Set());
  const [showComposer, setShowComposer] = useState(false);

  const reviewTargets = useMemo(() => {
    const out: Array<{ id: string; title: string; poster?: string }> = [];
    const seen = new Set<string>();
    for (const item of [...recentPositiveMovies, ...allPlayableMovies]) {
      if (!seen.has(item.id)) {
        seen.add(item.id);
        out.push({
          id: item.id,
          title: item.name,
          poster: normalizeArtworkUrl(item.posterUrl || item.logoUrl, "POSTER_2_3"),
        });
      }
      if (out.length >= 24) break;
    }
    for (const r of radarItems) {
      if (!seen.has(r.id)) {
        seen.add(r.id);
        out.push({ id: r.id, title: r.title, poster: normalizeArtworkUrl(r.posterUrl, "POSTER_2_3") });
      }
    }
    return out;
  }, [recentPositiveMovies, allPlayableMovies, radarItems]);

  const [targetId, setTargetId] = useState<string>(reviewTargets[0]?.id || "");
  const [starRating, setStarRating] = useState<number>(4.5);
  const [verdictTag, setVerdictTag] = useState<VerdictTag>("MUST_WATCH");
  const [headline, setHeadline] = useState("");
  const [reviewText, setReviewText] = useState("");
  const [containsSpoilers, setContainsSpoilers] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  const filteredReviews = useMemo(() => {
    if (verdictFilter === "ALL") return reviews;
    return reviews.filter((r) => r.verdictTag === verdictFilter);
  }, [reviews, verdictFilter]);

  const handlePublish = async () => {
    if (!reviewText.trim()) return;
    const chosen = reviewTargets.find((t) => t.id === targetId) || reviewTargets[0];
    setSubmitting(true);
    try {
      await onSubmitReview({
        streamId: chosen?.id || "sauratv_general_pick",
        streamTitle: chosen?.title || "SauraTV Feature",
        posterUrl: chosen?.poster,
        starRating,
        headline: headline.trim() || VERDICT_LABELS[verdictTag],
        reviewText: reviewText.trim(),
        containsSpoilers,
        verdictTag,
      });
      setHeadline("");
      setReviewText("");
      setContainsSpoilers(false);
      setShowComposer(false);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="page-container">
      <div className="section-header">
        <div>
          <h1 style={{ margin: 0, fontSize: 26 }}>SauraTV Movie Reviews & Consensus Hub</h1>
          <p style={{ margin: "4px 0 0", color: "var(--text-muted)", fontSize: 14 }}>
            Verified 80%+ positive consensus picks, spoiler-safe critiques, and your personal Watch Diary.
          </p>
        </div>
        <button
          type="button"
          className="pill-btn primary"
          onClick={() => setShowComposer((s) => !s)}
        >
          <MessageSquarePlus size={15} /> {showComposer ? "Close Composer" : "Write Review"}
        </button>
      </div>

      {showComposer && (
        <div className="glass-panel" style={{ padding: 18, marginBottom: 22, display: "grid", gap: 12 }}>
          <h3 style={{ margin: 0, fontSize: 17 }}>Publish Half-Star Verdict</h3>
          <div style={{ display: "flex", gap: 10, flexWrap: "wrap" }}>
            <select
              value={targetId || reviewTargets[0]?.id || ""}
              onChange={(e) => setTargetId(e.target.value)}
              className="pill-btn"
              style={{ maxWidth: 320 }}
            >
              {reviewTargets.map((t) => (
                <option key={t.id} value={t.id}>
                  {t.title}
                </option>
              ))}
            </select>
            <select
              value={starRating}
              onChange={(e) => setStarRating(Number(e.target.value))}
              className="pill-btn"
            >
              {[5, 4.5, 4, 3.5, 3, 2.5, 2, 1].map((s) => (
                <option key={s} value={s}>
                  {s} ★
                </option>
              ))}
            </select>
            <select
              value={verdictTag}
              onChange={(e) => setVerdictTag(e.target.value as VerdictTag)}
              className="pill-btn"
            >
              {(Object.keys(VERDICT_LABELS) as VerdictTag[]).map((k) => (
                <option key={k} value={k}>
                  {VERDICT_LABELS[k]}
                </option>
              ))}
            </select>
          </div>
          <input
            type="text"
            value={headline}
            onChange={(e) => setHeadline(e.target.value)}
            placeholder="Headline (e.g., Razor-sharp pacing & zero filler)"
            style={{
              padding: "10px 14px",
              borderRadius: 10,
              border: "1px solid var(--border)",
              background: "var(--stage)",
              color: "var(--text)",
            }}
          />
          <textarea
            value={reviewText}
            onChange={(e) => setReviewText(e.target.value)}
            placeholder="Share your verdict..."
            rows={3}
            style={{
              padding: "10px 14px",
              borderRadius: 10,
              border: "1px solid var(--border)",
              background: "var(--stage)",
              color: "var(--text)",
              fontFamily: "inherit",
            }}
          />
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 10 }}>
            <label style={{ display: "flex", alignItems: "center", gap: 8, fontSize: 13 }}>
              <input
                type="checkbox"
                checked={containsSpoilers}
                onChange={(e) => setContainsSpoilers(e.target.checked)}
              />
              Contains plot spoilers
            </label>
            <button
              type="button"
              className="pill-btn primary"
              disabled={submitting || !reviewText.trim()}
              onClick={() => void handlePublish()}
            >
              {submitting ? "Publishing..." : "Publish Verdict"}
            </button>
          </div>
        </div>
      )}

      {recentPositiveMovies.length > 0 && (
        <section style={{ marginBottom: 26 }}>
          <h2 style={{ fontSize: 19, margin: "0 0 12px" }}>
            Consensus Leaderboard • Wide Positive Reviews (80%+)
          </h2>
          <div className="rail-scroll wide-rail">
            {recentPositiveMovies.slice(0, 14).map((item) => {
              const agg = aggregates[item.id];
              const pct = agg?.positivePct ?? item.criticPositivePct ?? Math.min(98, Math.round(item.ratingScore * 20));
              return (
                <div key={item.id} className="media-card" onClick={() => onPlayItem(item)}>
                  <div className="thumb-wrap ratio-wide">
                    <SmartMediaImage
                      src={item.posterUrl || item.logoUrl}
                      alt={item.name}
                      category={item.category}
                      aspectClass="WIDESCREEN_16_9"
                    />
                    <span className="badge verified" style={{ position: "absolute", top: 8, left: 8 }}>
                      {pct}% Positive
                    </span>
                  </div>
                  <div style={{ padding: 12, display: "grid", gap: 6 }}>
                    <div
                      style={{
                        fontWeight: 700,
                        fontSize: 14,
                        overflow: "hidden",
                        textOverflow: "ellipsis",
                        whiteSpace: "nowrap",
                      }}
                    >
                      {item.name}
                    </div>
                    <div className="consensus-track">
                      <div className="consensus-fill" style={{ width: `${Math.min(100, pct)}%` }} />
                    </div>
                    <div style={{ fontSize: 12, color: "var(--accent-soft)", display: "flex", alignItems: "center", gap: 4 }}>
                      <Play size={12} /> Watch Free • ★ {(agg?.avgRating ?? item.ratingScore).toFixed(1)}
                    </div>
                  </div>
                </div>
              );
            })}
          </div>
        </section>
      )}

      <div style={{ display: "flex", gap: 8, flexWrap: "wrap", marginBottom: 16 }}>
        <button
          type="button"
          className={`pill-btn ${verdictFilter === "ALL" ? "primary" : ""}`}
          onClick={() => setVerdictFilter("ALL")}
        >
          All Reviews ({reviews.length})
        </button>
        {(Object.keys(VERDICT_LABELS) as VerdictTag[]).map((tag) => (
          <button
            key={tag}
            type="button"
            className={`pill-btn ${verdictFilter === tag ? "primary" : ""}`}
            onClick={() => setVerdictFilter(tag)}
          >
            {VERDICT_LABELS[tag]}
          </button>
        ))}
      </div>

      {Object.keys(userRatings).length > 0 && (
        <div className="glass-panel" style={{ padding: 14, marginBottom: 18 }}>
          <strong>My Watch Diary:</strong> {Object.keys(userRatings).length} rated titles synced across your devices.
        </div>
      )}

      <div className="media-grid wide-grid">
        {filteredReviews.map((rev) => {
          const spoilerKey = `${rev.streamId}_${rev.userId}`;
          const revealed = revealedSpoilers.has(spoilerKey);
          const playable = allPlayableMovies.find((m) => m.id === rev.streamId);
          return (
            <div key={`${rev.id}_${rev.streamId}_${rev.userId}`} className="media-card" style={{ padding: 16, cursor: "default", gap: 10 }}>
              <div style={{ display: "flex", justifyContent: "space-between", alignItems: "flex-start", gap: 8 }}>
                <div>
                  <div style={{ fontWeight: 700, fontSize: 15 }}>{rev.streamTitle}</div>
                  <div style={{ fontSize: 12, color: "var(--text-muted)" }}>
                    {rev.authorName} • {rev.watchedDateIso || "Verified"}
                  </div>
                </div>
                <span className="badge verified">
                  <Star size={11} /> {rev.starRating} • {VERDICT_LABELS[rev.verdictTag] || "Must Watch"}
                </span>
              </div>

              {rev.headline && <div style={{ fontWeight: 600, fontSize: 14 }}>{rev.headline}</div>}

              {rev.containsSpoilers && !revealed ? (
                <button
                  type="button"
                  className="pill-btn"
                  onClick={() =>
                    setRevealedSpoilers((prev) => {
                      const next = new Set(prev);
                      next.add(spoilerKey);
                      return next;
                    })
                  }
                >
                  <Eye size={14} /> Contains Spoilers • Reveal
                </button>
              ) : (
                <p style={{ margin: 0, fontSize: 13, color: "var(--text-muted)", lineHeight: 1.5 }}>
                  {rev.reviewText}
                </p>
              )}

              <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginTop: "auto" }}>
                {playable ? (
                  <button type="button" className="pill-btn" onClick={() => onPlayItem(playable)}>
                    <Play size={13} /> Watch
                  </button>
                ) : (
                  <span />
                )}
                <button
                  type="button"
                  className="pill-btn"
                  onClick={() => onVoteHelpful(rev.streamId, rev.userId)}
                >
                  <ThumbsUp size={13} /> Helpful ({rev.helpfulCount})
                </button>
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
}
