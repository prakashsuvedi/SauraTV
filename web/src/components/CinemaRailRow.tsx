import { useRef, type ReactNode } from "react";
import { ChevronLeft, ChevronRight } from "lucide-react";

interface CinemaRailRowProps {
  title: string;
  actionLabel?: string;
  onActionClick?: () => void;
  railClassName?: string;
  children: ReactNode;
}

export function CinemaRailRow({
  title,
  actionLabel,
  onActionClick,
  railClassName = "rail-scroll wide-rail",
  children,
}: CinemaRailRowProps) {
  const scrollerRef = useRef<HTMLDivElement | null>(null);

  const scrollByDirection = (dir: -1 | 1) => {
    const el = scrollerRef.current;
    if (!el) return;
    const distance = Math.max(320, Math.round(el.clientWidth * 0.78));
    el.scrollBy({ left: dir * distance, behavior: "smooth" });
  };

  return (
    <section>
      <div className="section-header">
        <h2 style={{ margin: 0 }}>{title}</h2>
        {actionLabel && onActionClick && (
          <button type="button" className="section-header-link" onClick={onActionClick}>
            {actionLabel} <ChevronRight size={15} />
          </button>
        )}
      </div>
      <div className="rail-shell">
        <button
          type="button"
          className="rail-arrow-btn left"
          onClick={() => scrollByDirection(-1)}
          aria-label={`Scroll ${title} left`}
        >
          <ChevronLeft size={26} />
        </button>
        <div ref={scrollerRef} className={railClassName}>
          {children}
        </div>
        <button
          type="button"
          className="rail-arrow-btn right"
          onClick={() => scrollByDirection(1)}
          aria-label={`Scroll ${title} right`}
        >
          <ChevronRight size={26} />
        </button>
      </div>
    </section>
  );
}
