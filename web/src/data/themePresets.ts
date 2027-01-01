import type { SauraThemePalette, UserPreferences } from "../types";

export interface ThemePresetDefinition {
  id: SauraThemePalette;
  name: string;
  subtitle: string;
  isDark: boolean;
  swatches: [string, string, string, string];
  vars: Record<string, string>;
}

export const THEME_PRESETS: ThemePresetDefinition[] = [
  {
    id: "BROADCAST_DARK",
    name: "Obsidian Cinema",
    subtitle: "Matte theater obsidian with subtle cyan accents",
    isDark: true,
    swatches: ["#06070a", "#11141c", "#00a8e1", "#38bdf8"],
    vars: {
      "--bg": "#06070a",
      "--stage": "#0a0c11",
      "--surface": "#11141c",
      "--surface-elevated": "#181c26",
      "--surface-hover": "#212634",
      "--border": "rgba(255, 255, 255, 0.08)",
      "--border-strong": "rgba(255, 255, 255, 0.24)",
      "--primary": "#00a8e1",
      "--accent": "#38bdf8",
      "--accent-soft": "#bae6fd",
      "--text": "#f9fafb",
      "--text-muted": "#9ca3af",
    },
  },
  {
    id: "EMERALD_CINEMA",
    name: "Emerald Cinema",
    subtitle: "Calm midnight forest with jade & mint glow",
    isDark: true,
    swatches: ["#030c0a", "#0b1f1b", "#059669", "#34d399"],
    vars: {
      "--bg": "#030c0a",
      "--stage": "#071512",
      "--surface": "#0b1f1b",
      "--surface-elevated": "#112f28",
      "--surface-hover": "#173c34",
      "--border": "rgba(52, 211, 153, 0.18)",
      "--border-strong": "rgba(52, 211, 153, 0.42)",
      "--primary": "#059669",
      "--accent": "#34d399",
      "--accent-soft": "#6ee7b7",
      "--text": "#f0fdf9",
      "--text-muted": "#8fbdb1",
    },
  },
  {
    id: "ROYAL_AMETHYST",
    name: "Royal Amethyst",
    subtitle: "Velvet indigo with violet & lavender highlights",
    isDark: true,
    swatches: ["#090514", "#150e2b", "#7c3aed", "#c084fc"],
    vars: {
      "--bg": "#090514",
      "--stage": "#0f0921",
      "--surface": "#150e2b",
      "--surface-elevated": "#211642",
      "--surface-hover": "#2b1d54",
      "--border": "rgba(192, 132, 252, 0.2)",
      "--border-strong": "rgba(192, 132, 252, 0.44)",
      "--primary": "#7c3aed",
      "--accent": "#c084fc",
      "--accent-soft": "#d8b4fe",
      "--text": "#faf5ff",
      "--text-muted": "#b2a0cf",
    },
  },
  {
    id: "SUNSET_AMBER",
    name: "Sunset Amber",
    subtitle: "Warm espresso stage with coral & golden amber",
    isDark: true,
    swatches: ["#100907", "#1e120d", "#ea580c", "#fbbf24"],
    vars: {
      "--bg": "#100907",
      "--stage": "#170d09",
      "--surface": "#1e120d",
      "--surface-elevated": "#2e1c14",
      "--surface-hover": "#3c2419",
      "--border": "rgba(251, 191, 36, 0.18)",
      "--border-strong": "rgba(251, 191, 36, 0.42)",
      "--primary": "#ea580c",
      "--accent": "#fbbf24",
      "--accent-soft": "#fde68a",
      "--text": "#fffaf0",
      "--text-muted": "#d0b29e",
    },
  },
  {
    id: "VIBRANT_NEON",
    name: "Vibrant Neon",
    subtitle: "Electric synthwave magenta & hyper cyan",
    isDark: true,
    swatches: ["#050212", "#150b33", "#ff1f8f", "#05cbfd"],
    vars: {
      "--bg": "#050212",
      "--stage": "#0b0520",
      "--surface": "#150b33",
      "--surface-elevated": "#21124c",
      "--surface-hover": "#2b1863",
      "--border": "rgba(192, 132, 252, 0.22)",
      "--border-strong": "rgba(255, 31, 143, 0.45)",
      "--primary": "#ff1f8f",
      "--accent": "#05cbfd",
      "--accent-soft": "#8be9fd",
      "--text": "#fdf4ff",
      "--text-muted": "#c0a8e6",
    },
  },
  {
    id: "CLEAN_MINIMALIST",
    name: "Clean Minimalist",
    subtitle: "Gallery daylight studio with crisp obsidian ink",
    isDark: false,
    swatches: ["#f6f7f9", "#ffffff", "#0f172a", "#0073e6"],
    vars: {
      "--bg": "#f6f7f9",
      "--stage": "#ffffff",
      "--surface": "#ffffff",
      "--surface-elevated": "#f0f2f5",
      "--surface-hover": "#e5e7eb",
      "--border": "rgba(15, 23, 42, 0.09)",
      "--border-strong": "rgba(15, 23, 42, 0.28)",
      "--primary": "#0f172a",
      "--accent": "#0073e6",
      "--accent-soft": "#0073e6",
      "--text": "#0b0d12",
      "--text-muted": "#525866",
    },
  },
  {
    id: "SOLARIZED_PAPER",
    name: "Warm Paper",
    subtitle: "Eye-friendly cream reader with teal & bronze",
    isDark: false,
    swatches: ["#f8f3e8", "#fffdf7", "#0f766e", "#d97706"],
    vars: {
      "--bg": "#f8f3e8",
      "--stage": "#fffdf7",
      "--surface": "#fffdf7",
      "--surface-elevated": "#efe7d6",
      "--surface-hover": "#e5dac3",
      "--border": "rgba(120, 86, 40, 0.15)",
      "--border-strong": "rgba(15, 118, 110, 0.4)",
      "--primary": "#0f766e",
      "--accent": "#d97706",
      "--accent-soft": "#0f766e",
      "--text": "#2c2217",
      "--text-muted": "#6e5d4a",
    },
  },
];

export const CUSTOM_ACCENT_SWATCHES = [
  "#05cbfd",
  "#34d399",
  "#c084fc",
  "#fbbf24",
  "#fb7185",
  "#60a5fa",
  "#ff1f8f",
  "#2dd4bf",
];

function isValidHex(hex?: string): hex is string {
  return Boolean(hex && /^#[0-9a-fA-F]{6}$/.test(hex.trim()));
}

export function applyThemeToDocument(prefs: Pick<UserPreferences, "themePalette" | "customPrimaryHex" | "customAccentHex">): void {
  const root = document.documentElement;
  const preset = THEME_PRESETS.find((p) => p.id === prefs.themePalette) || THEME_PRESETS[0];
  root.setAttribute("data-theme", preset.id);
  root.style.colorScheme = preset.isDark ? "dark" : "light";

  for (const [k, v] of Object.entries(preset.vars)) {
    root.style.setProperty(k, v);
  }
  const activePrimary = isValidHex(prefs.customPrimaryHex)
    ? prefs.customPrimaryHex.trim()
    : preset.vars["--primary"];
  const activeAccent = isValidHex(prefs.customAccentHex)
    ? prefs.customAccentHex.trim()
    : preset.vars["--accent"];

  root.style.setProperty("--primary", activePrimary);
  root.style.setProperty("--accent", activeAccent);
  root.style.setProperty(
    "--accent-soft",
    isValidHex(prefs.customAccentHex)
      ? preset.isDark
        ? activeAccent
        : activePrimary
      : preset.vars["--accent-soft"]
  );
  root.style.setProperty(
    "--border-strong",
    `color-mix(in srgb, ${activeAccent} ${preset.isDark ? 46 : 38}%, transparent)`
  );
  root.style.setProperty(
    "--hero-glow-a",
    `color-mix(in srgb, ${activePrimary} ${preset.isDark ? 28 : 12}%, transparent)`
  );
  root.style.setProperty(
    "--hero-glow-b",
    `color-mix(in srgb, ${activeAccent} ${preset.isDark ? 16 : 9}%, transparent)`
  );
}

