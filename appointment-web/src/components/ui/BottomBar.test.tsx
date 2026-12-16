import { render, screen } from "@testing-library/react";
import { expect, test } from "vitest";
import { BottomBar } from "./BottomBar";
import { Button } from "./Button";

test("shows the summary next to the action", () => {
  render(
    <BottomBar summary={{ title: "Mon 14 Dec · 4:30 PM", detail: "First free barber" }}>
      <Button href="/book/details" size="md">
        Continue
      </Button>
    </BottomBar>,
  );
  expect(screen.getByText("Mon 14 Dec · 4:30 PM")).toBeInTheDocument();
  expect(screen.getByText("First free barber")).toBeInTheDocument();
  expect(screen.getByRole("link", { name: "Continue" })).toBeInTheDocument();
});

test("renders only the action when there is no summary", () => {
  render(
    <BottomBar>
      <Button fullWidth>Confirm booking</Button>
    </BottomBar>,
  );
  expect(screen.getByRole("button", { name: "Confirm booking" })).toBeInTheDocument();
});
