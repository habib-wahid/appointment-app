"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { LOCALE_COOKIE, locales, type Locale } from "@/i18n/config";

type Labels = { label: string; enName: string } & Record<Locale, string>;

const ONE_YEAR_SECONDS = 60 * 60 * 24 * 365;

/** Swaps the leading /<locale> segment of a path, e.g. /bn/book/time → /en/book/time. */
export function pathForLocale(pathname: string, locale: Locale): string {
  const segments = pathname.split("/");
  if ((locales as readonly string[]).includes(segments[1] ?? "")) {
    segments[1] = locale;
    return segments.join("/");
  }
  return `/${locale}${pathname === "/" ? "" : pathname}`;
}

function rememberLocale(locale: Locale) {
  document.cookie = `${LOCALE_COOKIE}=${locale}; path=/; max-age=${ONE_YEAR_SECONDS}; samesite=lax`;
}

/** EN / বাংলা pill from the canvas (Main). Links to the current page in each locale. */
export function LocaleToggle({ locale, labels }: { locale: Locale; labels: Labels }) {
  const pathname = usePathname() ?? `/${locale}`;
  const order: Locale[] = ["en", "bn"]; // as on the canvas

  return (
    <nav
      aria-label={labels.label}
      className="flex shrink-0 rounded-full border border-line-strong bg-surface p-[3px]"
    >
      {order.map((target) => {
        const active = target === locale;
        return (
          <Link
            key={target}
            href={pathForLocale(pathname, target)}
            hrefLang={target}
            prefetch={false} // language switches are rare; save data on metered connections
            lang={target}
            aria-current={active ? "true" : undefined}
            onClick={() => rememberLocale(target)}
            // 32px pill as designed; the ::before layer grows the touch target to 44px.
            className={`relative flex h-8 min-w-11 items-center justify-center rounded-full px-3 font-semibold before:absolute before:inset-x-0 before:-inset-y-1.5 before:content-[''] focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ink ${
              target === "bn" ? "font-bangla text-[13px]" : "text-xs"
            } ${active ? "bg-ink text-surface" : "text-ink"}`}
          >
            {labels[target]}
            {/* "EN" alone is read as letters; add the full name for screen readers. */}
            {target === "en" ? <span className="sr-only">{`, ${labels.enName}`}</span> : null}
          </Link>
        );
      })}
    </nav>
  );
}
