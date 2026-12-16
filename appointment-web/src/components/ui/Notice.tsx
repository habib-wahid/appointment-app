import type { HTMLAttributes, ReactNode, Ref } from "react";
import { cx } from "./cx";
import { AlertIcon, BellIcon, CheckIcon, ClockIcon, InfoIcon, MailIcon, PhoneIcon } from "./icons";

export type NoticeTone = "soft" | "success" | "warning" | "danger";
export type NoticeIcon = "info" | "check" | "clock" | "alert" | "bell" | "mail" | "phone";

export type NoticeProps = Omit<HTMLAttributes<HTMLDivElement>, "title"> & {
  /** For focusing the notice, e.g. an error summary after a failed submit. */
  ref?: Ref<HTMLDivElement>;
  tone?: NoticeTone;
  /** Leading icon; defaults by tone (soft → info, success → check, warning → clock, danger → alert). */
  icon?: NoticeIcon;
  /** Optional bold first line. */
  title?: ReactNode;
  children: ReactNode;
};

const toneClasses: Record<NoticeTone, { box: string; icon: string; text: string }> = {
  soft: { box: "bg-soft", icon: "text-gold-ink", text: "text-body" },
  success: { box: "bg-success-soft", icon: "text-success-ink", text: "text-success-ink" },
  warning: { box: "bg-gold-soft", icon: "text-gold-ink", text: "text-gold-ink" },
  danger: { box: "bg-danger-soft", icon: "text-danger-ink", text: "text-danger-ink" },
};

const defaultIcon: Record<NoticeTone, NoticeIcon> = {
  soft: "info",
  success: "check",
  warning: "clock",
  danger: "alert",
};

const icons = {
  info: InfoIcon,
  check: CheckIcon,
  clock: ClockIcon,
  alert: AlertIcon,
  bell: BellIcon,
  mail: MailIcon,
  phone: PhoneIcon,
} as const;

/**
 * Inline message box. Pass `role="status"` or `role="alert"` when the notice
 * appears in response to an action so screen readers announce it.
 */
export function Notice({ tone = "soft", icon, title, children, className, ...rest }: NoticeProps) {
  const t = toneClasses[tone];
  const IconComponent = icons[icon ?? defaultIcon[tone]];
  return (
    <div className={cx("flex items-start gap-2.5 rounded-field px-4 py-3.5", t.box, className)} {...rest}>
      <IconComponent size={18} className={cx("mt-px shrink-0", t.icon)} />
      <div className={cx("text-[13px] leading-[1.45]", t.text)}>
        {title !== undefined && <p className="font-semibold">{title}</p>}
        <div>{children}</div>
      </div>
    </div>
  );
}
