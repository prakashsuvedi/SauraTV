import { useState } from "react";
import { ChevronDown, ChevronUp, Loader2, Sparkles } from "lucide-react";
import { generateSpoilerSafeRecap } from "../services/aiCompanion";
import type { EpisodeRecapData } from "../types";

interface SpoilerRecapBoxProps {
  itemId: string;
  title: string;
  description: string;
  progressPct?: number;
  compact?: boolean;
}

export function SpoilerRecapBox({
  itemId,
  title,
  description,
  progressPct = 0,
  compact = false,
}: SpoilerRecapBoxProps) {
  const [open, setOpen] = useState(false);
  const [loading, setLoading] = useState(false);
  const [recap, setRecap] = useState<EpisodeRecapData | null>(null);

  const handleToggle = async () => {
    if (open) {
      setOpen(false);
      return;
    }
    setOpen(true);
    if (recap && recap.itemId === itemId) return;
    setLoading(true);
    try {
      const next = await generateSpoilerSafeRecap({
        itemId,
        title,
        description,
        progressPct,
      });
      setRecap(next);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div style={{ display: "grid", gap: 8 }}>
      <div>
        <button
          type="button"
          className={`pill-btn ${compact ? "compact" : ""} ${open ? "primary" : ""}`}
          onClick={() => void handleToggle()}
          data-testid={`recap_toggle_${itemId}`}
        >
          {loading ? <Loader2 size={13} className="spin" /> : <Sparkles size={13} />}
          <span>{progressPct > 0 ? "Catch Me Up (No Spoilers)" : "Spoiler-Safe Recap"}</span>
          {open ? <ChevronUp size={13} /> : <ChevronDown size={13} />}
        </button>
      </div>

      {open && (
        <div
          className="glass-panel"
          style={{
            padding: "12px 14px",
            borderRadius: 12,
            border: "1px solid var(--border-strong)",
            background: "color-mix(in srgb, var(--surface-elevated) 88%, transparent)",
            display: "grid",
            gap: 8,
            textAlign: "left",
          }}
        >
          {loading ? (
            <div style={{ fontSize: 12.5, color: "var(--text-muted)", display: "flex", alignItems: "center", gap: 8 }}>
              <Loader2 size={14} className="spin" /> Preparing calm spoiler-safe catch-up…
            </div>
          ) : recap ? (
            <>
              <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", gap: 8, flexWrap: "wrap" }}>
                <span style={{ fontSize: 12, fontWeight: 700, color: "var(--accent)" }}>
                  Previously On &bull; {recap.resumeContextNote}
                </span>
                <span className="badge quality">
                  {recap.sourceMode === "gemini" ? "Gemini AI" : "Catalog Recap"}
                </span>
              </div>
              <p style={{ margin: 0, fontSize: 13, lineHeight: 1.5, color: "var(--text)" }}>
                {recap.spoilerSafeSummary}
              </p>
              {recap.keyHighlights.length > 0 && (
                <ul style={{ margin: "2px 0 0", paddingLeft: 18, display: "grid", gap: 4, fontSize: 12, color: "var(--text-muted)" }}>
                  {recap.keyHighlights.map((pt, i) => (
                    <li key={i}>{pt}</li>
                  ))}
                </ul>
              )}
            </>
          ) : null}
        </div>
      )}
    </div>
  );
}
