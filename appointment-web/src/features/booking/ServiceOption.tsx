import type { ButtonHTMLAttributes } from "react";
import { CheckIcon, ClockIcon } from "@/components/ui";
import { cx, focusRing } from "@/components/ui/cx";

export type ServiceOptionProps = Omit<
  ButtonHTMLAttributes<HTMLButtonElement>,
  "children" | "aria-pressed" | "type"
> & {
  name: string;
  /** Formatted, e.g. "30 min" / "৩০ মিনিট". */
  duration: string;
  /** Formatted, e.g. "৳300" / "৳৩০০". */
  price: string;
  selected?: boolean;
  /** Bangla runs one step larger on the canvas (MainBn). */
  large?: boolean;
};

/**
 * One service card on Choose a service (canvas: Main / MainBn). Unlike ChoiceChip, the
 * selected card stays white with a 2px ink border and a check, as designed. No hooks.
 */
export function ServiceOption({ name, duration, price, selected = false, large = false, className, ...rest }: ServiceOptionProps) {
  const textSize = large ? "text-[17px]" : "text-base";
  return (
    <button
      type="button"
      aria-pressed={selected}
      className={cx(
        "flex min-h-18 w-full items-center justify-between gap-3 rounded-field bg-surface text-left text-ink transition-colors",
        selected ? "border-2 border-ink px-[15px] py-[13px]" : "border border-line px-4 py-3.5 hover:border-line-strong",
        focusRing,
        className,
      )}
      {...rest}
    >
      {/* {" "} keeps name, duration and price apart in the accessible name. */}
      <span className={cx("flex min-w-0 flex-col", large ? "gap-0.5" : "gap-1")}>
        <span className={cx("font-semibold break-words", textSize)}>{name}</span>{" "}
        <span className={cx("flex items-center gap-1.5 text-muted", large ? "text-sm" : "text-[13px]")}>
          <ClockIcon size={14} aria-hidden="true" />
          {duration}
        </span>
      </span>{" "}
      <span className="flex shrink-0 items-center gap-2.5">
        <span className={cx("font-semibold", textSize)}>{price}</span>
        {selected && (
          <span aria-hidden="true" className="flex size-6 items-center justify-center rounded-full bg-ink text-surface">
            <CheckIcon size={14} strokeWidth={3} />
          </span>
        )}
      </span>
    </button>
  );
}
