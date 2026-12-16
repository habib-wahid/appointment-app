import { cx } from "./cx";

export type StepProgressProps = {
  /** Number of steps (bars). */
  total: number;
  /** Current step, 1-based. Bars up to and including it are filled. */
  current: number;
  /** Visible text from the dictionary, e.g. "Step 2 of 3 · Barber and time". */
  label: string;
  className?: string;
};

/** Booking progress: n bars plus a text label. The bars are decorative; the label carries the meaning. */
export function StepProgress({ total, current, label, className }: StepProgressProps) {
  return (
    <div className={className}>
      <div className="flex gap-1.5" aria-hidden="true">
        {Array.from({ length: total }, (_, i) => (
          <div
            key={i}
            data-filled={i < current}
            className={cx("h-1 flex-1 rounded-sm", i < current ? "bg-ink" : "bg-line-strong")}
          />
        ))}
      </div>
      <p className="mt-2 text-xs text-muted">{label}</p>
    </div>
  );
}
