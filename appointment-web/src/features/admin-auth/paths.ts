// Admin URLs shared by the login form (browser) and the session guard (server).
// No server-only imports here.
import { hasLocale, type Locale } from "@/i18n/config";

export function adminHomePath(lang: Locale): string {
  return `/${lang}/admin`;
}

/** The login page, remembering which admin page to come back to. */
export function loginPath(lang: Locale, next?: string): string {
  const base = `/${lang}/admin/login`;
  return next ? `${base}?next=${encodeURIComponent(next)}` : base;
}

// A throwaway origin to resolve `next` against: anything that leaves it is not same-origin.
const PROBE_ORIGIN = "https://same-origin.invalid";

/**
 * Validates the `next` query value of the login page (open-redirect guard). Only an
 * admin page of this app (`/bn/admin…` or `/en/admin…`, not the login page) is kept,
 * as a path; anything else, including `//host`, `/\host`, absolute URLs, backslashes,
 * control characters and dot segments that climb out of /admin, gives the admin home.
 */
export function safeNextPath(next: string | null | undefined, lang: Locale): string {
  const fallback = adminHomePath(lang);
  if (!next || !next.startsWith("/") || next.startsWith("//")) return fallback;
  // Browsers treat "\" like "/" and drop tabs and newlines, so "/\evil" or "/\t/evil" can become "//evil".
  if (/[\\\u0000-\u001f\u007f]/.test(next)) return fallback;

  let url: URL;
  try {
    url = new URL(next, PROBE_ORIGIN);
  } catch {
    return fallback;
  }
  if (url.origin !== PROBE_ORIGIN) return fallback;

  // Check the normalised path (dot segments resolved), not the raw string.
  const [, locale, section, page] = url.pathname.split("/");
  if (!hasLocale(locale) || section !== "admin" || page === "login") return fallback;
  return `${url.pathname}${url.search}${url.hash}`;
}
