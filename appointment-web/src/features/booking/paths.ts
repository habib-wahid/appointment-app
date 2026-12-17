// Customer booking URLs. The chosen service travels in the query string (`?service=<id>`)
// so each step can be reloaded or shared. No server-only imports here.
import type { Locale } from "@/i18n/config";

/** Step 2, Barber and time (W1.2), for the chosen service. */
export function bookTimePath(lang: Locale, serviceId: string): string {
  return `/${lang}/book/time?service=${encodeURIComponent(serviceId)}`;
}

/**
 * The `service` query value, kept only when it names a service in the list. A repeated
 * parameter keeps the first value; a retired or made-up id gives no selection.
 */
export function selectedServiceId(
  value: string | string[] | undefined,
  services: readonly { id: string }[],
): string | undefined {
  const id = Array.isArray(value) ? value[0] : value;
  return id !== undefined && services.some((s) => s.id === id) ? id : undefined;
}
