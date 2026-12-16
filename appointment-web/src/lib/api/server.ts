/**
 * Server-only helper for admin calls made from Server Components or Server Functions.
 * Importing `next/headers` makes Next fail the build if a Client Component imports this file.
 *
 *   const today = await adminApi.getToday(date, { cookie: await forwardedCookies() });
 *
 * `headers()` is a request-time API: under `cacheComponents` the calling component must
 * sit inside <Suspense> and must not use `"use cache"`.
 */
import { headers } from "next/headers";

/**
 * The incoming request's `Cookie` header, unchanged, for `CallOptions.cookie`.
 * Forwarding the raw header (as the Next `headers` docs do for `authorization`)
 * keeps cookie values byte-for-byte, so the session and XSRF-TOKEN cookies reach
 * Spring exactly as the browser sent them.
 */
export async function forwardedCookies(): Promise<string | undefined> {
  return (await headers()).get("cookie") ?? undefined;
}
