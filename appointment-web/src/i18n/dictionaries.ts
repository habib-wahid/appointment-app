import "server-only";
import type { Locale } from "./config";
import type en from "./dictionaries/en.json";

export { hasLocale, locales, defaultLocale, type Locale } from "./config";

/**
 * The shape of every dictionary, taken from en.json. bn.json must match it: a key missing
 * from bn.json is a type error below, and a component using a key that does not exist is a
 * type error at the call site (`dict.home.missing`).
 */
export type Dictionary = typeof en;

const dictionaries: Record<Locale, () => Promise<Dictionary>> = {
  bn: () => import("./dictionaries/bn.json").then((module) => module.default),
  en: () => import("./dictionaries/en.json").then((module) => module.default),
};

/** Loads the dictionary for a locale. Server only, so dictionaries never reach the client bundle. */
export function getDictionary(locale: Locale): Promise<Dictionary> {
  return dictionaries[locale]();
}
