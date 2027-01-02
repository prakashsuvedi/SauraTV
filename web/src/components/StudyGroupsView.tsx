import { useEffect, useMemo, useState } from "react";
import { BookOpen, CheckCircle2, GraduationCap, Play, Plus, Send, Timer, Users } from "lucide-react";
import type {
  CatalogItem,
  FocusPhase,
  SeriesShowGroup,
  StudyGroupMember,
  StudyGroupNote,
  StudyGroupRoom,
} from "../types";
import { SmartMediaImage } from "./SmartMediaImage";

interface StudyGroupsViewProps {
  rooms: StudyGroupRoom[];
  selectedRoomId: string;
  members: StudyGroupMember[];
  notes: StudyGroupNote[];
  openCourses: CatalogItem[];
  learningTracks?: SeriesShowGroup[];
  onOpenSeries?: (show: SeriesShowGroup) => void;
  onSelectRoom: (groupId: string) => void;
  onCreateRoom: (input: {
    title: string;
    subjectArea: string;
    description: string;
    activeStreamId?: string;
    activeStreamTitle?: string;
    focusDurationMin: number;
    breakDurationMin: number;
  }) => Promise<void>;
  onTogglePhase: (room: StudyGroupRoom) => Promise<void>;
  onPostNote: (room: StudyGroupRoom, timestampLabel: string, noteText: string) => Promise<void>;
  onPlayCourse: (item: CatalogItem) => void;
}

function PomodoroClockDisplay({ phaseEndsAtMs }: { phaseEndsAtMs: number }) {
  const [nowMs, setNowMs] = useState(() => Date.now());
  useEffect(() => {
    const t = window.setInterval(() => setNowMs(Date.now()), 1000);
    return () => window.clearInterval(t);
  }, []);
  const remainingSec = Math.max(0, Math.floor((phaseEndsAtMs - nowMs) / 1000));
  const mm = String(Math.floor(remainingSec / 60)).padStart(2, "0");
  const ss = String(remainingSec % 60).padStart(2, "0");
  return (
    <span style={{ fontSize: 34, fontWeight: 800, color: "#05CBFD", fontVariantNumeric: "tabular-nums" }}>
      {mm}:{ss}
    </span>
  );
}

export function StudyGroupsView({
  rooms,
  selectedRoomId,
  members,
  notes,
  openCourses,
  learningTracks = [],
  onOpenSeries,
  onSelectRoom,
  onCreateRoom,
  onTogglePhase,
  onPostNote,
  onPlayCourse,
}: StudyGroupsViewProps) {
  const [subjectFilter, setSubjectFilter] = useState("All");
  const [showCreate, setShowCreate] = useState(false);
  const [newTitle, setNewTitle] = useState("");
  const [newSubject, setNewSubject] = useState("MIT CS");
  const [newDescription, setNewDescription] = useState("");
  const [goalInput, setGoalInput] = useState("");
  const [goalCheckedIn, setGoalCheckedIn] = useState<string | null>(null);
  const [noteTimestamp, setNoteTimestamp] = useState("08:15");
  const [noteText, setNoteText] = useState("");

  const filteredRooms = useMemo(() => {
    if (subjectFilter === "All") return rooms;
    return rooms.filter((r) => r.subjectArea.toLowerCase().includes(subjectFilter.toLowerCase()));
  }, [rooms, subjectFilter]);

  const activeRoom =
    filteredRooms.find((r) => r.id === selectedRoomId) || filteredRooms[0] || null;

  const handleCreate = async () => {
    if (!newTitle.trim()) return;
    const firstCourse = openCourses[0];
    await onCreateRoom({
      title: newTitle.trim(),
      subjectArea: newSubject.trim() || "MIT CS",
      description: newDescription.trim() || "Co-study Pomodoro focus sprint",
      activeStreamId: firstCourse?.id,
      activeStreamTitle: firstCourse?.name,
      focusDurationMin: 25,
      breakDurationMin: 5,
    });
    setNewTitle("");
    setNewDescription("");
    setShowCreate(false);
  };

  const handleSendNote = async () => {
    if (!activeRoom || !noteText.trim()) return;
    await onPostNote(activeRoom, noteTimestamp.trim() || "00:00", noteText.trim());
    setNoteText("");
  };

  const phaseLabel: Record<FocusPhase, string> = {
    FOCUS: "Focus Sprint",
    BREAK: "Short Break",
    PAUSED: "Paused",
  };

  return (
    <div className="page-container">
      <div className="section-header">
        <div>
          <h1 style={{ margin: 0, fontSize: 26 }}>SauraTV Study Lounge & Open University</h1>
          <p style={{ margin: "4px 0 0", color: "var(--text-muted)", fontSize: 14 }}>
            Synced Pomodoro co-study rooms, timestamped lecture notes & free MIT OCW, IIT NPTEL & NASA+ lectures.
          </p>
        </div>
        <button
          type="button"
          className="pill-btn primary"
          onClick={() => setShowCreate((s) => !s)}
        >
          <Plus size={15} /> {showCreate ? "Close" : "New Study Room"}
        </button>
      </div>

      {showCreate && (
        <div className="glass-panel" style={{ padding: 18, marginBottom: 20, display: "grid", gap: 10 }}>
          <h3 style={{ margin: 0, fontSize: 17 }}>Launch Public Study Room</h3>
          <div style={{ display: "flex", gap: 10, flexWrap: "wrap" }}>
            <input
              type="text"
              value={newTitle}
              onChange={(e) => setNewTitle(e.target.value)}
              placeholder="Room Title (e.g., Late-Night Algorithms Sprint)"
              style={{
                flex: 1,
                minWidth: 220,
                padding: "10px 14px",
                borderRadius: 10,
                border: "1px solid var(--border)",
                background: "var(--stage)",
                color: "var(--text)",
              }}
            />
            <select value={newSubject} onChange={(e) => setNewSubject(e.target.value)} className="pill-btn">
              <option value="MIT CS">MIT CS</option>
              <option value="NPTEL Engineering">NPTEL Engineering</option>
              <option value="Film Craft">Film Craft</option>
              <option value="Science">Science</option>
            </select>
          </div>
          <input
            type="text"
            value={newDescription}
            onChange={(e) => setNewDescription(e.target.value)}
            placeholder="Session target or lecture playlist note..."
            style={{
              padding: "10px 14px",
              borderRadius: 10,
              border: "1px solid var(--border)",
              background: "var(--stage)",
              color: "var(--text)",
            }}
          />
          <button
            type="button"
            className="pill-btn primary"
            style={{ width: "fit-content" }}
            disabled={!newTitle.trim()}
            onClick={() => void handleCreate()}
          >
            Launch Room
          </button>
        </div>
      )}

      <div style={{ display: "flex", gap: 8, flexWrap: "wrap", marginBottom: 14 }}>
        {["All", "MIT CS", "NPTEL Engineering", "Film Craft", "Science"].map((subj) => (
          <button
            key={subj}
            type="button"
            className={`pill-btn ${subjectFilter === subj ? "primary" : ""}`}
            onClick={() => setSubjectFilter(subj)}
          >
            {subj}
          </button>
        ))}
      </div>

      <div style={{ display: "flex", gap: 8, flexWrap: "wrap", marginBottom: 18 }}>
        {filteredRooms.map((room) => (
          <button
            key={room.id}
            type="button"
            className={`pill-btn ${activeRoom?.id === room.id ? "primary" : ""}`}
            onClick={() => onSelectRoom(room.id)}
          >
            <Users size={14} /> {room.title} ({room.memberCount})
          </button>
        ))}
      </div>

      {filteredRooms.length === 0 && (
        <div
          className="glass-panel"
          style={{ padding: 20, marginBottom: 22, color: "var(--text-muted)", display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 10 }}
        >
          <span>No active study rooms in <strong>{subjectFilter}</strong> yet — launch the first sprint below.</span>
          <button type="button" className="pill-btn compact primary" onClick={() => setShowCreate(true)}>
            <Plus size={13} /> Create {subjectFilter} Room
          </button>
        </div>
      )}

      {activeRoom && (
        <div
          style={{
            display: "grid",
            gridTemplateColumns: "repeat(auto-fit, minmax(310px, 1fr))",
            gap: 18,
            marginBottom: 28,
          }}
        >
          <div className="glass-panel" style={{ padding: 20, display: "grid", gap: 12 }}>
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
              <span className="badge verified">
                {phaseLabel[activeRoom.focusPhase]} • {activeRoom.subjectArea}
              </span>
              <span style={{ fontSize: 12, color: "var(--verified)", fontWeight: 700 }}>
                {activeRoom.memberCount} learners online
              </span>
            </div>
            <h2 style={{ margin: 0, fontSize: 21 }}>{activeRoom.title}</h2>
            {activeRoom.description && (
              <p style={{ margin: 0, fontSize: 13, color: "var(--text-muted)" }}>
                {activeRoom.description}
              </p>
            )}
            <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", gap: 12, flexWrap: "wrap" }}>
              <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
                <Timer size={28} color="#05CBFD" />
                <PomodoroClockDisplay phaseEndsAtMs={activeRoom.phaseEndsAtMs} />
              </div>
              <div style={{ display: "flex", gap: 8 }}>
                <button
                  type="button"
                  className="pill-btn"
                  onClick={() => void onTogglePhase(activeRoom)}
                >
                  {activeRoom.focusPhase === "FOCUS" ? "Switch to Break" : "Start Focus"}
                </button>
                {openCourses[0] && (
                  <button
                    type="button"
                    className="pill-btn primary"
                    onClick={() =>
                      onPlayCourse(
                        openCourses.find((c) => c.id === activeRoom.activeStreamId) || openCourses[0]
                      )
                    }
                  >
                    <Play size={14} /> Play Lecture
                  </button>
                )}
              </div>
            </div>

            <div style={{ display: "flex", gap: 8 }}>
              <input
                type="text"
                value={goalInput}
                onChange={(e) => setGoalInput(e.target.value)}
                placeholder="Today's study check-in goal..."
                style={{
                  flex: 1,
                  padding: "8px 12px",
                  borderRadius: 10,
                  border: "1px solid var(--border)",
                  background: "var(--stage)",
                  color: "var(--text)",
                }}
              />
              <button
                type="button"
                className="pill-btn primary"
                onClick={() => {
                  if (goalInput.trim()) {
                    setGoalCheckedIn(goalInput.trim());
                    setGoalInput("");
                  }
                }}
              >
                <CheckCircle2 size={14} /> Check In
              </button>
            </div>
            {(goalCheckedIn || members.length > 0) && (
              <div style={{ fontSize: 12, color: "var(--text-muted)", display: "grid", gap: 4 }}>
                {goalCheckedIn && (
                  <div style={{ color: "var(--verified)" }}>✓ You: {goalCheckedIn}</div>
                )}
                {members.slice(0, 4).map((m) => (
                  <div key={m.userId}>
                    {m.goalCompleted ? "✓" : "•"} {m.displayName}: {m.goalText || "Studying"}
                  </div>
                ))}
              </div>
            )}
          </div>

          <div className="glass-panel" style={{ padding: 20, display: "grid", gap: 10, alignContent: "start" }}>
            <h3 style={{ margin: 0, fontSize: 17, display: "flex", alignItems: "center", gap: 6 }}>
              <BookOpen size={16} color="#05CBFD" /> Timestamped Shared Notes ({notes.length})
            </h3>
            <div style={{ display: "flex", gap: 8 }}>
              <input
                type="text"
                value={noteTimestamp}
                onChange={(e) => setNoteTimestamp(e.target.value)}
                style={{
                  width: 72,
                  padding: "8px 10px",
                  borderRadius: 10,
                  border: "1px solid var(--border)",
                  background: "var(--stage)",
                  color: "var(--text)",
                }}
              />
              <input
                type="text"
                value={noteText}
                onChange={(e) => setNoteText(e.target.value)}
                onKeyDown={(e) => {
                  if (e.key === "Enter") void handleSendNote();
                }}
                placeholder="Share takeaway or timestamp insight..."
                style={{
                  flex: 1,
                  padding: "8px 12px",
                  borderRadius: 10,
                  border: "1px solid var(--border)",
                  background: "var(--stage)",
                  color: "var(--text)",
                }}
              />
              <button
                type="button"
                className="pill-btn primary"
                disabled={!noteText.trim()}
                onClick={() => void handleSendNote()}
              >
                <Send size={14} />
              </button>
            </div>
            <div style={{ display: "grid", gap: 8, maxHeight: 220, overflowY: "auto" }}>
              {notes.length === 0 ? (
                <div style={{ fontSize: 13, color: "var(--text-muted)" }}>
                  Post the first timestamped takeaway for this lecture.
                </div>
              ) : (
                notes.map((n) => (
                  <div
                    key={n.id}
                    style={{
                      padding: 10,
                      borderRadius: 10,
                      background: "var(--stage)",
                      border: "1px solid var(--border)",
                    }}
                  >
                    <div style={{ fontSize: 11, color: "var(--accent-soft)", fontWeight: 700 }}>
                      [{n.timestampLabel}] {n.authorName}
                    </div>
                    <div style={{ fontSize: 13, marginTop: 2 }}>{n.noteText}</div>
                  </div>
                ))
              )}
            </div>
          </div>
        </div>
      )}

      {learningTracks.length > 0 && (
        <section style={{ marginBottom: 28 }}>
          <h2 style={{ fontSize: 20, margin: "0 0 6px", display: "flex", alignItems: "center", gap: 8 }}>
            <GraduationCap size={20} color="#05CBFD" /> Step-Wise Training Tracks (AI, ML, Networking & Cyber Security)
          </h2>
          <p style={{ margin: "0 0 12px", fontSize: 12.5, color: "var(--text-muted)" }}>
            Structured step-by-step courses — click a track to start from Step 1 and advance cleanly.
          </p>
          <div className="media-grid wide-grid">
            {learningTracks.map((track) => (
              <div
                key={track.seriesId}
                className="media-card"
                onClick={() => onOpenSeries?.(track)}
              >
                <div className="thumb-wrap ratio-wide">
                  <SmartMediaImage
                    src={track.posterUrl || track.backdropUrl}
                    alt={track.title}
                    category="Study"
                    aspectClass="WIDESCREEN_16_9"
                  />
                  <div className="thumb-vignette" />
                  <span className="card-micro-badge">
                    {track.episodeCount} Steps
                  </span>
                </div>
                <div style={{ padding: 12 }}>
                  <div style={{ fontWeight: 700, fontSize: 14 }}>{track.title}</div>
                  <div style={{ fontSize: 12, color: "var(--text-muted)", marginTop: 4 }}>
                    Step 1 → Step {track.episodeCount} • {track.language}
                  </div>
                </div>
              </div>
            ))}
          </div>
        </section>
      )}

      <h2 style={{ fontSize: 20, margin: "0 0 12px", display: "flex", alignItems: "center", gap: 8 }}>
        <GraduationCap size={20} color="#05CBFD" /> Open University & Science Courses ({openCourses.length})
      </h2>
      <div className="media-grid wide-grid">
        {openCourses.map((course) => {
          return (
            <div key={course.id} className="media-card" onClick={() => onPlayCourse(course)}>
              <div className="thumb-wrap ratio-wide">
                <SmartMediaImage
                  src={course.logoUrl}
                  alt={course.name}
                  category={course.sourceOrigin}
                  aspectClass="WIDESCREEN_16_9"
                />
                <span className="badge quality" style={{ position: "absolute", top: 8, left: 8 }}>
                  {course.sourceOrigin}
                </span>
              </div>
              <div style={{ padding: 12 }}>
                <div style={{ fontWeight: 700, fontSize: 14 }}>{course.name}</div>
                <div style={{ fontSize: 12, color: "var(--text-muted)", marginTop: 4 }}>
                  {course.durationLabel} • Open Course
                </div>
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
}
