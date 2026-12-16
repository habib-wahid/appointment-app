import "server-only";
import { redirect } from "next/navigation";
import type { Locale } from "@/i18n/config";
import { ApiError, adminApi } from "@/lib/api/client";
import { forwardedCookies } from "@/lib/api/server";
import type { AdminSession } from "@/lib/api/types";
import { loginPath } from "./paths";

/**
 * The admin guard (A8, ADR 0004). Asks the backend, the real gate, who is logged in
 * by forwarding the browser's cookies to GET /api/admin/session. On 401 it redirects
 * to the login page with `next` set to `path`, the page being shown. Other failures
 * are thrown, so an API outage shows an error rather than a login loop.
 *
 * Every page under app/[lang]/admin/(owner) calls this itself. A layout is not enough:
 * layouts do not re-render on client navigation, and they do not know the page's path.
 * It reads request headers, so call it inside <Suspense> (the (owner) layout has one)
 * and never inside "use cache".
 */
export async function requireOwnerSession(lang: Locale, path: string): Promise<AdminSession> {
  try {
    return await adminApi.getSession({ cookie: await forwardedCookies() });
  } catch (error) {
    if (error instanceof ApiError && error.status === 401) redirect(loginPath(lang, path));
    throw error;
  }
}
