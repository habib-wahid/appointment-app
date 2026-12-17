import { cacheLife, cacheTag } from "next/cache";
import { publicApi } from "@/lib/api/client";
import type { Service } from "@/lib/api/types";

/** Tag for the public service list, for the owner's service editor (W2.4) to expire. */
export const SERVICES_CACHE_TAG = "public-services";

const SERVICES_TIMEOUT_MS = 5000;

/**
 * GET /api/public/services, shared across visitors for a minute. The list is public and
 * carries no cookies, and the owner rarely changes it.
 *
 * Runs at request time only (the caller reads `searchParams` first, and an `expire` under
 * five minutes keeps it out of prerenders too), so `next build` never needs the API.
 * A thrown error is not cached, so the next request tries again. Errors cross the cache
 * boundary as plain `Error`s: the caller shows one retryable message for any failure.
 */
export async function loadServices(): Promise<Service[]> {
  "use cache";
  cacheLife({ stale: 30, revalidate: 60, expire: 120 });
  cacheTag(SERVICES_CACHE_TAG);
  // A hung API must not leave the customer on the skeleton: give up and show the retry message.
  return publicApi.getServices({ signal: AbortSignal.timeout(SERVICES_TIMEOUT_MS) });
}
