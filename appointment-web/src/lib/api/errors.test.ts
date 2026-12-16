import { describe, expect, it } from "vitest";
import { ApiError, NetworkError } from "./client";
import { ERROR_STATES, toErrorState, type ErrorState } from "./errors";
import {
  phoneLimitProblem,
  rateLimitedProblem,
  slotTakenProblem,
  tooEarlyForNoShowProblem,
  tooLateProblem,
  tooSoonProblem,
  unauthenticatedProblem,
  validationProblem,
} from "./fixtures";
import type { ProblemDetail } from "./types";

const cases: [string, ProblemDetail, ErrorState][] = [
  ["BR1 → slotTaken", slotTakenProblem, "slotTaken"],
  ["BR10 → phoneLimit", phoneLimitProblem, "phoneLimit"],
  ["BR7 → tooLate", tooLateProblem, "tooLate"],
  ["BR6 → tooSoon", tooSoonProblem, "tooSoon"],
  ["BR11 → tooEarlyForNoShow", tooEarlyForNoShowProblem, "tooEarlyForNoShow"],
  ["401 → unauthenticated", unauthenticatedProblem, "unauthenticated"],
  ["429 → rateLimited", rateLimitedProblem, "rateLimited"],
  ["unmapped rule → unexpected", { status: 422, rule: "BR5" }, "unexpected"],
  ["illegal transition (code only) → unexpected", { status: 422, code: "ILLEGAL_TRANSITION" }, "unexpected"],
  ["400 VALIDATION_FAILED → unexpected", validationProblem, "unexpected"],
  ["500 → unexpected", { status: 500, code: "INTERNAL_ERROR" }, "unexpected"],
  ["404 → unexpected", { status: 404 }, "unexpected"],
];

describe("toErrorState", () => {
  it.each(cases)("%s", (_name, problem, expected) => {
    expect(toErrorState(new ApiError(problem))).toBe(expected);
  });

  it("maps a network failure to offline", () => {
    expect(toErrorState(new NetworkError(new TypeError("Failed to fetch"), false))).toBe("offline");
  });

  it("maps a server-side network failure (API unreachable) to unexpected, not offline", () => {
    expect(toErrorState(new NetworkError(new TypeError("fetch failed"), true))).toBe("unexpected");
  });

  it("ignores rule names that are Object.prototype keys", () => {
    expect(toErrorState(new ApiError({ status: 422, rule: "constructor" }))).toBe("unexpected");
  });

  it("maps anything else to unexpected", () => {
    expect(toErrorState(new Error("boom"))).toBe("unexpected");
    expect(toErrorState("nope")).toBe("unexpected");
  });

  it("only returns known state keys", () => {
    for (const [, problem] of cases) {
      expect(ERROR_STATES).toContain(toErrorState(new ApiError(problem)));
    }
  });
});
