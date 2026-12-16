import type { ReactNode } from "react";
import { cx } from "./cx";

export type BottomBarProps = {
  /** Optional summary on the left, e.g. { title: "Mon 14 Dec · 4:30 PM", detail: "First free barber" }. */
  summary?: { title: ReactNode; detail?: ReactNode };
  /** The action(s), usually one or two `Button`s. */
  children: ReactNode;
  className?: string;
};

/**
 * White bar pinned to the bottom of the screen holding the main action.
 * Without a summary the action spans the full width.
 */
export function BottomBar({ summary, children, className }: BottomBarProps) {
  return (
    <div
      className={cx(
        "sticky bottom-0 mt-auto border-t border-line bg-surface px-5 pt-4 pb-[max(28px,env(safe-area-inset-bottom))]",
        summary !== undefined && "flex items-center justify-between gap-4",
        className,
      )}
    >
      {summary !== undefined && (
        <div className="min-w-0">
          <p className="text-[15px] font-semibold text-ink">{summary.title}</p>
          {summary.detail !== undefined && <p className="text-[13px] text-muted">{summary.detail}</p>}
        </div>
      )}
      {summary !== undefined ? <div className="flex shrink-0 gap-2">{children}</div> : children}
    </div>
  );
}
