import { useState } from "react";
import {
  AlertTriangle,
  CheckCircle2,
  CloudDownload,
  Lock,
  Plus,
  ShieldCheck,
  Sparkles,
  Timer,
  Unlock,
} from "lucide-react";
import { SAURATV_STORIES } from "../data/storiesCatalog";
import { CLASSIC_DISNEY_PUBLIC_DOMAIN } from "../data/classicDisneyCatalog";
import type { CatalogItem, ContentSourceType, MediaAspectClass, SeriesShowGroup, UserPreferences } from "../types";
import { apiUrl } from "../services/apiClient";
import { resolveMediaAspectClass } from "../services/streamUtils";
import { SmartMediaImage } from "./SmartMediaImage";

function aspectCssClass(aspect: MediaAspectClass): string {
  switch (aspect) {
    case "POSTER_2_3":
      return "ratio-poster";
    case "SQUARE_1_1":
      return "ratio-square";
    case "VERTICAL_9_16":
      return "ratio-vertical";
    default:
      return "ratio-wide";
  }
}

function UniformCardThumb({ item, badge }: { item: CatalogItem; badge?: string }) {
  const aspect =
    item.sourceType === "VOD" || item.sourceType === "YOUTUBE"
      ? "WIDESCREEN_16_9"
      : item.mediaAspectClass || resolveMediaAspectClass(item.sourceType);
  const ratioClass = aspectCssClass(aspect);
  return (
    <div className={`thumb-wrap ${ratioClass}`}>
      {item.sourceType === "LIVE_TV" ? (
        <div className="live-stage-plate">
          <div className="live-logo-pill">
            <SmartMediaImage
              src={item.posterUrl || item.logoUrl}
              alt={item.name}
              category={item.category}
              aspectClass="WIDESCREEN_16_9"
            />
          </div>
        </div>
      ) : (
        <SmartMediaImage
          src={item.posterUrl || item.logoUrl}
          alt={item.name}
          category={item.category}
          aspectClass={aspect}
        />
      )}
      {badge && (
        <span className="badge verified" style={{ position: "absolute", top: 10, left: 10 }}>
          {badge}
        </span>
      )}
    </div>
  );
}

interface KidsCornerProps {
  kidsItems: CatalogItem[];
  kidsSeries?: SeriesShowGroup[];
  onOpenSeries?: (show: SeriesShowGroup) => void;
  prefs: UserPreferences;
  onUnlockAdults: () => void;
  onPlayItem: (item: CatalogItem) => void;
}

export function KidsCornerView({
  kidsItems,
  kidsSeries = [],
  onOpenSeries,
  prefs,
  onUnlockAdults,
  onPlayItem,
}: KidsCornerProps) {
  const [pinInput, setPinInput] = useState("");
  const [pinError, setPinError] = useState<string | null>(null);
  const [bedtimeMinutes, setBedtimeMinutes] = useState<number | null>(null);
  const kidsStories = SAURATV_STORIES.filter((s) => s.audience === "KIDS");

  const handlePinUnlock = () => {
    if (pinInput.trim() === (prefs.kidsPin || "1234")) {
      setPinError(null);
      setPinInput("");
      onUnlockAdults();
    } else {
      setPinError("Incorrect PIN (default is 1234 unless changed in Settings).");
    }
  };

  return (
    <div className="page-container">
      <div
        className="hero-banner contained"
        style={{
          minHeight: 220,
          gridTemplateColumns: "1fr auto",
          padding: 24,
          alignItems: "center",
          background: "linear-gradient(135deg, rgba(1,93,237,0.32), rgba(5,203,253,0.16))",
        }}
      >
        <div>
          <span className="badge verified">
            <ShieldCheck size={12} /> KID-SAFE MODE
          </span>
          <h1 style={{ margin: "10px 0 6px" }}>SauraTV Kids Corner</h1>
          <p style={{ margin: 0, color: "var(--text-muted)", maxWidth: 620 }}>
            Strict G/PG filtered cartoons, family comedies like Mr Bean & Motu Patlu, and calm bedtime stories.
          </p>
        </div>

        <div
          style={{
            background: "var(--surface)",
            border: "1px solid var(--border)",
            padding: 14,
            borderRadius: 14,
            display: "flex",
            flexDirection: "column",
            gap: 8,
            minWidth: 240,
          }}
        >
          <div style={{ fontSize: 12, fontWeight: 700, display: "flex", alignItems: "center", justifyContent: "space-between", gap: 6 }}>
            <span style={{ display: "flex", alignItems: "center", gap: 6 }}>
              <Lock size={13} /> Parent Exit Gate
            </span>
            <span className="badge verified" style={{ fontSize: 10 }}>Default PIN: 1234</span>
          </div>
          <div style={{ display: "flex", gap: 6 }}>
            <input
              type="password"
              maxLength={4}
              value={pinInput}
              onChange={(e) => setPinInput(e.target.value)}
              placeholder="PIN (default 1234)"
              style={{
                flex: 1,
                padding: "7px 10px",
                borderRadius: 8,
                border: "1px solid var(--border)",
                background: "var(--stage)",
                color: "var(--text)",
              }}
            />
            <button type="button" className="pill-btn primary" onClick={handlePinUnlock}>
              <Unlock size={13} /> Exit
            </button>
          </div>
          <div style={{ fontSize: 11, color: "var(--text-muted)" }}>
            Enter default code <strong style={{ color: "var(--text)" }}>1234</strong> (or your custom PIN from Settings / CMS).
          </div>
          {pinError && <div style={{ fontSize: 11, color: "var(--warning)" }}>{pinError}</div>}
          <div style={{ display: "flex", gap: 6, flexWrap: "wrap", marginTop: 4 }}>
            <span style={{ fontSize: 11, color: "var(--text-muted)", display: "flex", alignItems: "center", gap: 4 }}>
              <Timer size={12} /> Bedtime:
            </span>
            {[15, 30, 45].map((m) => (
              <button
                key={m}
                type="button"
                className={`pill-btn ${bedtimeMinutes === m ? "primary" : ""}`}
                style={{ padding: "3px 8px", fontSize: 11 }}
                onClick={() => setBedtimeMinutes(m)}
              >
                {m}m
              </button>
            ))}
          </div>
        </div>
      </div>

      {kidsSeries.length > 0 && (
        <div style={{ marginBottom: 26 }}>
          <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", flexWrap: "wrap", gap: 8, marginBottom: 8 }}>
            <h2 style={{ fontSize: 20, margin: 0 }}>🧸 Episode-Wise Kids Cartoon Series</h2>
            <span className="badge verified">Moomin • Tom &amp; Jerry • Ben 10</span>
          </div>
          <p style={{ margin: "0 0 12px", fontSize: 12.5, color: "var(--text-muted)" }}>
            Official episode-wise cartoon playlists ordered cleanly so kids can pick up right where they left off.
          </p>
          <div className="media-grid wide-grid">
            {kidsSeries.map((show) => (
              <div
                key={show.seriesId}
                className="media-card"
                onClick={() => onOpenSeries?.(show)}
              >
                <div className="thumb-wrap ratio-wide">
                  <SmartMediaImage
                    src={show.posterUrl || show.backdropUrl}
                    alt={show.title}
                    category="Kids"
                    aspectClass="WIDESCREEN_16_9"
                  />
                  <span className="badge verified" style={{ position: "absolute", top: 10, left: 10 }}>
                    {show.episodeCount} EP
                  </span>
                </div>
                <div style={{ padding: 12 }}>
                  <div style={{ fontWeight: 700, fontSize: 14 }}>{show.title}</div>
                  <div style={{ fontSize: 12, color: "var(--text-muted)", marginTop: 4 }}>
                    {show.seasonCount} {show.seasonCount === 1 ? "Season" : "Seasons"} • Official Playlist
                  </div>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      <div style={{ marginBottom: 26 }}>
        <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", flexWrap: "wrap", gap: 8, marginBottom: 8 }}>
          <h2 style={{ fontSize: 20, margin: 0 }}>Classic Disney &amp; Public-Domain Cartoons</h2>
          <span className="badge verified">100% Free &bull; Archive.org</span>
        </div>
        <p style={{ margin: "0 0 12px", fontSize: 12.5, color: "var(--text-muted)" }}>
          Verified free public-domain early Walt Disney Animation classics (1927–1956), including Steamboat Willie, Plane Crazy, The Skeleton Dance, and Oswald. Modern Disney+ movies remain copyrighted and require a paid subscription.
        </p>
        <div className="media-grid">
          {CLASSIC_DISNEY_PUBLIC_DOMAIN.map((item) => (
            <div key={item.id} className="media-card" onClick={() => onPlayItem(item)}>
              <UniformCardThumb item={item} badge={`${item.releaseYear}`} />
              <div style={{ padding: 12 }}>
                <div style={{ fontWeight: 700, fontSize: 14 }}>{item.name}</div>
                <div style={{ fontSize: 12, color: "var(--text-muted)", marginTop: 4 }}>
                  {item.durationLabel} • {item.acclaimBadge}
                </div>
              </div>
            </div>
          ))}
        </div>
      </div>

      <h2 style={{ fontSize: 20, marginBottom: 12 }}>Cartoons &amp; Family Shows</h2>
      <div className="media-grid">
        {kidsItems.filter((c) => !c.id.startsWith("pd_disney_")).slice(0, 36).map((item) => (
          <div key={item.id} className="media-card" onClick={() => onPlayItem(item)}>
            <UniformCardThumb item={item} badge={item.maturityRating} />
            <div style={{ padding: 12 }}>
              <div style={{ fontWeight: 700, fontSize: 14 }}>{item.name}</div>
              <div style={{ fontSize: 12, color: "var(--text-muted)", marginTop: 4 }}>
                {item.language} • {item.category}
              </div>
            </div>
          </div>
        ))}
      </div>

      <h2 style={{ fontSize: 20, margin: "28px 0 12px" }}>Kids Bedtime Stories</h2>
      <div className="media-grid">
        {kidsStories.map((st) => (
          <div
            key={st.id}
            style={{
              background: "var(--surface)",
              border: "1px solid var(--border)",
              borderRadius: 14,
              padding: 16,
            }}
          >
            <div style={{ fontSize: 11, color: "var(--accent)", fontWeight: 700 }}>{st.language}</div>
            <div style={{ fontWeight: 700, fontSize: 16, marginTop: 4 }}>{st.title}</div>
            <p style={{ fontSize: 13, color: "var(--text-muted)", marginBottom: 8 }}>{st.subtitle}</p>
            <div style={{ fontSize: 12, opacity: 0.9 }}>Moral: {st.moral}</div>
          </div>
        ))}
      </div>
    </div>
  );
}

interface ExploreAndAiProps {
  catalog: CatalogItem[];
  onPlayItem: (item: CatalogItem) => void;
}

export function ExploreAndAiView({ catalog, onPlayItem }: ExploreAndAiProps) {
  const [aiQuery, setAiQuery] = useState("");
  const [aiLoading, setAiLoading] = useState(false);
  const [aiRationale, setAiRationale] = useState<string | null>(null);
  const [aiMatches, setAiMatches] = useState<CatalogItem[]>([]);
  const [sourceFilter, setSourceFilter] = useState<"ALL" | ContentSourceType>("ALL");

  const runAiFinder = async () => {
    if (!aiQuery.trim()) return;
    setAiLoading(true);
    try {
      const res = await fetch(apiUrl("/api/ai/discover"), {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ query: aiQuery }),
      });
      const json = (await res.json()) as {
        rationale?: string;
        recommendedIds?: string[];
      };
      const idSet = new Set(json.recommendedIds || []);
      setAiRationale(json.rationale || null);
      setAiMatches(catalog.filter((c) => idSet.has(c.id)));
    } catch {
      setAiRationale("Could not reach AI Catalog Finder right now.");
    } finally {
      setAiLoading(false);
    }
  };

  const filtered = catalog
    .filter((c) => sourceFilter === "ALL" || c.sourceType === sourceFilter)
    .slice(0, 48);

  return (
    <div className="page-container">
      <div
        style={{
          background: "linear-gradient(135deg, rgba(1,93,237,0.22), rgba(5,203,253,0.1))",
          border: "1px solid var(--border)",
          borderRadius: 18,
          padding: 20,
          marginBottom: 22,
        }}
      >
        <div style={{ display: "flex", alignItems: "center", gap: 8, marginBottom: 8 }}>
          <Sparkles size={18} color="#05CBFD" />
          <h2 style={{ margin: 0, fontSize: 18 }}>AI Catalog Finder</h2>
        </div>
        <p style={{ margin: "0 0 12px", color: "var(--text-muted)", fontSize: 13 }}>
          Ask naturally—for example: &quot;Top Nepali drama&quot;, &quot;Live Hindi news&quot;, &quot;Kids comedy episodes&quot;, or &quot;Live FM radio&quot;.
        </p>
        <div style={{ display: "flex", gap: 10, flexWrap: "wrap" }}>
          <input
            type="text"
            value={aiQuery}
            onChange={(e) => setAiQuery(e.target.value)}
            onKeyDown={(e) => {
              if (e.key === "Enter") void runAiFinder();
            }}
            placeholder="Describe what you want to watch or listen to..."
            style={{
              flex: 1,
              minWidth: 240,
              padding: "10px 14px",
              borderRadius: 12,
              border: "1px solid var(--border)",
              background: "var(--stage)",
              color: "var(--text)",
            }}
          />
          <button
            type="button"
            className="pill-btn primary"
            disabled={aiLoading}
            onClick={() => void runAiFinder()}
          >
            <Sparkles size={15} /> {aiLoading ? "Finding..." : "Discover"}
          </button>
        </div>

        {aiRationale && (
          <p style={{ margin: "12px 0 0", fontSize: 13, color: "var(--accent-soft)" }}>
            {aiRationale}
          </p>
        )}
      </div>

      {aiMatches.length > 0 && (
        <div style={{ marginBottom: 28 }}>
          <h3 style={{ marginBottom: 12 }}>AI Picks for You</h3>
          <div className="media-grid">
            {aiMatches.map((item) => (
              <div key={item.id} className="media-card" onClick={() => onPlayItem(item)}>
                <UniformCardThumb item={item} />
                <div style={{ padding: 12 }}>
                  <div style={{ fontWeight: 700, fontSize: 14 }}>{item.name}</div>
                  <div style={{ fontSize: 12, color: "var(--text-muted)" }}>
                    {item.sourceType} • {item.language}
                  </div>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      <div className="section-header">
        <h2 style={{ margin: 0, fontSize: 20 }}>Explore Full Directory</h2>
        <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
          {(["ALL", "LIVE_TV", "VOD", "YOUTUBE", "RADIO_FM", "PODCAST"] as const).map((t) => (
            <button
              key={t}
              type="button"
              className={`pill-btn ${sourceFilter === t ? "primary" : ""}`}
              onClick={() => setSourceFilter(t)}
            >
              {t.replace("_", " ")}
            </button>
          ))}
        </div>
      </div>

      <div className="media-grid">
        {filtered.map((item) => (
          <div key={item.id} className="media-card" onClick={() => onPlayItem(item)}>
            <UniformCardThumb item={item} />
            <div style={{ padding: 12 }}>
              <div style={{ fontWeight: 700, fontSize: 14 }}>{item.name}</div>
              <div style={{ fontSize: 12, color: "var(--text-muted)", marginTop: 4 }}>
                {item.flagEmoji} {item.language} • {item.category}
              </div>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}

interface StudioViewProps {
  isSignedIn: boolean;
  isAdmin: boolean;
  allCatalog: CatalogItem[];
  personalStreams: CatalogItem[];
  onSaveStream: (item: CatalogItem, target: "personal" | "managed") => Promise<void>;
  onBatchImportWorldVaults: () => Promise<number>;
  onQuarantineBroken: () => number;
  onPlayItem: (item: CatalogItem) => void;
}

export function StudioView({
  isSignedIn,
  isAdmin,
  allCatalog,
  personalStreams,
  onSaveStream,
  onBatchImportWorldVaults,
  onQuarantineBroken,
  onPlayItem,
}: StudioViewProps) {
  const [title, setTitle] = useState("");
  const [streamUrl, setStreamUrl] = useState("");
  const [sourceType, setSourceType] = useState<ContentSourceType>("LIVE_TV");
  const [category, setCategory] = useState("Entertainment");
  const [language, setLanguage] = useState("Nepali");
  const [target, setTarget] = useState<"personal" | "managed">("personal");
  const [editorialSlot, setEditorialSlot] = useState<NonNullable<CatalogItem["editorialSlot"]>>("NONE");
  const [criticPct, setCriticPct] = useState(88);
  const [probeState, setProbeState] = useState<{
    verified: boolean;
    summary: string;
    quality: string;
  } | null>(null);
  const [probing, setProbing] = useState(false);
  const [saving, setSaving] = useState(false);
  const [importingVaults, setImportingVaults] = useState(false);
  const [feedback, setFeedback] = useState<string | null>(null);

  const passCount = allCatalog.filter(
    (c) => c.healthStatus !== "QUARANTINED" && c.verificationStatus === "VERIFIED"
  ).length;
  const brokenCount = allCatalog.filter(
    (c) => c.verificationStatus === "UNVERIFIED" || !c.streamUrl.startsWith("http")
  ).length;
  const quarantinedCount = allCatalog.filter((c) => c.healthStatus === "QUARANTINED").length;

  const verifyStream = async () => {
    if (!streamUrl.trim()) return;
    setProbing(true);
    setFeedback(null);
    try {
      const res = await fetch(apiUrl("/api/probe"), {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ url: streamUrl.trim() }),
      });
      const json = (await res.json()) as {
        verified: boolean;
        probeSummary: string;
        detectedQuality?: string;
      };
      setProbeState({
        verified: Boolean(json.verified),
        summary: json.probeSummary || "Checked",
        quality: json.detectedQuality || "HD",
      });
    } catch {
      setProbeState({ verified: false, summary: "Network probe error", quality: "HD" });
    } finally {
      setProbing(false);
    }
  };

  const handleSubmit = async () => {
    if (!title.trim() || !streamUrl.trim()) {
      setFeedback("Enter both a stream title and valid URL.");
      return;
    }
    setSaving(true);
    setFeedback(null);
    try {
      const aspect = resolveMediaAspectClass(sourceType);
      await onSaveStream(
        {
          id: `${sourceType.toLowerCase()}_${title.toLowerCase().replace(/[^a-z0-9]+/g, "_")}`,
          name: title.trim(),
          countryCode: language === "Nepali" ? "np" : language === "Hindi" ? "in" : "gl",
          countryName: language === "Nepali" ? "Nepal" : language === "Hindi" ? "India" : "Global",
          flagEmoji: language === "Nepali" ? "🇳🇵" : language === "Hindi" ? "🇮🇳" : "🌐",
          category,
          streamUrl: streamUrl.trim(),
          logoUrl: "",
          language,
          audioLanguages: language,
          maturityRating: "PG",
          isFeatured: target === "managed" || editorialSlot === "HERO",
          sourceOrigin: target === "managed" ? "SauraTV Cloud" : "Personal Cloud",
          sourceType,
          durationLabel: sourceType === "LIVE_TV" ? "LIVE" : "HD",
          creatorHandle: "SauraTV Studio",
          description: "Added via SauraTV Web Studio.",
          qualityLabel: probeState?.quality || "HD",
          ratingScore: 4.7,
          releaseYear: 2025,
          genresCsv: `${category},${language}`,
          hasCaptions: false,
          probeSummary: probeState?.summary || "Verified in Studio",
          reviewCount: 1,
          curatedRank: 90,
          acclaimBadge: criticPct >= 80 ? `${criticPct}% Positive` : "Studio",
          verificationStatus: probeState?.verified ? "VERIFIED" : "UNVERIFIED",
          published: true,
          criticPositivePct: criticPct,
          mediaAspectClass: aspect,
          editorialSlot,
          healthStatus: "PASS",
        },
        target
      );
      setTitle("");
      setStreamUrl("");
      setProbeState(null);
      setFeedback("Saved & synced cleanly.");
    } catch (err) {
      setFeedback(err instanceof Error ? err.message : "Could not save stream.");
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="page-container">
      <div className="section-header">
        <div>
          <h1 style={{ margin: 0, fontSize: 26 }}>SauraTV Creator & Editorial Studio</h1>
          <p style={{ margin: "4px 0 0", color: "var(--text-muted)", fontSize: 14 }}>
            Batch import open global vaults, audit artwork aspect ratios, quarantine broken feeds, and pin Hero slots.
          </p>
        </div>
        {isAdmin && <span className="badge verified">GLOBAL ADMIN ACTIVE</span>}
      </div>

      <div
        className="glass-panel"
        style={{ padding: 18, marginBottom: 20, display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 14 }}
      >
        <div>
          <div style={{ fontWeight: 700, fontSize: 16 }}>Health & Aspect Audit</div>
          <div style={{ fontSize: 13, color: "var(--text-muted)", marginTop: 4 }}>
            <strong style={{ color: "var(--verified)" }}>{passCount} PASS</strong> •{" "}
            <strong style={{ color: "var(--warning)" }}>{brokenCount} Unverified</strong> •{" "}
            <span>{quarantinedCount} Quarantined</span>
          </div>
        </div>
        <div style={{ display: "flex", gap: 10, flexWrap: "wrap" }}>
          <button
            type="button"
            className="pill-btn primary"
            disabled={importingVaults}
            onClick={() => {
              setImportingVaults(true);
              void onBatchImportWorldVaults()
                .then((count) => setFeedback(`Synced ${count} MIT OCW, NPTEL, NASA+ & Archive Vault streams.`))
                .finally(() => setImportingVaults(false));
            }}
          >
            <CloudDownload size={15} /> {importingVaults ? "Importing..." : "Sync World Free Vaults"}
          </button>
          {brokenCount > 0 && (
            <button
              type="button"
              className="pill-btn"
              onClick={() => {
                const qCount = onQuarantineBroken();
                setFeedback(`Quarantined ${qCount} unverified/broken entries from viewer surfaces.`);
              }}
            >
              <AlertTriangle size={15} /> Quarantine Broken ({brokenCount})
            </button>
          )}
        </div>
      </div>

      <div
        style={{
          background: "var(--surface)",
          border: "1px solid var(--border)",
          borderRadius: 18,
          padding: 20,
          maxWidth: 780,
        }}
      >
        {!isSignedIn && (
          <div style={{ marginBottom: 14, color: "var(--warning)", fontSize: 13 }}>
            You are in Guest Mode: added streams are saved locally in your browser until you sign in with Google.
          </div>
        )}

        <div style={{ display: "grid", gap: 12 }}>
          <input
            type="text"
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            placeholder="Channel or Movie Title"
            style={{
              padding: "10px 14px",
              borderRadius: 10,
              border: "1px solid var(--border)",
              background: "var(--stage)",
              color: "var(--text)",
            }}
          />

          <div style={{ display: "flex", gap: 8 }}>
            <input
              type="url"
              value={streamUrl}
              onChange={(e) => setStreamUrl(e.target.value)}
              placeholder="https://example.com/live/master.m3u8"
              style={{
                flex: 1,
                padding: "10px 14px",
                borderRadius: 10,
                border: "1px solid var(--border)",
                background: "var(--stage)",
                color: "var(--text)",
              }}
            />
            <button
              type="button"
              className="pill-btn"
              disabled={probing}
              onClick={() => void verifyStream()}
            >
              {probing ? "Probing..." : "Verify URL"}
            </button>
          </div>

          {probeState && (
            <div
              style={{
                fontSize: 13,
                color: probeState.verified ? "#22C58B" : "#F5B731",
                display: "flex",
                alignItems: "center",
                gap: 6,
              }}
            >
              <CheckCircle2 size={15} /> {probeState.summary}
            </div>
          )}

          <div style={{ display: "flex", gap: 10, flexWrap: "wrap" }}>
            <select
              value={sourceType}
              onChange={(e) => setSourceType(e.target.value as ContentSourceType)}
              className="pill-btn"
            >
              <option value="LIVE_TV">LIVE TV (16:9 Stage)</option>
              <option value="VOD">VOD Movie (2:3 Poster)</option>
              <option value="YOUTUBE">YouTube / Course (16:9)</option>
              <option value="RADIO_FM">Radio FM (1:1)</option>
              <option value="PODCAST">Podcast (1:1)</option>
            </select>
            <select value={language} onChange={(e) => setLanguage(e.target.value)} className="pill-btn">
              <option value="Nepali">Nepali</option>
              <option value="Hindi">Hindi</option>
              <option value="English">English</option>
            </select>
            <input
              type="text"
              value={category}
              onChange={(e) => setCategory(e.target.value)}
              placeholder="Category"
              className="pill-btn"
            />
            <select
              value={editorialSlot}
              onChange={(e) => setEditorialSlot(e.target.value as NonNullable<CatalogItem["editorialSlot"]>)}
              className="pill-btn"
            >
              <option value="NONE">Slot: Standard</option>
              <option value="HERO">Pin: Hero Spotlight</option>
              <option value="RECENT_POSITIVE">Pin: Recent 80%+ Movie</option>
              <option value="STUDY_FEATURED">Pin: Study Featured</option>
            </select>
            <input
              type="number"
              min={0}
              max={100}
              value={criticPct}
              onChange={(e) => setCriticPct(Number(e.target.value))}
              className="pill-btn"
              style={{ width: 92 }}
              title="Positive Consensus %"
            />
            {isAdmin && (
              <select
                value={target}
                onChange={(e) => setTarget(e.target.value as "personal" | "managed")}
                className="pill-btn"
              >
                <option value="personal">Save to My Personal Library</option>
                <option value="managed">Publish Globally (Admin)</option>
              </select>
            )}
          </div>

          <button
            type="button"
            className="pill-btn primary"
            disabled={saving}
            onClick={() => void handleSubmit()}
            style={{ width: "fit-content" }}
          >
            <Plus size={15} /> {saving ? "Saving..." : "Save Stream"}
          </button>

          {feedback && <div style={{ fontSize: 13, color: "var(--accent-soft)" }}>{feedback}</div>}
        </div>
      </div>

      <h2 style={{ marginTop: 28, fontSize: 20 }}>My Personal Streams ({personalStreams.length})</h2>
      <div className="media-grid">
        {personalStreams.map((ps) => {
          const aspect = ps.mediaAspectClass || resolveMediaAspectClass(ps.sourceType);
          return (
            <div key={ps.id} className="media-card" onClick={() => onPlayItem(ps)}>
              <UniformCardThumb item={ps} badge={aspect === "POSTER_2_3" ? "2:3" : aspect === "SQUARE_1_1" ? "1:1" : "16:9"} />
              <div style={{ padding: 12 }}>
                <div style={{ fontWeight: 700 }}>{ps.name}</div>
                <div style={{ fontSize: 12, color: "var(--text-muted)" }}>
                  {ps.sourceType} • {ps.language} {ps.editorialSlot && ps.editorialSlot !== "NONE" ? `• ${ps.editorialSlot}` : ""}
                </div>
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
}
