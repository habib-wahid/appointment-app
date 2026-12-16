import Link from "next/link";
import type { ReactNode } from "react";
import { cx, focusRing } from "./cx";

export type AdminNavItem = {
  href: string;
  label: string;
  /** Decorative icon element, e.g. `<CalendarIcon />` from this folder. */
  icon: ReactNode;
  /** `prefix` also marks the item current on its sub-pages (e.g. Settings → /admin/settings/hours). Default `exact`. */
  match?: "exact" | "prefix";
};

export type AdminNavProps = {
  items: AdminNavItem[];
  /** href of the page being shown; that item gets aria-current="page". */
  currentHref: string;
  /** Accessible name of the nav landmark, from the dictionary. */
  label: string;
  className?: string;
};

/** Owner bottom navigation (Today · Reports · Settings). */
export function AdminNav({ items, currentHref, label, className }: AdminNavProps) {
  return (
    <nav
      aria-label={label}
      className={cx(
        "sticky bottom-0 mt-auto border-t border-line bg-surface px-3 pt-2 pb-[max(20px,env(safe-area-inset-bottom))]",
        className,
      )}
    >
      <ul className="grid grid-cols-3">
        {items.map((item) => {
          const current =
            item.href === currentHref || (item.match === "prefix" && currentHref.startsWith(`${item.href}/`));
          return (
            <li key={item.href}>
              <Link
                href={item.href}
                aria-current={current ? "page" : undefined}
                className={cx(
                  "flex min-h-11 flex-col items-center gap-1 rounded-control py-2 text-xs no-underline",
                  current ? "font-semibold text-ink" : "font-medium text-muted hover:text-ink",
                  focusRing,
                )}
              >
                <span aria-hidden="true" className="flex">
                  {item.icon}
                </span>
                {item.label}
              </Link>
            </li>
          );
        })}
      </ul>
    </nav>
  );
}
