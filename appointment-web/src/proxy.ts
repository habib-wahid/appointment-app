import { NextResponse, type NextRequest } from "next/server";
import { LOCALE_COOKIE, locales } from "@/i18n/config";
import { pickLocale } from "@/i18n/negotiate";

/** Redirects any path without a locale prefix to /<locale>/... (cookie → Accept-Language → bn). */
export function proxy(request: NextRequest) {
  const { pathname } = request.nextUrl;
  const hasLocalePrefix = locales.some(
    (locale) => pathname === `/${locale}` || pathname.startsWith(`/${locale}/`),
  );
  if (hasLocalePrefix) return;

  const locale = pickLocale({
    cookie: request.cookies.get(LOCALE_COOKIE)?.value,
    acceptLanguage: request.headers.get("accept-language"),
  });
  const url = request.nextUrl.clone();
  url.pathname = `/${locale}${pathname === "/" ? "" : pathname}`;
  const response = NextResponse.redirect(url);
  // The target depends on the visitor's cookie and language, so shared caches must not reuse it.
  response.headers.set("Cache-Control", "private, no-store");
  response.headers.set("Vary", "Cookie, Accept-Language");
  return response;
}

export const config = {
  // Skip the backend proxy (/api), Next internals (/_next) and files with an extension (favicon.ico, images).
  matcher: ["/((?!api|_next|.*\\..*).*)"],
};
