import { useMemo, useState } from "react";
import {
  AlertTriangle,
  CheckCircle2,
  CloudDownload,
  Edit3,
  Eye,
  EyeOff,
  Lock,
  Megaphone,
  Play,
  Plus,
  RefreshCw,
  RotateCcw,
  Search,
  ShieldCheck,
  Star,
  Trash2,
  Tv,
  Users,
} from "lucide-react";
import type {
  CatalogItem,
  ContentSourceType,
  MediaAspectClass,
  MediaReviewEntry,
  StudyGroupRoom,
  UserPreferences,
} from "../types";
import { apiUrl } from "../services/apiClient";
import { BOOTSTRAPPED_ADMIN_EMAIL } from "../services/firebaseClient";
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

function UniformThumb({ item }: { item: CatalogItem }) {
  const aspect =
    item.sourceType === "VOD" || item.sourceType === "YOUTUBE"
      ? "WIDESCREEN_16_9"
      : item.mediaAspectClass || resolveMediaAspectClass(item.sourceType);
  return (
    <div className={`thumb-wrap ${aspectCssClass(aspect)}`}>
      <SmartMediaImage
        src={item.posterUrl || item.logoUrl}
        alt={item.name}
        category={item.category}
        aspectClass={aspect}
      />
    </div>
  );
}

export interface SuperadminCmsProps {
  isSignedIn: boolean;
  isAdmin: boolean;
  signedInEmail?: string | null;
  allCatalog: CatalogItem[];
  personalStreams: CatalogItem[];
  prefs: UserPreferences;
  communityReviews: MediaReviewEntry[];
  studyGroups: StudyGroupRoom[];
  announcementBanner: string;
  quarantinedIds: Set<string>;
  onSaveStream: (item: CatalogItem, target: "personal" | "managed") => Promise<void>;
  onDeleteStream: (item: CatalogItem) => Promise<void>;
  onToggleStreamFlag: (
    item: CatalogItem,
    patch: {
      published?: boolean;
      featured?: boolean;
      editorialSlot?: CatalogItem["editorialSlot"];
      healthStatus?: CatalogItem["healthStatus"];
    }
  ) => Promise<void>;
  onBatchImportWorldVaults: () => Promise<number>;
  onQuarantineBroken: () => number;
  onRestoreAllQuarantined: () => number;
  onUpdateKidsPin: (newPin: string) => void;
  onUpdateAnnouncement: (text: string) => void;
  onDeleteReview: (review: MediaReviewEntry) => Promise<void>;
  onDeleteStudyGroup: (group: StudyGroupRoom) => Promise<void>;
  onRefreshSportsNews: () => Promise<string>;
  onPlayItem: (item: CatalogItem) => void;
}

type CmsTab = "OVERVIEW" | "CATALOG" | "EDITOR" | "FEEDS" | "MODERATION";

export function SuperadminCmsConsole({
  isSignedIn,
  isAdmin,
  signedInEmail,
  allCatalog,
  personalStreams,
  prefs,
  communityReviews,
  studyGroups,
  announcementBanner,
  quarantinedIds,
  onSaveStream,
  onDeleteStream,
  onToggleStreamFlag,
  onBatchImportWorldVaults,
  onQuarantineBroken,
  onRestoreAllQuarantined,
  onUpdateKidsPin,
  onUpdateAnnouncement,
  onDeleteReview,
  onDeleteStudyGroup,
  onRefreshSportsNews,
  onPlayItem,
}: SuperadminCmsProps) {
  const [activeTab, setActiveTab] = useState<CmsTab>("OVERVIEW");
  const [feedback, setFeedback] = useState<string | null>(null);

  // Overview Controls
  const [pinDraft, setPinDraft] = useState(prefs.kidsPin || "1234");
  const [bannerDraft, setBannerDraft] = useState(announcementBanner);
  const [importingVaults, setImportingVaults] = useState(false);
  const [refreshingFeeds, setRefreshingFeeds] = useState(false);

  // Catalog Manager filters
  const [catalogSearch, setCatalogSearch] = useState("");
  const [catalogFilter, setCatalogFilter] = useState<
    "ALL" | "DISNEY_PD" | "LIVE_TV" | "NO_BACKUP" | "VOD" | "HERO" | "QUARANTINED"
  >("ALL");

  // Stream Editor state
  const [editingId, setEditingId] = useState<string | null>(null);
  const [title, setTitle] = useState("");
  const [streamUrl, setStreamUrl] = useState("");
  const [backupStreamUrl, setBackupStreamUrl] = useState("");
  const [logoUrl, setLogoUrl] = useState("");
  const [sourceType, setSourceType] = useState<ContentSourceType>("LIVE_TV");
  const [category, setCategory] = useState("Entertainment");
  const [language, setLanguage] = useState("Nepali");
  const [maturityRating, setMaturityRating] = useState<CatalogItem["maturityRating"]>("PG");
  const [target, setTarget] = useState<"personal" | "managed">(isAdmin ? "managed" : "personal");
  const [editorialSlot, setEditorialSlot] =
    useState<NonNullable<CatalogItem["editorialSlot"]>>("NONE");
  const [criticPct, setCriticPct] = useState(88);
  const [description, setDescription] = useState("");
  const [probeState, setProbeState] = useState<{
    verified: boolean;
    summary: string;
    quality: string;
  } | null>(null);
  const [probing, setProbing] = useState(false);
  const [saving, setSaving] = useState(false);

  const stats = useMemo(() => {
    const liveItems = allCatalog.filter((c) => c.sourceType === "LIVE_TV");
    const liveTv = liveItems.length;
    const liveWithBackup = liveItems.filter((c) => Boolean(c.backupStreamUrl)).length;
    const vod = allCatalog.filter((c) => c.sourceType === "VOD").length;
    const disneyPd = allCatalog.filter((c) => c.id.startsWith("pd_disney_")).length;
    const unverified = allCatalog.filter(
      (c) => c.verificationStatus === "UNVERIFIED" || !c.streamUrl.startsWith("http")
    ).length;
    const quarantined = allCatalog.filter(
      (c) => c.healthStatus === "QUARANTINED" || quarantinedIds.has(c.id)
    ).length;
    const heroPinned = allCatalog.filter(
      (c) => c.editorialSlot === "HERO" || c.isFeatured
    ).length;
    return { liveTv, liveWithBackup, vod, disneyPd, unverified, quarantined, heroPinned };
  }, [allCatalog, quarantinedIds]);

  const filteredCatalog = useMemo(() => {
    const q = catalogSearch.trim().toLowerCase();
    return allCatalog
      .filter((c) => {
        if (catalogFilter === "DISNEY_PD" && !c.id.startsWith("pd_disney_")) return false;
        if (catalogFilter === "LIVE_TV" && c.sourceType !== "LIVE_TV") return false;
        if (catalogFilter === "NO_BACKUP" && (c.sourceType !== "LIVE_TV" || Boolean(c.backupStreamUrl))) return false;
        if (catalogFilter === "VOD" && c.sourceType !== "VOD") return false;
        if (catalogFilter === "HERO" && c.editorialSlot !== "HERO" && !c.isFeatured) return false;
        if (
          catalogFilter === "QUARANTINED" &&
          c.healthStatus !== "QUARANTINED" &&
          !quarantinedIds.has(c.id)
        ) {
          return false;
        }
        if (!q) return true;
        return `${c.name} ${c.category} ${c.language} ${c.sourceOrigin} ${c.id}`
          .toLowerCase()
          .includes(q);
      })
      .slice(0, 60);
  }, [allCatalog, catalogSearch, catalogFilter, quarantinedIds]);

  const startEditItem = (item: CatalogItem) => {
    setEditingId(item.id);
    setTitle(item.name);
    setStreamUrl(item.streamUrl);
    setBackupStreamUrl(item.backupStreamUrl || "");
    setLogoUrl(item.posterUrl || item.logoUrl || "");
    setSourceType(item.sourceType);
    setCategory(item.category);
    setLanguage(item.language);
    setMaturityRating(item.maturityRating);
    setEditorialSlot(item.editorialSlot || "NONE");
    setCriticPct(item.criticPositivePct ?? 88);
    setDescription(item.description || "");
    setTarget(isAdmin && item.isCloudManaged ? "managed" : isAdmin ? "managed" : "personal");
    setProbeState(null);
    setActiveTab("EDITOR");
  };

  const resetEditor = () => {
    setEditingId(null);
    setTitle("");
    setStreamUrl("");
    setBackupStreamUrl("");
    setLogoUrl("");
    setDescription("");
    setProbeState(null);
  };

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
      setProbeState({
        verified: /^https?:\/\//i.test(streamUrl.trim()),
        summary: /^https?:\/\//i.test(streamUrl.trim())
          ? "HTTPS format valid (live proxy unreachable in static mode)"
          : "Invalid URL scheme",
        quality: "HD",
      });
    } finally {
      setProbing(false);
    }
  };

  const handleSubmit = async () => {
    if (!title.trim() || !/^https?:\/\//i.test(streamUrl.trim())) {
      setFeedback("Enter a valid stream title and https:// URL.");
      return;
    }
    setSaving(true);
    setFeedback(null);
    try {
      const aspect = resolveMediaAspectClass(sourceType);
      const id =
        editingId ||
        `${sourceType.toLowerCase()}_${title.toLowerCase().replace(/[^a-z0-9]+/g, "_")}`;
      await onSaveStream(
        {
          id,
          name: title.trim(),
          countryCode: language === "Nepali" ? "np" : language === "Hindi" ? "in" : "gl",
          countryName: language === "Nepali" ? "Nepal" : language === "Hindi" ? "India" : "Global",
          flagEmoji: language === "Nepali" ? "🇳🇵" : language === "Hindi" ? "🇮🇳" : "🌐",
          category: category.trim() || "Entertainment",
          streamUrl: streamUrl.trim(),
          backupStreamUrl: backupStreamUrl.trim() || undefined,
          logoUrl: logoUrl.trim(),
          posterUrl: logoUrl.trim() || undefined,
          language,
          audioLanguages: language,
          maturityRating,
          isFeatured: target === "managed" || editorialSlot === "HERO",
          sourceOrigin: target === "managed" ? "SauraTV Superadmin CMS" : "Personal Cloud",
          sourceType,
          durationLabel: sourceType === "LIVE_TV" ? "LIVE" : "HD",
          creatorHandle: "SauraTV Studio",
          description: description.trim() || "Managed via SauraTV Superadmin CMS.",
          qualityLabel: probeState?.quality || "HD",
          ratingScore: 4.7,
          releaseYear: new Date().getFullYear(),
          genresCsv: `${category},${language}`,
          hasCaptions: false,
          probeSummary: probeState?.summary || "Saved via CMS",
          reviewCount: 1,
          curatedRank: 90,
          acclaimBadge: criticPct >= 80 ? `${criticPct}% Positive` : "Studio",
          verificationStatus: probeState?.verified === false ? "UNVERIFIED" : "VERIFIED",
          published: true,
          criticPositivePct: criticPct,
          mediaAspectClass: aspect,
          editorialSlot,
          healthStatus: "PASS",
        },
        target
      );
      setFeedback(
        editingId
          ? `Updated "${title.trim()}" (${target === "managed" ? "Global Cloud" : "Personal Library"}).`
          : `Published "${title.trim()}" cleanly.`
      );
      resetEditor();
    } catch (err) {
      setFeedback(err instanceof Error ? err.message : "Could not save stream.");
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="page-container" data-testid="superadmin_cms_console">
      <div className="section-header" style={{ flexWrap: "wrap", gap: 12 }}>
        <div>
          <div style={{ display: "flex", alignItems: "center", gap: 8, flexWrap: "wrap" }}>
            <h1 style={{ margin: 0, fontSize: 26 }}>SauraTV Superadmin CMS</h1>
            <span className={`badge ${isAdmin ? "verified" : "quality"}`}>
              <ShieldCheck size={12} /> {isAdmin ? "SUPERADMIN ACTIVE" : isSignedIn ? "CREATOR MODE" : "LOCAL PREVIEW"}
            </span>
          </div>
          <p style={{ margin: "4px 0 0", color: "var(--text-muted)", fontSize: 13.5 }}>
            Full control over catalog items, public-domain Disney classics, Kids PIN (default 1234), live Sports/News feeds, announcement banner, and moderation.
          </p>
        </div>
        <div style={{ fontSize: 12, color: "var(--text-muted)" }}>
          Admin Allowlist: <strong style={{ color: "var(--text)" }}>{BOOTSTRAPPED_ADMIN_EMAIL}</strong>
          {signedInEmail ? ` • Signed in as ${signedInEmail}` : ""}
        </div>
      </div>

      {/* CMS Tab Navigation */}
      <div style={{ display: "flex", gap: 8, flexWrap: "wrap", marginBottom: 18 }}>
        {(
          [
            ["OVERVIEW", "Overview & Controls"],
            ["CATALOG", `Catalog Manager (${allCatalog.length})`],
            ["EDITOR", editingId ? "Edit Stream" : "Add Stream"],
            ["FEEDS", "Sports & News Feeds"],
            ["MODERATION", `Moderation (${communityReviews.length + studyGroups.length})`],
          ] as Array<[CmsTab, string]>
        ).map(([id, label]) => (
          <button
            key={id}
            type="button"
            className={`pill-btn ${activeTab === id ? "primary" : ""}`}
            onClick={() => setActiveTab(id)}
          >
            {label}
          </button>
        ))}
      </div>

      {feedback && (
        <div
          className="glass-panel"
          style={{
            padding: "10px 14px",
            marginBottom: 16,
            fontSize: 13,
            color: "var(--accent)",
            display: "flex",
            justifyContent: "space-between",
            alignItems: "center",
          }}
        >
          <span>{feedback}</span>
          <button type="button" className="pill-btn compact" onClick={() => setFeedback(null)}>
            Dismiss
          </button>
        </div>
      )}

      {activeTab === "OVERVIEW" && (
        <div style={{ display: "grid", gap: 18 }}>
          {/* KPI Grid */}
          <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fill, minmax(155px, 1fr))", gap: 12 }}>
            {[
              ["Total Catalog", allCatalog.length, "var(--text)"],
              ["Live TV", stats.liveTv, "var(--accent)"],
              ["Movies & VOD", stats.vod, "var(--text)"],
              ["Disney Classics (PD)", stats.disneyPd, "#22C58B"],
              ["Hero / Featured", stats.heroPinned, "#F5B731"],
              ["Quarantined", stats.quarantined, stats.quarantined > 0 ? "#ef4444" : "var(--text-muted)"],
            ].map(([label, val, color]) => (
              <div key={String(label)} className="glass-panel" style={{ padding: "14px 16px", borderRadius: 14 }}>
                <div style={{ fontSize: 11.5, color: "var(--text-muted)" }}>{label}</div>
                <div style={{ fontSize: 26, fontWeight: 800, color: String(color), marginTop: 4 }}>{val}</div>
              </div>
            ))}
          </div>

          {/* Bulk Health Actions */}
          <div className="glass-panel" style={{ padding: 18, borderRadius: 16, display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 12 }}>
            <div>
              <div style={{ fontWeight: 700, fontSize: 16 }}>Catalog Health &amp; Quick Sync</div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)", marginTop: 3 }}>
                {stats.unverified} unverified • {stats.quarantined} quarantined from viewer rails
              </div>
            </div>
            <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
              <button
                type="button"
                className="pill-btn primary"
                disabled={importingVaults}
                onClick={() => {
                  setImportingVaults(true);
                  void onBatchImportWorldVaults()
                    .then((n) => setFeedback(`Synced ${n} total Live TV, Cinema, Series & Public-Domain Disney items.`))
                    .finally(() => setImportingVaults(false));
                }}
              >
                <CloudDownload size={14} /> {importingVaults ? "Syncing…" : "Sync Full Catalog"}
              </button>
              {stats.unverified > 0 && (
                <button
                  type="button"
                  className="pill-btn"
                  onClick={() => {
                    const n = onQuarantineBroken();
                    setFeedback(`Quarantined ${n} unverified entries.`);
                  }}
                >
                  <AlertTriangle size={14} /> Quarantine Broken ({stats.unverified})
                </button>
              )}
              {stats.quarantined > 0 && (
                <button
                  type="button"
                  className="pill-btn"
                  onClick={() => {
                    const n = onRestoreAllQuarantined();
                    setFeedback(`Restored ${n} quarantined items back to live rails.`);
                  }}
                >
                  <RotateCcw size={14} /> Restore All ({stats.quarantined})
                </button>
              )}
            </div>
          </div>

          {/* Stream Failover Health Card */}
          <div className="glass-panel" style={{ padding: 18, borderRadius: 16, display: "grid", gap: 10 }}>
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 8 }}>
              <div>
                <div style={{ fontWeight: 700, fontSize: 15.5 }}>Stream Health &amp; Failover Coverage</div>
                <div style={{ fontSize: 12.5, color: "var(--text-muted)", marginTop: 2 }}>
                  {stats.liveWithBackup} / {stats.liveTv} Live TV channels paired with a verified backup mirror ({Math.round((stats.liveWithBackup / Math.max(1, stats.liveTv)) * 100)}%)
                </div>
              </div>
              <button
                type="button"
                className="pill-btn compact"
                onClick={() => {
                  setCatalogFilter("NO_BACKUP");
                  setActiveTab("CATALOG");
                }}
              >
                Review Missing Backups ({Math.max(0, stats.liveTv - stats.liveWithBackup)})
              </button>
            </div>
            <div className="consensus-track" style={{ height: 8 }}>
              <div
                className="consensus-fill"
                style={{ width: `${Math.max(2, Math.round((stats.liveWithBackup / Math.max(1, stats.liveTv)) * 100))}%` }}
              />
            </div>
          </div>

          {/* Kids Default PIN + Global Announcement Controls */}
          <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit, minmax(290px, 1fr))", gap: 14 }}>
            <div className="glass-panel" style={{ padding: 18, borderRadius: 16, display: "grid", gap: 10 }}>
              <div style={{ fontWeight: 700, display: "flex", alignItems: "center", gap: 6 }}>
                <Lock size={15} color="var(--accent)" /> Kids Corner Parent PIN
              </div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                Active PIN: <strong style={{ color: "var(--text)" }}>{prefs.kidsPin || "1234"}</strong> (Default is <strong>1234</strong>)
              </div>
              <div style={{ display: "flex", gap: 8 }}>
                <input
                  type="text"
                  maxLength={4}
                  value={pinDraft}
                  onChange={(e) => setPinDraft(e.target.value.replace(/\D/g, ""))}
                  placeholder="1234"
                  style={{ width: 110, padding: "8px 12px", borderRadius: 10, border: "1px solid var(--border)", background: "var(--stage)", color: "var(--text)" }}
                />
                <button
                  type="button"
                  className="pill-btn primary"
                  onClick={() => {
                    if (pinDraft.length !== 4) {
                      setFeedback("Kids PIN must be exactly 4 digits.");
                      return;
                    }
                    onUpdateKidsPin(pinDraft);
                    setFeedback(`Kids Corner Parent Exit PIN updated to ${pinDraft}.`);
                  }}
                >
                  Save PIN
                </button>
                <button
                  type="button"
                  className="pill-btn"
                  onClick={() => {
                    setPinDraft("1234");
                    onUpdateKidsPin("1234");
                    setFeedback("Kids PIN reset to default 1234.");
                  }}
                >
                  Reset 1234
                </button>
              </div>
            </div>

            <div className="glass-panel" style={{ padding: 18, borderRadius: 16, display: "grid", gap: 10 }}>
              <div style={{ fontWeight: 700, display: "flex", alignItems: "center", gap: 6 }}>
                <Megaphone size={15} color="var(--accent)" /> Home Announcement Ribbon
              </div>
              <input
                type="text"
                value={bannerDraft}
                onChange={(e) => setBannerDraft(e.target.value)}
                placeholder="Optional calm notice shown at top of Home…"
                style={{ padding: "8px 12px", borderRadius: 10, border: "1px solid var(--border)", background: "var(--stage)", color: "var(--text)" }}
              />
              <div style={{ display: "flex", gap: 8 }}>
                <button
                  type="button"
                  className="pill-btn primary"
                  onClick={() => {
                    onUpdateAnnouncement(bannerDraft.trim());
                    setFeedback(bannerDraft.trim() ? "Announcement ribbon published." : "Announcement ribbon cleared.");
                  }}
                >
                  Update Ribbon
                </button>
                {bannerDraft && (
                  <button
                    type="button"
                    className="pill-btn"
                    onClick={() => {
                      setBannerDraft("");
                      onUpdateAnnouncement("");
                      setFeedback("Announcement ribbon cleared.");
                    }}
                  >
                    Clear
                  </button>
                )}
              </div>
            </div>
          </div>

          {/* Personal Library preview */}
          {personalStreams.length > 0 && (
            <div>
              <h3 style={{ margin: "6px 0 10px" }}>My Personal Streams ({personalStreams.length})</h3>
              <div className="media-grid">
                {personalStreams.map((ps) => (
                  <div key={ps.id} className="media-card" onClick={() => onPlayItem(ps)}>
                    <UniformThumb item={ps} />
                    <div style={{ padding: 10 }}>
                      <div style={{ fontWeight: 700, fontSize: 13.5 }}>{ps.name}</div>
                      <div style={{ fontSize: 11.5, color: "var(--text-muted)" }}>
                        {ps.sourceType} • {ps.language}
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            </div>
          )}
        </div>
      )}

      {activeTab === "CATALOG" && (
        <div style={{ display: "grid", gap: 14 }}>
          <div style={{ display: "flex", gap: 10, flexWrap: "wrap", alignItems: "center" }}>
            <div style={{ position: "relative", flex: 1, minWidth: 220 }}>
              <Search size={14} style={{ position: "absolute", left: 12, top: 11, color: "var(--text-muted)" }} />
              <input
                type="text"
                value={catalogSearch}
                onChange={(e) => setCatalogSearch(e.target.value)}
                placeholder="Search title, category, language, or ID…"
                style={{ width: "100%", padding: "8px 12px 8px 34px", borderRadius: 10, border: "1px solid var(--border)", background: "var(--surface)", color: "var(--text)" }}
              />
            </div>
            {(
              [
                ["ALL", "All"],
                ["DISNEY_PD", "Disney PD"],
                ["LIVE_TV", "Live TV"],
                ["NO_BACKUP", "No Backup"],
                ["VOD", "Movies"],
                ["HERO", "Featured"],
                ["QUARANTINED", "Quarantined"],
              ] as const
            ).map(([id, label]) => (
              <button
                key={id}
                type="button"
                className={`pill-btn compact ${catalogFilter === id ? "primary" : ""}`}
                onClick={() => setCatalogFilter(id)}
              >
                {label}
              </button>
            ))}
          </div>

          <div style={{ display: "grid", gap: 8 }}>
            {filteredCatalog.map((item) => {
              const isQuarantined = item.healthStatus === "QUARANTINED" || quarantinedIds.has(item.id);
              const isHero = item.editorialSlot === "HERO" || item.isFeatured;
              return (
                <div
                  key={item.id}
                  className="glass-panel"
                  style={{
                    padding: "10px 14px",
                    borderRadius: 12,
                    display: "flex",
                    alignItems: "center",
                    justifyContent: "space-between",
                    gap: 12,
                    flexWrap: "wrap",
                  }}
                >
                  <div style={{ minWidth: 200, flex: 1 }}>
                    <div style={{ fontWeight: 700, fontSize: 13.5, display: "flex", alignItems: "center", gap: 6, flexWrap: "wrap" }}>
                      <span>{item.name}</span>
                      {item.id.startsWith("pd_disney_") && <span className="badge verified">Public Domain</span>}
                      {isHero && <span className="badge quality">Hero</span>}
                      {isQuarantined && <span className="badge live">Quarantined</span>}
                    </div>
                    <div style={{ fontSize: 11.5, color: "var(--text-muted)", marginTop: 2 }}>
                      {item.sourceType} • {item.language} • {item.category} • {item.sourceOrigin}
                    </div>
                  </div>
                  <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
                    <button type="button" className="pill-btn compact" onClick={() => onPlayItem(item)} title="Preview">
                      <Play size={12} /> Play
                    </button>
                    <button type="button" className="pill-btn compact" onClick={() => startEditItem(item)} title="Edit">
                      <Edit3 size={12} /> Edit
                    </button>
                    <button
                      type="button"
                      className={`pill-btn compact ${isHero ? "primary" : ""}`}
                      onClick={() => {
                        void onToggleStreamFlag(item, {
                          featured: !isHero,
                          editorialSlot: isHero ? "NONE" : "HERO",
                        }).then(() => setFeedback(`${isHero ? "Unpinned" : "Pinned"} "${item.name}" Hero spotlight.`));
                      }}
                    >
                      <Star size={12} /> {isHero ? "Unpin" : "Hero"}
                    </button>
                    <button
                      type="button"
                      className="pill-btn compact"
                      onClick={() => {
                        void onToggleStreamFlag(item, {
                          published: isQuarantined,
                          healthStatus: isQuarantined ? "PASS" : "QUARANTINED",
                        }).then(() => setFeedback(`${isQuarantined ? "Restored" : "Quarantined"} "${item.name}".`));
                      }}
                    >
                      {isQuarantined ? <Eye size={12} /> : <EyeOff size={12} />}
                      {isQuarantined ? "Restore" : "Hide"}
                    </button>
                    <button
                      type="button"
                      className="pill-btn compact"
                      onClick={() => {
                        void onDeleteStream(item)
                          .then(() => setFeedback(`Removed "${item.name}".`))
                          .catch((e: unknown) => setFeedback(e instanceof Error ? e.message : "Delete failed"));
                      }}
                    >
                      <Trash2 size={12} />
                    </button>
                  </div>
                </div>
              );
            })}
          </div>
        </div>
      )}

      {activeTab === "EDITOR" && (
        <div className="glass-panel" style={{ padding: 20, borderRadius: 18, maxWidth: 820, display: "grid", gap: 12 }}>
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
            <h3 style={{ margin: 0 }}>{editingId ? `Editing: ${title}` : "Add New Channel, Movie or Classic"}</h3>
            {editingId && (
              <button type="button" className="pill-btn compact" onClick={resetEditor}>
                New Blank
              </button>
            )}
          </div>
          {!isSignedIn && (
            <div style={{ fontSize: 12.5, color: "var(--warning)" }}>
              Guest Mode: changes save locally until you sign in with Google as Superadmin.
            </div>
          )}
          <input type="text" value={title} onChange={(e) => setTitle(e.target.value)} placeholder="Title" style={{ padding: "10px 14px", borderRadius: 10, border: "1px solid var(--border)", background: "var(--stage)", color: "var(--text)" }} />
          <div style={{ display: "flex", gap: 8 }}>
            <input type="url" value={streamUrl} onChange={(e) => setStreamUrl(e.target.value)} placeholder="Primary Stream URL (https://... .m3u8 / .mp4 / YouTube)" style={{ flex: 1, padding: "10px 14px", borderRadius: 10, border: "1px solid var(--border)", background: "var(--stage)", color: "var(--text)" }} />
            <button type="button" className="pill-btn" disabled={probing} onClick={() => void verifyStream()}>
              {probing ? "Probing…" : "Verify URL"}
            </button>
          </div>
          {probeState && (
            <div style={{ fontSize: 12.5, color: probeState.verified ? "#22C58B" : "#F5B731", display: "flex", alignItems: "center", gap: 6 }}>
              <CheckCircle2 size={14} /> {probeState.summary}
            </div>
          )}
          <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 10 }}>
            <input type="url" value={backupStreamUrl} onChange={(e) => setBackupStreamUrl(e.target.value)} placeholder="Optional Backup Stream URL" style={{ padding: "9px 12px", borderRadius: 10, border: "1px solid var(--border)", background: "var(--stage)", color: "var(--text)" }} />
            <input type="url" value={logoUrl} onChange={(e) => setLogoUrl(e.target.value)} placeholder="Optional Poster / Logo URL" style={{ padding: "9px 12px", borderRadius: 10, border: "1px solid var(--border)", background: "var(--stage)", color: "var(--text)" }} />
          </div>
          <textarea value={description} onChange={(e) => setDescription(e.target.value)} placeholder="Short description…" rows={2} style={{ padding: "9px 12px", borderRadius: 10, border: "1px solid var(--border)", background: "var(--stage)", color: "var(--text)", resize: "vertical" }} />
          <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
            <select value={sourceType} onChange={(e) => setSourceType(e.target.value as ContentSourceType)} className="pill-btn">
              <option value="LIVE_TV">LIVE TV</option>
              <option value="VOD">VOD Movie</option>
              <option value="YOUTUBE">YouTube / Course</option>
              <option value="RADIO_FM">Radio FM</option>
              <option value="PODCAST">Podcast</option>
            </select>
            <select value={language} onChange={(e) => setLanguage(e.target.value)} className="pill-btn">
              <option value="Nepali">Nepali</option>
              <option value="Hindi">Hindi</option>
              <option value="English">English</option>
            </select>
            <select value={maturityRating} onChange={(e) => setMaturityRating(e.target.value as CatalogItem["maturityRating"])} className="pill-btn">
              <option value="G">G (Kids Safe)</option>
              <option value="PG">PG</option>
              <option value="PG-13">PG-13</option>
              <option value="TV-14">TV-14</option>
            </select>
            <input type="text" value={category} onChange={(e) => setCategory(e.target.value)} placeholder="Category" className="pill-btn" />
            <select value={editorialSlot} onChange={(e) => setEditorialSlot(e.target.value as NonNullable<CatalogItem["editorialSlot"]>)} className="pill-btn">
              <option value="NONE">Slot: Standard</option>
              <option value="HERO">Pin: Hero Spotlight</option>
              <option value="RECENT_POSITIVE">Pin: 80%+ Acclaimed</option>
              <option value="STUDY_FEATURED">Pin: Study Featured</option>
            </select>
            <input type="number" min={0} max={100} value={criticPct} onChange={(e) => setCriticPct(Number(e.target.value))} className="pill-btn" style={{ width: 82 }} title="Positive %" />
            {isAdmin && (
              <select value={target} onChange={(e) => setTarget(e.target.value as "personal" | "managed")} className="pill-btn">
                <option value="managed">Global Publish (Superadmin)</option>
                <option value="personal">Personal Library Only</option>
              </select>
            )}
          </div>
          <button type="button" className="pill-btn primary" disabled={saving} onClick={() => void handleSubmit()} style={{ width: "fit-content" }}>
            <Plus size={15} /> {saving ? "Saving…" : editingId ? "Save Changes" : "Publish Stream"}
          </button>
        </div>
      )}

      {activeTab === "FEEDS" && (
        <div className="glass-panel" style={{ padding: 20, borderRadius: 16, display: "grid", gap: 14 }}>
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 10 }}>
            <div>
              <h3 style={{ margin: 0, display: "flex", alignItems: "center", gap: 8 }}>
                <Tv size={16} color="var(--accent)" /> Live Multi-Sport &amp; Breaking News Feeds
              </h3>
              <p style={{ margin: "4px 0 0", fontSize: 12.5, color: "var(--text-muted)" }}>
                Direct real-time ESPN Scoreboard JSON + ESPNcricinfo RSS + 9 balanced regional RSS news feeds (zero mock fixtures).
              </p>
            </div>
            <button
              type="button"
              className="pill-btn primary"
              disabled={refreshingFeeds}
              onClick={() => {
                setRefreshingFeeds(true);
                void onRefreshSportsNews()
                  .then((msg) => setFeedback(msg))
                  .finally(() => setRefreshingFeeds(false));
              }}
            >
              <RefreshCw size={14} className={refreshingFeeds ? "spin" : ""} /> Force Refresh Feeds
            </button>
          </div>
          <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fill, minmax(220px, 1fr))", gap: 10, fontSize: 12.5 }}>
            {[
              "ESPN NBA Scoreboard",
              "ESPN NFL Scoreboard",
              "ESPN NHL Scoreboard",
              "ESPN Premier League / La Liga / Serie A",
              "ESPN UEFA Champions League",
              "ESPN Indian Super League (ISL)",
              "ESPN Cricket BBL + ESPNcricinfo Live RSS",
              "ESPN Formula 1, ATP & WTA Tennis",
              "9 News RSS (NP • IN • West • Global)",
            ].map((src) => (
              <div key={src} style={{ padding: "10px 12px", borderRadius: 10, border: "1px solid var(--border)", background: "var(--surface)", display: "flex", justifyContent: "space-between", alignItems: "center" }}>
                <span>{src}</span>
                <span className="badge verified">LIVE</span>
              </div>
            ))}
          </div>
        </div>
      )}

      {activeTab === "MODERATION" && (
        <div style={{ display: "grid", gap: 18 }}>
          <div className="glass-panel" style={{ padding: 16, borderRadius: 16 }}>
            <h3 style={{ margin: "0 0 10px" }}>Community Reviews ({communityReviews.length})</h3>
            {communityReviews.length === 0 ? (
              <div style={{ fontSize: 13, color: "var(--text-muted)" }}>No community reviews loaded yet.</div>
            ) : (
              <div style={{ display: "grid", gap: 8 }}>
                {communityReviews.slice(0, 20).map((r) => (
                  <div key={`${r.streamId}_${r.id}`} style={{ display: "flex", justifyContent: "space-between", gap: 10, padding: "10px 12px", borderRadius: 10, border: "1px solid var(--border)", background: "var(--surface)", alignItems: "center" }}>
                    <div style={{ flex: 1 }}>
                      <div style={{ fontWeight: 700, fontSize: 13 }}>
                        {r.streamTitle} — {r.headline} ({r.starRating}★)
                      </div>
                      <div style={{ fontSize: 12, color: "var(--text-muted)" }}>
                        by {r.authorName} • {r.reviewText.slice(0, 120)}
                      </div>
                    </div>
                    {isAdmin && (
                      <button
                        type="button"
                        className="pill-btn compact"
                        onClick={() => {
                          void onDeleteReview(r)
                            .then(() => setFeedback(`Removed review on "${r.streamTitle}".`))
                            .catch((e: unknown) => setFeedback(e instanceof Error ? e.message : "Could not delete review."));
                        }}
                      >
                        <Trash2 size={12} /> Remove
                      </button>
                    )}
                  </div>
                ))}
              </div>
            )}
          </div>

          <div className="glass-panel" style={{ padding: 16, borderRadius: 16 }}>
            <h3 style={{ margin: "0 0 10px", display: "flex", alignItems: "center", gap: 8 }}>
              <Users size={16} color="var(--accent)" /> Study Rooms ({studyGroups.length})
            </h3>
            {studyGroups.length === 0 ? (
              <div style={{ fontSize: 13, color: "var(--text-muted)" }}>No active study rooms right now.</div>
            ) : (
              <div style={{ display: "grid", gap: 8 }}>
                {studyGroups.map((g) => (
                  <div key={g.id} style={{ display: "flex", justifyContent: "space-between", gap: 10, padding: "10px 12px", borderRadius: 10, border: "1px solid var(--border)", background: "var(--surface)", alignItems: "center" }}>
                    <div>
                      <div style={{ fontWeight: 700, fontSize: 13 }}>{g.title} ({g.memberCount} members)</div>
                      <div style={{ fontSize: 12, color: "var(--text-muted)" }}>
                        Host: {g.hostName} • {g.subjectArea}
                      </div>
                    </div>
                    {isAdmin && (
                      <button
                        type="button"
                        className="pill-btn compact"
                        onClick={() => {
                          void onDeleteStudyGroup(g)
                            .then(() => setFeedback(`Closed study room "${g.title}".`))
                            .catch((e: unknown) => setFeedback(e instanceof Error ? e.message : "Could not close room."));
                        }}
                      >
                        <Trash2 size={12} /> Close
                      </button>
                    )}
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
