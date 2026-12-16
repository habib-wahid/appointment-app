// @vitest-environment node
import { readdirSync, readFileSync } from "node:fs";
import { join } from "node:path";
import { fileURLToPath } from "node:url";
import { expect, test } from "vitest";

const ownerDir = fileURLToPath(new URL(".", import.meta.url));

function pages(dir: string): string[] {
  return readdirSync(dir, { withFileTypes: true }).flatMap((entry) => {
    const path = join(dir, entry.name);
    if (entry.isDirectory()) return pages(path);
    return entry.name === "page.tsx" ? [path] : [];
  });
}

// A layout check would not re-run on client navigation, so each owner page guards itself (A8).
test("every page in the (owner) route group calls requireOwnerSession", () => {
  const found = pages(ownerDir);
  expect(found.length).toBeGreaterThan(0);
  for (const page of found) {
    expect(readFileSync(page, "utf8"), page).toMatch(/await requireOwnerSession\(/);
  }
});
