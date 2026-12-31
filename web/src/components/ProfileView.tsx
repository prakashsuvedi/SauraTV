import { useState } from "react";
import { Baby, Bookmark, Check, Edit3, Flame, Heart, Plus, Trash2, UserCheck } from "lucide-react";
import type { UserPreferences, ViewerProfile } from "../types";
import { COUNTRY_OPTIONS, FlagBadge } from "./FlagBadge";
import { ThemeStudioPanel } from "./ThemeStudioPanel";

interface ProfileViewProps {
  profiles: ViewerProfile[];
  activeProfileId: string;
  prefs: UserPreferences;
  signedInEmail?: string | null;
  stats: {
    streakDays: number;
    favoritesCount: number;
    ratedCount: number;
    watchedCount: number;
  };
  onSwitchProfile: (id: string) => void;
  onSaveProfile: (profile: ViewerProfile) => void;
  onDeleteProfile: (id: string) => void;
  onUpdatePrefs: (patch: Partial<UserPreferences>) => void;
}

const AVATAR_EMOJIS = ["🎬", "🍿", "🦊", "🐼", "🚀", "🎧", "🌙", "⚽", "🎸", "📚", "🐯", "🌸"];
const AVATAR_COLORS = [
  "#015ded",
  "#059669",
  "#7c3aed",
  "#ea580c",
  "#db2777",
  "#0891b2",
  "#d97706",
  "#4f46e5",
];
const GENRE_CHOICES = [
  "Movies",
  "Series",
  "News",
  "Sports",
  "Documentaries",
  "Music",
  "Comedy",
  "Sci-Fi",
  "History",
  "Kids",
  "Podcasts",
  "Sleep Stories",
];
const LANGUAGE_CHOICES = ["All", "Nepali", "Hindi", "English", "Japanese", "Korean", "Spanish"];

export function ProfileView({
  profiles,
  activeProfileId,
  prefs,
  signedInEmail,
  stats,
  onSwitchProfile,
  onSaveProfile,
  onDeleteProfile,
  onUpdatePrefs,
}: ProfileViewProps) {
  const activeProfile = profiles.find((p) => p.id === activeProfileId) || profiles[0];
  const [editing, setEditing] = useState<ViewerProfile | null>(null);
  const [isNewMode, setIsNewMode] = useState(false);

  const openEditor = (profile: ViewerProfile, isNew = false) => {
    setIsNewMode(isNew);
    setEditing({ ...profile, favoriteGenres: [...profile.favoriteGenres] });
  };

  const startCreateProfile = () => {
    const idx = profiles.length;
    openEditor(
      {
        id: `prof_${Date.now()}`,
        displayName: "",
        handle: "",
        bio: "",
        avatarEmoji: AVATAR_EMOJIS[idx % AVATAR_EMOJIS.length],
        avatarColor: AVATAR_COLORS[idx % AVATAR_COLORS.length],
        homeCountryCode: activeProfile?.homeCountryCode || "np",
        homeCountryName: activeProfile?.homeCountryName || "Nepal",
        preferredLanguage: activeProfile?.preferredLanguage || "All",
        favoriteGenres: ["Movies", "News"],
        isKidsProfile: false,
        createdAtMs: Date.now(),
      },
      true
    );
  };

  const toggleGenre = (genre: string) => {
    if (!editing) return;
    const exists = editing.favoriteGenres.includes(genre);
    setEditing({
      ...editing,
      favoriteGenres: exists
        ? editing.favoriteGenres.filter((g) => g !== genre)
        : [...editing.favoriteGenres, genre].slice(0, 8),
    });
  };

  const handleSave = (e: React.FormEvent) => {
    e.preventDefault();
    if (!editing) return;
    const name = editing.displayName.trim() || "Viewer";
    const cleanHandle = (editing.handle.trim() || name.toLowerCase().replace(/[^a-z0-9_]/g, "")).slice(0, 24);
    const country = COUNTRY_OPTIONS.find((c) => c.code === editing.homeCountryCode);
    onSaveProfile({
      ...editing,
      displayName: name,
      handle: cleanHandle.startsWith("@") ? cleanHandle : `@${cleanHandle}`,
      homeCountryName: country?.name || editing.homeCountryName || "Global",
    });
    setEditing(null);
    setIsNewMode(false);
  };

  return (
    <div className="page-container" style={{ maxWidth: 1100 }}>
      {/* Active Profile Hero Card */}
      {activeProfile && (
        <section className="profile-hero-card glass-panel">
          <div style={{ display: "flex", alignItems: "center", gap: 18, flexWrap: "wrap" }}>
            <div className="profile-avatar-xl" style={{ background: activeProfile.avatarColor }}>
              <span role="img" aria-label={activeProfile.displayName}>
                {activeProfile.avatarEmoji}
              </span>
            </div>
            <div style={{ minWidth: 200, flex: 1 }}>
              <div style={{ display: "flex", alignItems: "center", gap: 8, flexWrap: "wrap" }}>
                <h1 style={{ margin: 0, fontSize: 26 }}>{activeProfile.displayName}</h1>
                {activeProfile.isKidsProfile && (
                  <span className="badge verified">
                    <Baby size={12} /> Kids Safe
                  </span>
                )}
              </div>
              <div style={{ fontSize: 13.5, color: "var(--accent-soft)", marginTop: 2, display: "flex", alignItems: "center", gap: 8, flexWrap: "wrap" }}>
                <span>{activeProfile.handle}</span>
                <span>•</span>
                <FlagBadge code={activeProfile.homeCountryCode} countryName={activeProfile.homeCountryName} showLabel size={14} />
                <span>•</span>
                <span>{activeProfile.preferredLanguage}</span>
              </div>
              {activeProfile.bio && (
                <p style={{ margin: "6px 0 0", fontSize: 13, color: "var(--text-muted)", maxWidth: 520 }}>
                  {activeProfile.bio}
                </p>
              )}
              {signedInEmail && (
                <div style={{ fontSize: 11.5, color: "var(--text-muted)", marginTop: 4 }}>
                  Synced via {signedInEmail}
                </div>
              )}
            </div>
            <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
              <button type="button" className="pill-btn primary" onClick={() => openEditor(activeProfile, false)}>
                <Edit3 size={14} /> Edit Profile
              </button>
              <button type="button" className="pill-btn" onClick={startCreateProfile}>
                <Plus size={14} /> New Profile
              </button>
            </div>
          </div>

          <div className="profile-stats-row">
            <div className="profile-stat-box">
              <Flame size={16} color="var(--warning)" />
              <div>
                <div className="tabular-nums" style={{ fontWeight: 800, fontSize: 18 }}>
                  {stats.streakDays}d
                </div>
                <div style={{ fontSize: 11.5, color: "var(--text-muted)" }}>Daily Streak</div>
              </div>
            </div>
            <div className="profile-stat-box">
              <Heart size={16} color="var(--live)" />
              <div>
                <div className="tabular-nums" style={{ fontWeight: 800, fontSize: 18 }}>
                  {stats.favoritesCount}
                </div>
                <div style={{ fontSize: 11.5, color: "var(--text-muted)" }}>Saved Favorites</div>
              </div>
            </div>
            <div className="profile-stat-box">
              <Bookmark size={16} color="var(--accent)" />
              <div>
                <div className="tabular-nums" style={{ fontWeight: 800, fontSize: 18 }}>
                  {stats.watchedCount}
                </div>
                <div style={{ fontSize: 11.5, color: "var(--text-muted)" }}>Watch History</div>
              </div>
            </div>
            <div className="profile-stat-box">
              <UserCheck size={16} color="var(--verified)" />
              <div>
                <div className="tabular-nums" style={{ fontWeight: 800, fontSize: 18 }}>
                  {stats.ratedCount}
                </div>
                <div style={{ fontSize: 11.5, color: "var(--text-muted)" }}>Titles Rated</div>
              </div>
            </div>
          </div>
        </section>
      )}

      {/* Multi-Profile Switcher */}
      <section style={{ marginTop: 22 }}>
        <div className="section-header" style={{ marginTop: 0 }}>
          <div>
            <h2 style={{ margin: 0, fontSize: 19 }}>Switch Viewer Profile ({profiles.length})</h2>
            <div style={{ fontSize: 12.5, color: "var(--text-muted)", marginTop: 2 }}>
              Create personal profiles for family members or a dedicated Kids profile with automatic safe filtering.
            </div>
          </div>
        </div>
        <div className="profile-card-grid">
          {profiles.map((prof) => {
            const isActive = prof.id === activeProfileId;
            return (
              <div
                key={prof.id}
                className={`profile-tile ${isActive ? "active" : ""}`}
                onClick={() => onSwitchProfile(prof.id)}
                role="button"
                tabIndex={0}
                onKeyDown={(e) => {
                  if (e.key === "Enter") onSwitchProfile(prof.id);
                }}
              >
                <div className="profile-tile-avatar" style={{ background: prof.avatarColor }}>
                  <span>{prof.avatarEmoji}</span>
                  {isActive && (
                    <span className="profile-active-dot" aria-label="Active profile">
                      <Check size={11} />
                    </span>
                  )}
                </div>
                <div style={{ fontWeight: 700, fontSize: 14, textAlign: "center" }}>{prof.displayName}</div>
                <div style={{ fontSize: 11.5, color: "var(--text-muted)", display: "flex", alignItems: "center", gap: 5 }}>
                  <FlagBadge code={prof.homeCountryCode} countryName={prof.homeCountryName} size={13} />
                  <span>{prof.isKidsProfile ? "Kids" : prof.preferredLanguage}</span>
                </div>
                <div style={{ display: "flex", gap: 6, marginTop: 6 }}>
                  <button
                    type="button"
                    className="pill-btn compact"
                    onClick={(e) => {
                      e.stopPropagation();
                      openEditor(prof, false);
                    }}
                    aria-label={`Edit ${prof.displayName}`}
                  >
                    <Edit3 size={11} /> Edit
                  </button>
                  {profiles.length > 1 && (
                    <button
                      type="button"
                      className="pill-btn compact"
                      onClick={(e) => {
                        e.stopPropagation();
                        onDeleteProfile(prof.id);
                      }}
                      aria-label={`Delete ${prof.displayName}`}
                    >
                      <Trash2 size={11} />
                    </button>
                  )}
                </div>
              </div>
            );
          })}

          <button type="button" className="profile-tile add-tile" onClick={startCreateProfile}>
            <div className="profile-tile-avatar add">
              <Plus size={24} />
            </div>
            <div style={{ fontWeight: 700, fontSize: 14 }}>Add Profile</div>
            <div style={{ fontSize: 11.5, color: "var(--text-muted)" }}>Personal or Kids</div>
          </button>
        </div>
      </section>

      {/* Profile Create / Edit Form */}
      {editing && (
        <form onSubmit={handleSave} className="glass-panel" style={{ padding: 20, marginTop: 22, display: "grid", gap: 16 }}>
          <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
            <h3 style={{ margin: 0, fontSize: 18 }}>
              {isNewMode ? "Create Personal Profile" : `Edit ${editing.displayName || "Profile"}`}
            </h3>
            <button type="button" className="pill-btn compact" onClick={() => setEditing(null)}>
              Cancel
            </button>
          </div>

          <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fit, minmax(220px, 1fr))", gap: 12 }}>
            <label className="profile-field">
              <span>Display Name</span>
              <input
                type="text"
                required
                maxLength={32}
                placeholder="e.g., Prakash"
                value={editing.displayName}
                onChange={(e) => setEditing({ ...editing, displayName: e.target.value })}
              />
            </label>
            <label className="profile-field">
              <span>Handle</span>
              <input
                type="text"
                maxLength={24}
                placeholder="@viewer"
                value={editing.handle}
                onChange={(e) => setEditing({ ...editing, handle: e.target.value })}
              />
            </label>
            <label className="profile-field">
              <span>Home Country (with flag)</span>
              <select
                value={editing.homeCountryCode}
                onChange={(e) => {
                  const chosen = COUNTRY_OPTIONS.find((c) => c.code === e.target.value);
                  setEditing({
                    ...editing,
                    homeCountryCode: e.target.value,
                    homeCountryName: chosen?.name || "Global",
                  });
                }}
              >
                {COUNTRY_OPTIONS.map((c) => (
                  <option key={c.code} value={c.code}>
                    {c.flag} {c.name}
                  </option>
                ))}
              </select>
            </label>
            <label className="profile-field">
              <span>Preferred Language</span>
              <select
                value={editing.preferredLanguage}
                onChange={(e) => setEditing({ ...editing, preferredLanguage: e.target.value })}
              >
                {LANGUAGE_CHOICES.map((lang) => (
                  <option key={lang} value={lang}>
                    {lang}
                  </option>
                ))}
              </select>
            </label>
          </div>

          <label className="profile-field">
            <span>Short Bio</span>
            <input
              type="text"
              maxLength={120}
              placeholder="Sci-fi lover, cricket live fan, late-night podcast listener..."
              value={editing.bio}
              onChange={(e) => setEditing({ ...editing, bio: e.target.value })}
            />
          </label>

          <div style={{ display: "grid", gap: 8 }}>
            <span style={{ fontSize: 12.5, fontWeight: 700, color: "var(--text-muted)" }}>Avatar &amp; Ring Color</span>
            <div style={{ display: "flex", gap: 8, flexWrap: "wrap", alignItems: "center" }}>
              {AVATAR_EMOJIS.map((em) => (
                <button
                  key={em}
                  type="button"
                  className={`emoji-pick-btn ${editing.avatarEmoji === em ? "active" : ""}`}
                  onClick={() => setEditing({ ...editing, avatarEmoji: em })}
                >
                  {em}
                </button>
              ))}
            </div>
            <div style={{ display: "flex", gap: 8, flexWrap: "wrap", marginTop: 4 }}>
              {AVATAR_COLORS.map((hex) => (
                <button
                  key={`av_${hex}`}
                  type="button"
                  className={`color-dot-btn ${editing.avatarColor === hex ? "active" : ""}`}
                  style={{ background: hex, width: 28, height: 28 }}
                  onClick={() => setEditing({ ...editing, avatarColor: hex })}
                  aria-label={`Avatar color ${hex}`}
                />
              ))}
            </div>
          </div>

          <div style={{ display: "grid", gap: 8 }}>
            <span style={{ fontSize: 12.5, fontWeight: 700, color: "var(--text-muted)" }}>Favorite Genres</span>
            <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
              {GENRE_CHOICES.map((g) => {
                const selected = editing.favoriteGenres.includes(g);
                return (
                  <button
                    key={g}
                    type="button"
                    className={`pill-btn compact ${selected ? "primary" : ""}`}
                    onClick={() => toggleGenre(g)}
                  >
                    {g}
                  </button>
                );
              })}
            </div>
          </div>

          <label style={{ display: "flex", alignItems: "center", gap: 10, fontSize: 13.5, cursor: "pointer" }}>
            <input
              type="checkbox"
              checked={editing.isKidsProfile}
              onChange={(e) => setEditing({ ...editing, isKidsProfile: e.target.checked })}
            />
            <span>Kids Profile (auto-locks mature content when active)</span>
          </label>

          <div style={{ display: "flex", justifyContent: "flex-end", gap: 8 }}>
            <button type="button" className="pill-btn" onClick={() => setEditing(null)}>
              Cancel
            </button>
            <button type="submit" className="pill-btn primary">
              <Check size={14} /> Save Profile
            </button>
          </div>
        </form>
      )}

      {/* Embedded Live Theme & Color Studio */}
      <section className="glass-panel" style={{ padding: 20, marginTop: 22 }}>
        <ThemeStudioPanel prefs={prefs} onUpdatePrefs={onUpdatePrefs} />
      </section>
    </div>
  );
}
