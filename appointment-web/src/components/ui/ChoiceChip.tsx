import type { ButtonHTMLAttributes, ReactNode } from "react";
import { cx, focusRing } from "./cx";

export type ChoiceChipProps = Omit<
  ButtonHTMLAttributes<HTMLButtonElement>,
  "children" | "disabled" | "aria-pressed" | "type"
> & {
  /** Main text, e.g. "4:30", "14", "Karim". */
  label: ReactNode;
  /** Optional second line, e.g. "Mon", "Free now", "30 min". */
  caption?: ReactNode;
  /** Where the caption sits: above the label (date chips), below it (barber chips), or at the end of the row (service chips). */
  captionPlacement?: "above" | "below" | "end";
  /** Green caption, as used for "Free now". */
  captionTone?: "muted" | "success";
  /** Optional decorative element above the text, e.g. a barber avatar (hidden from screen readers). */
  leading?: ReactNode;
  selected?: boolean;
  /** Taken, off or not enough time: dashed border and disabled. */
  unavailable?: boolean;
  /** Strike through the label of an unavailable chip (taken time slots). */
  strikeThrough?: boolean;
  /** `tile` (12px radius) for slot/date/service grids, `card` (14px radius) for barber tiles with an avatar, `pill` for filter rows. */
  shape?: "tile" | "card" | "pill";
  /** Label size: xs = 12px (barber tile), sm = 14px (slots), base = 16px (date number). Pills are 13px. */
  labelSize?: "xs" | "sm" | "base";
  /** Label weight when not selected; selected chips are always semibold. Pills are always semibold. */
  labelWeight?: "medium" | "semibold";
};

/**
 * Selectable chip for barber, date, slot, duration and reason pickers.
 * Selected = ink fill + aria-pressed="true". No hooks, so it renders in a Server
 * Component; the picker that owns the selection passes `onClick`.
 */
export function ChoiceChip({
  label,
  caption,
  captionPlacement = "below",
  captionTone = "muted",
  leading,
  selected = false,
  unavailable = false,
  strikeThrough = false,
  shape = "tile",
  labelSize = "sm",
  labelWeight = "medium",
  className,
  ...rest
}: ChoiceChipProps) {
  const isSelected = selected && !unavailable;
  const captionColor = unavailable
    ? "text-disabled"
    : captionTone === "success"
      ? isSelected
        ? "text-success-soft"
        : "text-success-ink"
      : isSelected
        ? "text-on-ink-muted"
        : "text-muted";

  const captionEl =
    caption !== undefined ? (
      <span
        className={cx(
          captionPlacement === "below" && cx("text-[11px]", unavailable ? "font-normal" : "font-semibold"),
          captionPlacement === "above" && "text-[11px] font-normal",
          captionPlacement === "end" && "text-xs font-normal",
          captionColor,
        )}
      >
        {caption}
      </span>
    ) : null;

  const labelEl = (
    <span
      className={cx(
        shape === "pill" ? "text-[13px]" : labelSize === "xs" ? "text-xs" : labelSize === "base" ? "text-base" : "text-sm",
        isSelected || shape === "pill" || labelWeight === "semibold" ? "font-semibold" : "font-medium",
        strikeThrough && unavailable && "line-through",
      )}
    >
      {label}
    </span>
  );

  return (
    <button
      type="button"
      aria-pressed={isSelected}
      disabled={unavailable}
      className={cx(
        "flex min-h-11 min-w-11 items-center gap-0.5 transition-colors",
        captionPlacement === "end"
          ? "flex-row justify-between gap-2 px-3 text-left"
          : "flex-col justify-center px-1 text-center",
        leading !== undefined && "gap-1.5 py-2.5",
        shape === "pill" ? "rounded-full px-3.5" : shape === "card" ? "rounded-field" : "rounded-control",
        isSelected
          ? "border border-ink bg-ink text-surface"
          : unavailable
            ? "cursor-not-allowed border border-dashed border-line-strong bg-transparent text-disabled"
            : shape === "pill"
              ? "border border-line-strong bg-surface text-ink hover:border-ink"
              : "border border-line bg-surface text-ink hover:border-line-strong",
        focusRing,
        className,
      )}
      {...rest}
    >
      {/* The {" "} text nodes keep the two lines apart in the accessible name ("Mon 14");
          flex layout ignores them visually. */}
      {leading !== undefined && (
        <span aria-hidden="true" className="flex">
          {leading}
        </span>
      )}
      {captionPlacement === "above" && captionEl && <>{captionEl} </>}
      {labelEl}
      {captionPlacement !== "above" && captionEl && <> {captionEl}</>}
    </button>
  );
}
