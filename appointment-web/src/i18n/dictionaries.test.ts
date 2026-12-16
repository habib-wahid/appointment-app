import { expect, test } from "vitest";
import bn from "./dictionaries/bn.json";
import en from "./dictionaries/en.json";
import { getDictionary } from "./dictionaries";

function keyPaths(value: unknown, prefix = ""): string[] {
  if (value === null || typeof value !== "object") return [prefix];
  return Object.entries(value).flatMap(([key, child]) =>
    keyPaths(child, prefix ? `${prefix}.${key}` : key),
  );
}

test("bn.json and en.json have exactly the same keys", () => {
  expect(keyPaths(bn).sort()).toEqual(keyPaths(en).sort());
});

test("no dictionary value is empty", () => {
  for (const dict of [bn, en]) {
    for (const path of keyPaths(dict)) {
      const value = path.split(".").reduce<unknown>((node, key) => (node as Record<string, unknown>)[key], dict);
      expect(typeof value === "string" && value.trim().length > 0, path).toBe(true);
    }
  }
});

test("getDictionary loads the requested locale", async () => {
  expect((await getDictionary("bn")).home.comingSoon).toBe(bn.home.comingSoon);
  expect((await getDictionary("en")).home.comingSoon).toBe(en.home.comingSoon);
});
