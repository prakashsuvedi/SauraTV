import { useState } from "react";
import { Loader2, Play, Plus, Sparkles, X } from "lucide-react";
import { curateMoodPlaylist, type MoodPlaylistResponse } from "../services/aiCompanion";
import type { CatalogItem } from "../types";
import { SmartMediaImage } from "./SmartMediaImage";

const PRESET_MOODS = [
  { id: "under45", label: "Under 45m", prompt: "short engaging watch or podcast under 45 minutes" },
  { id: "nepal_india", label: "Nepali & Hindi", prompt: "nepali and hindi cinema stories or music" },
  { id: "comedy", label: "Classic Comedy", prompt: "lighthearted comedy charlie chaplin mr bean" },
  { id: "sleep", label: "Calm Night", prompt: "sleepy mystery story or peaceful night listening" },
  { id: "live_sports", label: "Match & News", prompt: "live sports cricket football or world news" },
];

interface MoodPickerPanelProps {
  catalog: CatalogItem[];
  onPlayItem: (item: CatalogItem) => void;
  onSaveItem?: (item: CatalogItem) => void;
}

export function MoodPickerPanel({ catalog, onPlayItem, onSaveItem }: MoodPickerPanelProps) {
  const [selectedPreset, setSelectedPreset] = useState<string>("");
  const [customMood, setCustomMood] = useState("");
  const [loading, setLoading] = useState(false);
  const [expanded, setExpanded] = useState(false);
  const [result, setResult] = useState<MoodPlaylistResponse | null>(null);

  const runMood = async (promptText: string, presetId = "") => {
    setSelectedPreset(presetId);
    setExpanded(true);
    setLoading(true);
    try {
      const next = await curateMoodPlaylist(promptText, catalog);
      setResult(next);
    } finally {
      setLoading(false);
    }
  };

  return (
    <section
      className="concierge-ribbon"
      style={{ flexDirection: "column", alignItems: "stretch", gap: 10 }}
      aria-label="AI Mood Picker"
    >
      <div style={{ display: "flex", alignItems: "center", gap: 8, flexWrap: "wrap", justifyContent: "space-between" }}>
        <div style={{ display: "flex", alignItems: "center", gap: 8, flexWrap: "wrap" }}>
          <span
            style={{
              display: "inline-flex",
              alignItems: "center",
              gap: 6,
              fontSize: 12.5,
              fontWeight: 800,
              color: "var(--text)",
              marginRight: 4,
            }}
          >
            <Sparkles size={14} color="var(--accent)" />
            Mood Concierge
          </span>
          {PRESET_MOODS.map((m) => (
            <button
              key={m.id}
              type="button"
              className={`pill-btn compact ${selectedPreset === m.id ? "primary" : ""}`}
              onClick={() => {
                setCustomMood(m.label);
                void runMood(m.prompt, m.id);
              }}
            >
              {m.label}
            </button>
          ))}
        </div>

        <div style={{ display: "flex", alignItems: "center", gap: 6 }}>
          <button
            type="button"
            className="pill-btn compact"
            onClick={() => setExpanded((e) => !e)}
          >
            {expanded ? "Hide Prompt" : "Custom Prompt"}
          </button>
          {result && (
            <button
              type="button"
              className="pill-btn compact"
              onClick={() => {
                setResult(null);
                setSelectedPreset("");
                setExpanded(false);
              }}
              aria-label="Close mood playlist"
            >
              <X size={12} /> Clear
            </button>
          )}
        </div>
      </div>

      {expanded && (
        <form
          onSubmit={(e) => {
            e.preventDefault();
            if (customMood.trim()) void runMood(customMood, "");
          }}
          style={{ display: "flex", gap: 8, maxWidth: 520 }}
        >
          <input
            type="text"
            className="input-field"
            value={customMood}
            onChange={(e) => setCustomMood(e.target.value)}
            placeholder="e.g. 20m comedy, calm Nepali story, live world news…"
            aria-label="Describe your viewing mood"
            style={{ flex: 1, minWidth: 0, height: 36, fontSize: 12.5 }}
          />
          <button type="submit" className="pill-btn compact primary" disabled={loading || !customMood.trim()}>
            {loading ? <Loader2 size={13} className="spin" /> : "Match"}
          </button>
        </form>
      )}

      {loading && (
        <div style={{ fontSize: 12.5, color: "var(--text-muted)", display: "flex", alignItems: "center", gap: 8 }}>
          <Loader2 size={14} className="spin" /> Curating your mood playlist…
        </div>
      )}

      {!loading && result && result.picks.length > 0 && (
        <div style={{ display: "grid", gap: 10 }}>
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", gap: 8, flexWrap: "wrap" }}>
            <span style={{ fontSize: 12.5, color: "var(--text-muted)" }}>{result.rationale}</span>
            <span className="badge verified">
              {result.sourceMode === "gemini" ? "Gemini Curated" : "Smart Catalog Match"}
            </span>
          </div>
          <div
            style={{
              display: "grid",
              gridTemplateColumns: "repeat(auto-fill, minmax(230px, 1fr))",
              gap: 10,
            }}
          >
            {result.picks.map(({ item, whyItFits }) => (
              <div
                key={item.id}
                style={{
                  border: "1px solid var(--border)",
                  borderRadius: 12,
                  padding: 10,
                  background: "var(--surface)",
                  display: "flex",
                  gap: 10,
                  alignItems: "center",
                }}
              >
                <div style={{ width: 68, height: 52, borderRadius: 8, overflow: "hidden", flexShrink: 0 }}>
                  <SmartMediaImage
                    src={item.posterUrl || item.logoUrl}
                    alt={item.name}
                    category={item.category}
                    aspectClass="WIDESCREEN_16_9"
                    style={{ width: "100%", height: "100%", objectFit: "cover" }}
                  />
                </div>
                <div style={{ flex: 1, minWidth: 0 }}>
                  <div
                    style={{
                      fontWeight: 700,
                      fontSize: 12.5,
                      whiteSpace: "nowrap",
                      overflow: "hidden",
                      textOverflow: "ellipsis",
                    }}
                    title={item.name}
                  >
                    {item.name}
                  </div>
                  <div style={{ fontSize: 11, color: "var(--accent)", marginTop: 2 }}>{whyItFits}</div>
                  <div style={{ display: "flex", gap: 6, marginTop: 6 }}>
                    <button
                      type="button"
                      className="pill-btn compact primary"
                      onClick={() => onPlayItem(item)}
                      style={{ minHeight: 26, padding: "2px 9px", fontSize: 11 }}
                    >
                      <Play size={11} fill="currentColor" /> Play
                    </button>
                    {onSaveItem && (
                      <button
                        type="button"
                        className="pill-btn compact"
                        onClick={() => onSaveItem(item)}
                        style={{ minHeight: 26, padding: "2px 8px", fontSize: 11 }}
                        title="Save to Watchlist"
                      >
                        <Plus size={11} /> Save
                      </button>
                    )}
                  </div>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}
    </section>
  );
}
