// Locale constants shared by the proxy, server code and client components.
// Keep this file free of server-only imports so the proxy and LocaleToggle can use it.

export const locales = ["bn", "en"] as const;

export type Locale = (typeof locales)[number];

export const defaultLocale: Locale = "bn";

/** Cookie that remembers the visitor's chosen locale (set by LocaleToggle, read by proxy.ts). */
export const LOCALE_COOKIE = "NEXT_LOCALE";

export function hasLocale(value: string | undefined | null): value is Locale {
  return (locales as readonly string[]).includes(value ?? "");
}
