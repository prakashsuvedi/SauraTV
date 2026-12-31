export function HeroSkeleton() {
  return (
    <div className="hero-banner shimmer-surface" style={{ minHeight: 330 }} aria-label="Loading spotlight">
      <div style={{ padding: 36, display: "flex", flexDirection: "column", justifyContent: "flex-end", gap: 12 }}>
        <div className="shimmer-bar" style={{ width: 140, height: 22 }} />
        <div className="shimmer-bar" style={{ width: "68%", height: 34 }} />
        <div className="shimmer-bar" style={{ width: "50%", height: 16 }} />
        <div style={{ display: "flex", gap: 10, marginTop: 8 }}>
          <div className="shimmer-bar" style={{ width: 124, height: 36, borderRadius: 999 }} />
          <div className="shimmer-bar" style={{ width: 92, height: 36, borderRadius: 999 }} />
        </div>
      </div>
      <div className="shimmer-surface" style={{ width: "100%", height: "100%" }} />
    </div>
  );
}

export function GridSkeleton({
  count = 8,
  ratio = "ratio-wide",
}: {
  count?: number;
  ratio?: "ratio-wide" | "ratio-poster" | "ratio-square";
}) {
  return (
    <div className={`media-grid ${ratio === "ratio-wide" ? "wide-grid" : ratio === "ratio-square" ? "square-grid" : ""}`}>
      {Array.from({ length: count }).map((_, idx) => (
        <div key={idx} className="media-card" style={{ pointerEvents: "none" }}>
          <div className={`thumb-wrap ${ratio} shimmer-surface`} />
          <div className="card-body">
            <div className="shimmer-bar" style={{ width: "82%", height: 14 }} />
            <div className="shimmer-bar" style={{ width: "54%", height: 11, marginTop: 4 }} />
          </div>
        </div>
      ))}
    </div>
  );
}

export function PageSkeleton() {
  return (
    <div className="page-container">
      <div className="shimmer-bar" style={{ width: 260, height: 28, marginBottom: 18 }} />
      <GridSkeleton count={8} />
    </div>
  );
}
