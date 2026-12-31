import { Palette, RotateCcw, Check } from "lucide-react";
import { CUSTOM_ACCENT_SWATCHES, THEME_PRESETS } from "../data/themePresets";
import type { SauraThemePalette, UserPreferences } from "../types";

interface ThemeStudioPanelProps {
  prefs: UserPreferences;
  onUpdatePrefs: (patch: Partial<UserPreferences>) => void;
  compact?: boolean;
}

const PRIMARY_SWATCHES = [
  "#015ded",
  "#059669",
  "#7c3aed",
  "#ea580c",
  "#ff1f8f",
  "#0f766e",
  "#dc2626",
  "#2563eb",
];

export function ThemeStudioPanel({ prefs, onUpdatePrefs, compact = false }: ThemeStudioPanelProps) {
  const activePreset = THEME_PRESETS.find((p) => p.id === prefs.themePalette) || THEME_PRESETS[0];
  const currentPrimary = prefs.customPrimaryHex || activePreset.vars["--primary"];
  const currentAccent = prefs.customAccentHex || activePreset.vars["--accent"];
  const hasCustomOverride = Boolean(prefs.customPrimaryHex || prefs.customAccentHex);

  const selectPreset = (id: SauraThemePalette) => {
    onUpdatePrefs({
      themePalette: id,
      customPrimaryHex: undefined,
      customAccentHex: undefined,
    });
  };

  return (
    <div className="theme-studio-panel">
      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", gap: 10, flexWrap: "wrap" }}>
        <div>
          <h3 style={{ margin: 0, fontSize: compact ? 16 : 18, display: "flex", alignItems: "center", gap: 8 }}>
            <Palette size={17} color="var(--accent)" /> Theme Presets &amp; Color Studio
          </h3>
          <div style={{ fontSize: 12.5, color: "var(--text-muted)", marginTop: 3 }}>
            Pick a handcrafted theater palette or dial in your own primary &amp; highlight colors live.
          </div>
        </div>
        {hasCustomOverride && (
          <button
            type="button"
            className="pill-btn compact"
            onClick={() => onUpdatePrefs({ customPrimaryHex: undefined, customAccentHex: undefined })}
          >
            <RotateCcw size={13} /> Reset Colors
          </button>
        )}
      </div>

      <div className="theme-preset-grid" role="radiogroup" aria-label="Theme presets">
        {THEME_PRESETS.map((preset) => {
          const isSelected = prefs.themePalette === preset.id;
          return (
            <button
              key={preset.id}
              type="button"
              role="radio"
              aria-checked={isSelected}
              className={`theme-preset-card ${isSelected ? "active" : ""}`}
              onClick={() => selectPreset(preset.id)}
            >
              <div className="theme-swatch-row">
                {preset.swatches.map((hex, i) => (
                  <span key={`${preset.id}_${i}`} className="theme-swatch" style={{ background: hex }} />
                ))}
                {isSelected && (
                  <span className="theme-selected-check" aria-hidden="true">
                    <Check size={12} />
                  </span>
                )}
              </div>
              <div style={{ fontWeight: 700, fontSize: 13.5, color: "var(--text)" }}>{preset.name}</div>
              <div style={{ fontSize: 11.5, color: "var(--text-muted)", lineHeight: 1.35 }}>
                {preset.subtitle}
              </div>
            </button>
          );
        })}
      </div>

      <div className="theme-custom-controls">
        <div className="color-picker-row">
          <div>
            <div style={{ fontWeight: 700, fontSize: 13 }}>Custom Primary Color</div>
            <div style={{ fontSize: 11.5, color: "var(--text-muted)" }}>Buttons, active highlights &amp; hero glow</div>
          </div>
          <div style={{ display: "flex", alignItems: "center", gap: 6, flexWrap: "wrap" }}>
            {PRIMARY_SWATCHES.map((hex) => (
              <button
                key={`p_${hex}`}
                type="button"
                aria-label={`Primary color ${hex}`}
                className={`color-dot-btn ${currentPrimary.toLowerCase() === hex.toLowerCase() ? "active" : ""}`}
                style={{ background: hex }}
                onClick={() => onUpdatePrefs({ customPrimaryHex: hex })}
              />
            ))}
            <label className="color-input-chip" title="Pick any custom primary color">
              <input
                type="color"
                aria-label="Custom primary color picker"
                value={currentPrimary}
                onChange={(e) => onUpdatePrefs({ customPrimaryHex: e.target.value })}
              />
              <span className="tabular-nums">{currentPrimary.toUpperCase()}</span>
            </label>
          </div>
        </div>

        <div className="color-picker-row">
          <div>
            <div style={{ fontWeight: 700, fontSize: 13 }}>Custom Accent Highlight</div>
            <div style={{ fontSize: 11.5, color: "var(--text-muted)" }}>Active borders, badges &amp; focus rings</div>
          </div>
          <div style={{ display: "flex", alignItems: "center", gap: 6, flexWrap: "wrap" }}>
            {CUSTOM_ACCENT_SWATCHES.map((hex) => (
              <button
                key={`a_${hex}`}
                type="button"
                aria-label={`Accent color ${hex}`}
                className={`color-dot-btn ${currentAccent.toLowerCase() === hex.toLowerCase() ? "active" : ""}`}
                style={{ background: hex }}
                onClick={() => onUpdatePrefs({ customAccentHex: hex })}
              />
            ))}
            <label className="color-input-chip" title="Pick any custom accent color">
              <input
                type="color"
                aria-label="Custom accent color picker"
                value={currentAccent}
                onChange={(e) => onUpdatePrefs({ customAccentHex: e.target.value })}
              />
              <span className="tabular-nums">{currentAccent.toUpperCase()}</span>
            </label>
          </div>
        </div>
      </div>
    </div>
  );
}
