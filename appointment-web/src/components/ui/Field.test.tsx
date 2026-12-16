import { render, screen } from "@testing-library/react";
import { describe, expect, test } from "vitest";
import { Field } from "./Field";

describe("Field", () => {
  test("label is wired to the input", () => {
    render(<Field id="name" label="Your name" />);
    const input = screen.getByLabelText("Your name");
    expect(input).toHaveAttribute("id", "name");
    expect(input).not.toHaveAttribute("aria-invalid");
    expect(input).not.toHaveAttribute("aria-describedby");
  });

  test("label note is part of the label", () => {
    render(<Field id="wname" label="Name" labelNote="(optional)" />);
    expect(screen.getByLabelText("Name (optional)")).toBeInTheDocument();
  });

  test("prefix and hint describe the input", () => {
    render(
      <Field id="phone" type="tel" label="Mobile number" prefix="+880" hint="Your booking code comes by SMS" />,
    );
    const input = screen.getByRole("textbox", { name: "Mobile number" });
    expect(input).toHaveAccessibleDescription("+880 Your booking code comes by SMS");
  });

  test("error marks the input invalid and is announced with the hint", () => {
    render(<Field id="phone" label="Mobile number" hint="We send an SMS" error="Enter an 11-digit number" />);
    const input = screen.getByRole("textbox", { name: "Mobile number" });
    expect(input).toHaveAttribute("aria-invalid", "true");
    expect(input).toHaveAttribute("aria-describedby", "phone-hint phone-error");
    expect(input).toHaveAccessibleDescription("We send an SMS Enter an 11-digit number");
  });

  test("empty hint and error render nothing and are not referenced", () => {
    render(<Field id="name" label="Your name" hint={null} error={false} />);
    const input = screen.getByLabelText("Your name");
    expect(input).not.toHaveAttribute("aria-describedby");
    expect(input).not.toHaveAttribute("aria-invalid");
  });

  test("passes input attributes through", () => {
    render(<Field id="price" label="Price" inputMode="numeric" defaultValue="400" required />);
    const input = screen.getByRole("textbox", { name: "Price" });
    expect(input).toHaveValue("400");
    expect(input).toBeRequired();
  });
});

describe("Field suffix", () => {
  test("renders a control after the input", () => {
    render(<Field id="pw" label="Password" type="password" suffix={<button type="button">Show password</button>} />);
    expect(screen.getByLabelText("Password")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Show password" })).toBeInTheDocument();
  });
});
