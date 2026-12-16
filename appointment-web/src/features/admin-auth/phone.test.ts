import { describe, expect, it } from "vitest";
import { toLoginPhone } from "./phone";

describe("toLoginPhone", () => {
  it.each([
    ["1811 000000", "+8801811000000"],
    ["1811-000-000", "+8801811000000"],
    ["01811000000", "+8801811000000"],
    ["8801811000000", "+8801811000000"],
    ["+880 1811 000000", "+8801811000000"],
    ["  1811000000 ", "+8801811000000"],
  ])("adds the +880 prefix to %s", (input, expected) => {
    expect(toLoginPhone(input)).toBe(expected);
  });

  it("returns an empty string when there are no digits", () => {
    expect(toLoginPhone("  ")).toBe("");
  });
});
