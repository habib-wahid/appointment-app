import { expect, test } from "vitest";
import { bookTimePath, selectedServiceId } from "./paths";

test("bookTimePath carries the chosen service to W1.2 (C1)", () => {
  expect(bookTimePath("bn", "svc-haircut")).toBe("/bn/book/time?service=svc-haircut");
  expect(bookTimePath("en", "a b&c")).toBe("/en/book/time?service=a%20b%26c");
});

test("selectedServiceId keeps only an id that is in the list", () => {
  const ids = [{ id: "svc-haircut" }, { id: "svc-facial" }];
  expect(selectedServiceId("svc-facial", ids)).toBe("svc-facial");
  expect(selectedServiceId("svc-gone", ids)).toBeUndefined();
  expect(selectedServiceId(["svc-haircut", "svc-facial"], ids)).toBe("svc-haircut");
  expect(selectedServiceId(undefined, ids)).toBeUndefined();
});
