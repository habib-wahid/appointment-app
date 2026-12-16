/**
 * Maps a failed API call to the UI state key a screen renders (design states in
 * docs/design/README.md). No user-facing copy here: each screen looks the key up
 * in the i18n dictionaries.
 */
import { ApiError, NetworkError } from "./client";

export const ERROR_STATES = [
  "slotTaken",
  "phoneLimit",
  "tooLate",
  "tooSoon",
  "tooEarlyForNoShow",
  "unauthenticated",
  "rateLimited",
  "offline",
  "unexpected",
] as const;

export type ErrorState = (typeof ERROR_STATES)[number];

/** `ProblemDetail.rule` → state. Rules not listed here fall through to the status checks. */
export const RULE_STATES: Readonly<Record<string, ErrorState>> = {
  BR1: "slotTaken", // 409 on booking / reschedule: SlotTaken screen, uses extras.alternatives
  BR10: "phoneLimit", // 409 on booking: PhoneLimit screen, uses extras.upcomingBookings
  BR7: "tooLate", // 422 on cancel / reschedule: TooLate screen
  BR6: "tooSoon", // 422 on booking: minimum notice not met
  BR11: "tooEarlyForNoShow", // 422 on status change to NO_SHOW before the grace period
};

export function toErrorState(error: unknown): ErrorState {
  // Only the browser losing its connection is "offline"; a server render that cannot
  // reach the API is a backend outage.
  if (error instanceof NetworkError) return error.onServer ? "unexpected" : "offline";
  if (!(error instanceof ApiError)) return "unexpected";
  const byRule = error.rule && Object.hasOwn(RULE_STATES, error.rule) ? RULE_STATES[error.rule] : undefined;
  if (byRule) return byRule;
  if (error.status === 401) return "unauthenticated";
  if (error.status === 429) return "rateLimited";
  return "unexpected";
}
