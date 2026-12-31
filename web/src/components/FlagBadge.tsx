import { useState } from "react";
import { Globe } from "lucide-react";

export interface CountryOption {
  code: string;
  name: string;
  flag: string;
  language: string;
}

export const COUNTRY_OPTIONS: CountryOption[] = [
  { code: "np", name: "Nepal", flag: "🇳🇵", language: "Nepali" },
  { code: "in", name: "India", flag: "🇮🇳", language: "Hindi" },
  { code: "us", name: "United States", flag: "🇺🇸", language: "English" },
  { code: "gb", name: "United Kingdom", flag: "🇬🇧", language: "English" },
  { code: "ca", name: "Canada", flag: "🇨🇦", language: "English" },
  { code: "au", name: "Australia", flag: "🇦🇺", language: "English" },
  { code: "jp", name: "Japan", flag: "🇯🇵", language: "Japanese" },
  { code: "kr", name: "South Korea", flag: "🇰🇷", language: "Korean" },
  { code: "de", name: "Germany", flag: "🇩🇪", language: "German" },
  { code: "fr", name: "France", flag: "🇫🇷", language: "French" },
  { code: "es", name: "Spain", flag: "🇪🇸", language: "Spanish" },
  { code: "it", name: "Italy", flag: "🇮🇹", language: "Italian" },
  { code: "br", name: "Brazil", flag: "🇧🇷", language: "Portuguese" },
  { code: "ae", name: "UAE", flag: "🇦🇪", language: "Arabic" },
  { code: "sg", name: "Singapore", flag: "🇸🇬", language: "English" },
  { code: "pk", name: "Pakistan", flag: "🇵🇰", language: "Urdu" },
  { code: "bd", name: "Bangladesh", flag: "🇧🇩", language: "Bengali" },
  { code: "lk", name: "Sri Lanka", flag: "🇱🇰", language: "Sinhala" },
  { code: "sa", name: "Saudi Arabia", flag: "🇸🇦", language: "Arabic" },
  { code: "tr", name: "Turkey", flag: "🇹🇷", language: "Turkish" },
  { code: "id", name: "Indonesia", flag: "🇮🇩", language: "Indonesian" },
  { code: "th", name: "Thailand", flag: "🇹🇭", language: "Thai" },
  { code: "mx", name: "Mexico", flag: "🇲🇽", language: "Spanish" },
  { code: "ru", name: "Russia", flag: "🇷🇺", language: "Russian" },
  { code: "cn", name: "China", flag: "🇨🇳", language: "Chinese" },
  { code: "nl", name: "Netherlands", flag: "🇳🇱", language: "Dutch" },
  { code: "se", name: "Sweden", flag: "🇸🇪", language: "Swedish" },
  { code: "ch", name: "Switzerland", flag: "🇨🇭", language: "German" },
];

export const COUNTRY_NAME_BY_CODE = new Map(COUNTRY_OPTIONS.map((c) => [c.code, c.name]));

const ALIAS_TO_CODE: Record<string, string> = {
  uk: "gb",
  usa: "us",
  nepal: "np",
  india: "in",
  "united states": "us",
  "united kingdom": "gb",
  canada: "ca",
  australia: "au",
  japan: "jp",
  korea: "kr",
  "south korea": "kr",
  germany: "de",
  france: "fr",
  spain: "es",
  italy: "it",
  brazil: "br",
  uae: "ae",
  singapore: "sg",
  pakistan: "pk",
  bangladesh: "bd",
  "sri lanka": "lk",
  russia: "ru",
  china: "cn",
  turkey: "tr",
  indonesia: "id",
  thailand: "th",
  mexico: "mx",
  netherlands: "nl",
  sweden: "se",
  switzerland: "ch",
  global: "",
  gl: "",
};

export function normalizeCountryCode(rawCode?: string, countryName?: string): string {
  const c = (rawCode || "").trim().toLowerCase();
  if (c === "uk") return "gb";
  if (c === "gl" || c === "global" || c === "int" || c === "xx") return "";
  if (/^[a-z]{2}$/.test(c)) return c;
  const n = (countryName || "").trim().toLowerCase();
  if (n && ALIAS_TO_CODE[n] !== undefined) return ALIAS_TO_CODE[n];
  return "";
}

export function countryCodeToFlagEmoji(rawCode?: string, countryName?: string): string {
  const cc = normalizeCountryCode(rawCode, countryName);
  if (!cc) return "🌐";
  const a = cc.charCodeAt(0) - 97 + 0x1f1e6;
  const b = cc.charCodeAt(1) - 97 + 0x1f1e6;
  return String.fromCodePoint(a, b);
}

/**
 * Renders a crisp real flag icon (works identically on Windows, macOS, Linux, Android WebView)
 * with an automatic clean globe fallback when global or offline.
 */
export function FlagBadge({
  code,
  countryName,
  size = 16,
  showLabel = false,
  label,
}: {
  code?: string;
  countryName?: string;
  size?: number;
  showLabel?: boolean;
  label?: string;
}) {
  const [failed, setFailed] = useState(false);
  const cc = normalizeCountryCode(code, countryName);
  const text = label || countryName || COUNTRY_NAME_BY_CODE.get(cc) || (cc ? cc.toUpperCase() : "Global");

  return (
    <span className="flag-inline" title={text}>
      {cc && !failed ? (
        <img
          src={`https://flagcdn.com/w40/${cc}.png`}
          alt={`${text} flag`}
          width={Math.round(size * 1.35)}
          height={size}
          loading="lazy"
          onError={() => setFailed(true)}
          className="flag-img"
        />
      ) : (
        <Globe size={Math.max(12, size - 2)} color="var(--accent-soft)" aria-hidden="true" />
      )}
      {showLabel && <span>{text}</span>}
    </span>
  );
}
