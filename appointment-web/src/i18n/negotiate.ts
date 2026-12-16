import { defaultLocale, hasLocale, locales, type Locale } from "./config";

/**
 * Picks the locale for a request that has no locale in its path:
 * the NEXT_LOCALE cookie, then Accept-Language (bn* → bn, en* → en), then the default (bn).
 * Pure so it can be unit-tested without a request.
 */
export function pickLocale({
  cookie,
  acceptLanguage,
}: {
  cookie?: string | null;
  acceptLanguage?: string | null;
}): Locale {
  if (hasLocale(cookie)) return cookie;
  return matchAcceptLanguage(acceptLanguage) ?? defaultLocale;
}

/** Returns the first supported locale in an Accept-Language header, by quality, or undefined. */
export function matchAcceptLanguage(header: string | null | undefined): Locale | undefined {
  if (!header) return undefined;

  const ranges = header
    .split(",")
    .map((part, index) => {
      const [tag, ...params] = part.trim().split(";");
      const qParam = params.map((p) => p.trim()).find((p) => p.startsWith("q="));
      const q = qParam ? Number(qParam.slice(2)) : 1;
      return {
        language: tag.trim().split("-")[0].toLowerCase(),
        q: Number.isFinite(q) ? q : 0,
        index,
      };
    })
    .filter((range) => range.q > 0)
    // Highest quality first; equal quality keeps header order.
    .sort((a, b) => b.q - a.q || a.index - b.index);

  return ranges.map((range) => range.language).find((language): language is Locale =>
    (locales as readonly string[]).includes(language),
  );
}
