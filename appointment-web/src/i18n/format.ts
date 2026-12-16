import type { Locale } from "./config";

/** All times are shown in the salon's time zone, whatever the device's zone is. */
export const SALON_TIME_ZONE = "Asia/Dhaka";

const intlLocale: Record<Locale, string> = {
  bn: "bn-BD",
  en: "en-BD",
};

const numberingSystem: Record<Locale, string> = {
  bn: "beng",
  en: "latn",
};

function toDate(value: string | Date): Date {
  return typeof value === "string" ? new Date(value) : value;
}

/**
 * Formats a BDT amount (the API sends decimal strings like "400.00") as ৳ with the
 * locale's digits: bn → "৳৪০০", en → "৳400". Paisa are shown only when non-zero.
 */
export function formatPrice(amount: string | number, locale: Locale): string {
  const value = typeof amount === "string" ? Number(amount) : amount;
  const number = new Intl.NumberFormat(intlLocale[locale], {
    numberingSystem: numberingSystem[locale],
    minimumFractionDigits: Number.isInteger(value) ? 0 : 2,
    maximumFractionDigits: 2,
  }).format(value);
  return `৳${number}`;
}

/** Formats an ISO instant as a clock time in Asia/Dhaka, e.g. en "2:30 PM", bn "২:৩০ PM". */
export function formatTime(instant: string | Date, locale: Locale): string {
  return new Intl.DateTimeFormat(intlLocale[locale], {
    numberingSystem: numberingSystem[locale],
    timeZone: SALON_TIME_ZONE,
    hour: "numeric",
    minute: "2-digit",
  }).format(toDate(instant));
}

/**
 * Formats an ISO instant as a calendar date in Asia/Dhaka. Defaults to e.g. en "Thu, Dec 17",
 * bn "বৃহস্পতি, ১৭ ডিসে"; pass Intl options to change the parts shown.
 */
export function formatDate(
  instant: string | Date,
  locale: Locale,
  options: Intl.DateTimeFormatOptions = { weekday: "short", day: "numeric", month: "short" },
): string {
  return new Intl.DateTimeFormat(intlLocale[locale], {
    ...options,
    numberingSystem: numberingSystem[locale],
    timeZone: SALON_TIME_ZONE,
  }).format(toDate(instant));
}

/** Formats a whole number with the locale's digits: bn → "৫", en → "5". */
export function formatNumber(value: number, locale: Locale): string {
  return new Intl.NumberFormat(intlLocale[locale], { numberingSystem: numberingSystem[locale] }).format(value);
}
