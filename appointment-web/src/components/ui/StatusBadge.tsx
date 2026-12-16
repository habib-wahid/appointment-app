import { cx } from "./cx";

export type AppointmentStatus = "booked" | "arrived" | "completed" | "noShow" | "cancelled";

export type StatusBadgeProps = {
  status: AppointmentStatus;
  /** Visible text from the dictionary, e.g. "Booked" / "বুক করা". */
  label: string;
  /** sm = 11px (Today list), md = 12px (Confirmed, Manage). */
  size?: "sm" | "md";
  className?: string;
};

const tones: Record<AppointmentStatus, string> = {
  booked: "bg-info-soft text-info-ink",
  arrived: "bg-gold-soft text-gold-ink",
  completed: "bg-success-soft text-success-ink",
  noShow: "bg-danger-soft text-danger-ink",
  cancelled: "bg-neutral-chip text-body",
};

/** Appointment status pill. Colours follow docs/design/README.md. */
export function StatusBadge({ status, label, size = "sm", className }: StatusBadgeProps) {
  return (
    <span
      data-status={status}
      className={cx(
        "inline-flex shrink-0 items-center whitespace-nowrap rounded-full font-semibold",
        size === "sm" ? "px-2.5 py-0.5 text-[11px]" : "px-2.5 py-1 text-xs",
        tones[status],
        className,
      )}
    >
      {label}
    </span>
  );
}
