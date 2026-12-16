import type { InputHTMLAttributes, ReactNode } from "react";
import { cx } from "./cx";
import { AlertIcon } from "./icons";

export type FieldProps = Omit<InputHTMLAttributes<HTMLInputElement>, "id" | "size" | "prefix"> & {
  /** Required: links the label, hint and error to the input (`${id}-hint`, `${id}-error`). */
  id: string;
  label: ReactNode;
  /** Lighter text after the label, e.g. "(optional)". */
  labelNote?: ReactNode;
  /** Fixed text before the input, e.g. "+880" or "৳". */
  prefix?: ReactNode;
  /** Control after the input inside the box, e.g. a show-password button. */
  suffix?: ReactNode;
  /** Help text under the input. May include an icon element. */
  hint?: ReactNode;
  /** Error text; marks the input aria-invalid and shows it in danger colours. */
  error?: ReactNode;
  /** md = 52px (customer forms), sm = 48px (admin forms). */
  size?: "md" | "sm";
  className?: string;
};

/**
 * Label + input with optional prefix, hint and error. No hooks: the caller
 * passes a stable `id`, so this renders in Server Components too.
 */
export function Field({
  id,
  label,
  labelNote,
  prefix,
  suffix,
  hint,
  error,
  size = "md",
  className,
  "aria-describedby": describedBy,
  ...inputProps
}: FieldProps) {
  const has = (node: ReactNode) => node !== undefined && node !== null && node !== false && node !== "";
  const prefixId = has(prefix) ? `${id}-prefix` : undefined;
  const hintId = has(hint) ? `${id}-hint` : undefined;
  const errorId = has(error) ? `${id}-error` : undefined;
  // The prefix ("+880") is announced too, so screen-reader users know not to type it again.
  const describedByIds = [describedBy, prefixId, hintId, errorId].filter(Boolean).join(" ") || undefined;

  return (
    <div className={cx("flex flex-col gap-1.5", className)}>
      <label htmlFor={id} className="text-[13px] font-semibold text-ink">
        {label}
        {labelNote !== undefined && <span className="font-normal text-muted"> {labelNote}</span>}
      </label>
      <div
        className={cx(
          "flex overflow-hidden border bg-surface",
          size === "md" ? "h-13 rounded-field" : "h-12 rounded-control",
          errorId
            ? "border-danger focus-within:ring-2 focus-within:ring-danger"
            : "border-line-strong focus-within:border-ink focus-within:ring-1 focus-within:ring-ink",
        )}
      >
        {prefixId && (
          <span id={prefixId} className="flex items-center border-r border-line pl-3.5 pr-3 text-base font-semibold text-ink">
            {prefix}
          </span>
        )}
        <input
          id={id}
          aria-invalid={errorId ? true : undefined}
          aria-describedby={describedByIds}
          className={cx(
            "min-w-0 flex-1 bg-transparent font-medium text-ink outline-none placeholder:text-muted",
            size === "md" ? "text-base" : "text-[15px]",
            prefixId ? "px-3.5" : size === "md" ? "px-4" : "px-3",
          )}
          {...inputProps}
        />
        {suffix}
      </div>
      {hintId && (
        <p id={hintId} className="flex items-center gap-1.5 text-xs text-muted">
          {hint}
        </p>
      )}
      {errorId && (
        <p id={errorId} className="flex items-center gap-1.5 text-xs font-medium text-danger">
          <AlertIcon size={14} className="shrink-0" />
          {error}
        </p>
      )}
    </div>
  );
}
