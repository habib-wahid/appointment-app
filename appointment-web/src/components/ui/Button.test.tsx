import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, test, vi } from "vitest";
import { Button } from "./Button";

describe("Button", () => {
  test("renders a button of type button by default and handles clicks", async () => {
    const onClick = vi.fn();
    render(<Button onClick={onClick}>Continue</Button>);
    const button = screen.getByRole("button", { name: "Continue" });
    expect(button).toHaveAttribute("type", "button");
    await userEvent.click(button);
    expect(onClick).toHaveBeenCalledOnce();
  });

  test("renders a link with the given href when href is passed", () => {
    render(<Button href="/book/details">Continue</Button>);
    expect(screen.getByRole("link", { name: "Continue" })).toHaveAttribute("href", "/book/details");
    expect(screen.queryByRole("button")).not.toBeInTheDocument();
  });

  test.each(["primary", "secondary", "danger", "soft", "quiet"] as const)("renders the %s variant", (variant) => {
    render(<Button variant={variant}>Action</Button>);
    expect(screen.getByRole("button", { name: "Action" })).toBeInTheDocument();
  });

  test("applies variant, size and full-width styles", () => {
    render(
      <>
        <Button variant="primary" size="lg" fullWidth>
          Confirm booking
        </Button>
        <Button variant="danger" size="sm">
          No-show
        </Button>
      </>,
    );
    const primary = screen.getByRole("button", { name: "Confirm booking" });
    expect(primary).toHaveClass("bg-ink", "min-h-14", "w-full");
    const danger = screen.getByRole("button", { name: "No-show" });
    expect(danger).toHaveClass("text-danger", "min-h-11");
    expect(danger).not.toHaveClass("w-full");
  });

  test("disabled button does not fire clicks", async () => {
    const onClick = vi.fn();
    render(
      <Button disabled onClick={onClick}>
        Save
      </Button>,
    );
    const button = screen.getByRole("button", { name: "Save" });
    expect(button).toBeDisabled();
    await userEvent.click(button);
    expect(onClick).not.toHaveBeenCalled();
  });

  test("submit type is kept when asked for", () => {
    render(<Button type="submit">Log in</Button>);
    expect(screen.getByRole("button", { name: "Log in" })).toHaveAttribute("type", "submit");
  });
});
