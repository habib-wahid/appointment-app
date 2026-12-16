import Link from "next/link";
import type { ButtonHTMLAttributes, ComponentProps, ReactNode } from "react";
import { cx, focusRing } from "./cx";

export type ButtonVariant = "primary" | "secondary" | "danger" | "soft" | "quiet";
/** lg = 56px (bottom-bar action), md = 52px (inline main action), sm = 44px (card actions). */
export type ButtonSize = "lg" | "md" | "sm";

type CommonProps = {
  variant?: ButtonVariant;
  size?: ButtonSize;
  fullWidth?: boolean;
  className?: string;
  children: ReactNode;
};

type LinkProps = Omit<ComponentProps<typeof Link>, "href" | "className" | "children">;

export type ButtonProps =
  | (CommonProps & { href?: undefined } & Omit<ButtonHTMLAttributes<HTMLButtonElement>, "className" | "children">)
  | (CommonProps & { href: string } & LinkProps);

const variants: Record<ButtonVariant, string> = {
  primary: "bg-ink text-surface border border-ink",
  secondary: "bg-surface text-ink border border-ink",
  danger: "bg-surface text-danger border border-line-strong hover:border-danger",
  soft: "bg-soft text-ink border border-soft hover:border-line-strong",
  quiet: "bg-transparent text-ink border border-transparent underline underline-offset-4 hover:bg-soft",
};

const sizes: Record<ButtonSize, string> = {
  lg: "min-h-14 px-7 rounded-field text-base",
  md: "min-h-13 px-7 rounded-field text-[15px]",
  sm: "min-h-11 px-4 rounded-control text-sm",
};

/**
 * Main action control. Renders a `<button>` by default, or a Next `Link` with
 * the same look when `href` is given. No hooks, so it works in Server Components;
 * pass `onClick` only from a Client Component.
 */
export function Button(props: ButtonProps) {
  const { variant = "primary", size = "lg", fullWidth = false, className, children } = props;
  const classes = cx(
    "inline-flex items-center justify-center gap-2 text-center font-semibold no-underline transition-colors",
    "disabled:cursor-not-allowed disabled:border-line-strong disabled:bg-neutral-chip disabled:text-disabled",
    focusRing,
    variants[variant],
    sizes[size],
    fullWidth && "w-full",
    className,
  );

  if (props.href !== undefined) {
    // eslint-disable-next-line @typescript-eslint/no-unused-vars
    const { variant: _v, size: _s, fullWidth: _f, className: _c, children: _ch, href, ...rest } = props;
    return (
      <Link href={href} className={classes} {...rest}>
        {children}
      </Link>
    );
  }

  // eslint-disable-next-line @typescript-eslint/no-unused-vars
  const { variant: _v, size: _s, fullWidth: _f, className: _c, children: _ch, href: _h, type = "button", ...rest } = props;
  return (
    <button type={type} className={classes} {...rest}>
      {children}
    </button>
  );
}
