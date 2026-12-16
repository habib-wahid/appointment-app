import { describe, expect, test } from "vitest";
import { matchAcceptLanguage, pickLocale } from "./negotiate";

describe("pickLocale", () => {
  test("uses the NEXT_LOCALE cookie first", () => {
    expect(pickLocale({ cookie: "en", acceptLanguage: "bn-BD" })).toBe("en");
    expect(pickLocale({ cookie: "bn", acceptLanguage: "en-US" })).toBe("bn");
  });

  test("ignores an unsupported cookie value and falls back to Accept-Language", () => {
    expect(pickLocale({ cookie: "fr", acceptLanguage: "en-GB,en;q=0.9" })).toBe("en");
  });

  test("maps bn* to bn and en* to en from Accept-Language", () => {
    expect(pickLocale({ acceptLanguage: "bn-BD,bn;q=0.9" })).toBe("bn");
    expect(pickLocale({ acceptLanguage: "en-US,en;q=0.9" })).toBe("en");
    expect(pickLocale({ acceptLanguage: "EN-gb" })).toBe("en");
  });

  test("defaults to bn with no cookie and no usable header", () => {
    expect(pickLocale({})).toBe("bn");
    expect(pickLocale({ acceptLanguage: "fr-FR,de;q=0.8" })).toBe("bn");
    expect(pickLocale({ cookie: null, acceptLanguage: null })).toBe("bn");
  });
});

describe("matchAcceptLanguage", () => {
  test("picks the supported language with the highest quality", () => {
    expect(matchAcceptLanguage("fr;q=1, en;q=0.5, bn;q=0.8")).toBe("bn");
    expect(matchAcceptLanguage("fr, en-US;q=0.7")).toBe("en");
  });

  test("keeps header order for equal quality", () => {
    expect(matchAcceptLanguage("en, bn")).toBe("en");
  });

  test("skips languages with q=0 and the * wildcard", () => {
    expect(matchAcceptLanguage("en;q=0, *;q=0.5")).toBeUndefined();
    expect(matchAcceptLanguage("")).toBeUndefined();
  });
});
