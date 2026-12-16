import { describe, expect, it } from "vitest";
import { adminHomePath, loginPath, safeNextPath } from "./paths";

describe("safeNextPath (A8: where to go after login)", () => {
  it.each([
    ["/bn/admin", "/bn/admin"],
    ["/bn/admin/reports", "/bn/admin/reports"],
    ["/en/admin/settings/services/s1?tab=price#top", "/en/admin/settings/services/s1?tab=price#top"],
  ])("keeps a same-origin admin path %s", (next, expected) => {
    expect(safeNextPath(next, "bn")).toBe(expected);
  });

  it.each([
    ["missing", null],
    ["empty", ""],
    ["protocol-relative", "//evil.example/bn/admin"],
    ["backslash host", "/\\evil.example/bn/admin"],
    ["backslash anywhere", "/bn/admin\\..\\..\\evil"],
    ["absolute https URL", "https://evil.example/bn/admin"],
    ["javascript URL", "javascript:alert(1)"],
    ["relative path", "bn/admin"],
    ["encoded slash host", "/%2F%2Fevil.example"],
    ["control characters", "/bn/admin\n//evil"],
    ["tab trick", "/\t/evil.example"],
    ["non-admin page", "/bn/book/time"],
    ["unknown locale", "/fr/admin"],
    ["admin-looking prefix", "/bn/administrator"],
    ["dot segments out of admin", "/bn/admin/../../evil"],
    ["the login page itself", "/bn/admin/login?next=/bn/admin"],
  ])("falls back to the admin home for %s", (_name, next) => {
    expect(safeNextPath(next, "bn")).toBe("/bn/admin");
    expect(safeNextPath(next, "en")).toBe("/en/admin");
  });
});

describe("loginPath", () => {
  it("encodes the page to come back to", () => {
    expect(loginPath("bn", "/bn/admin/reports?date=2026-12-17")).toBe(
      "/bn/admin/login?next=%2Fbn%2Fadmin%2Freports%3Fdate%3D2026-12-17",
    );
  });

  it("points back at the admin home", () => {
    expect(loginPath("en", adminHomePath("en"))).toBe("/en/admin/login?next=%2Fen%2Fadmin");
  });
});
