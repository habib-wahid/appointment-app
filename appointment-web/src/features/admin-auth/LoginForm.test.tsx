import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import bn from "@/i18n/dictionaries/bn.json";
import en from "@/i18n/dictionaries/en.json";
import {
  adminSession,
  badCredentialsProblem,
  jsonResponse,
  problemResponse,
  rateLimitedProblem,
  validationProblem,
} from "@/lib/api/fixtures";
import { LoginForm } from "./LoginForm";

const router = vi.hoisted(() => ({ replace: vi.fn(), refresh: vi.fn() }));
vi.mock("next/navigation", () => ({ useRouter: () => router }));

const fetchMock = vi.fn<typeof fetch>();

beforeEach(() => {
  fetchMock.mockReset();
  router.replace.mockReset();
  router.refresh.mockReset();
  vi.stubGlobal("fetch", fetchMock);
  window.history.replaceState(null, "", "/en/admin/login");
});

afterEach(() => {
  vi.unstubAllGlobals();
});

function renderForm(lang: "en" | "bn" = "en") {
  render(<LoginForm lang={lang} labels={lang === "en" ? en.adminLogin : bn.adminLogin} />);
  return userEvent.setup();
}

async function fillAndSubmit(user: ReturnType<typeof userEvent.setup>, phone = "1811 000000", password = "password1") {
  await user.type(screen.getByLabelText("Mobile number"), phone);
  await user.type(screen.getByLabelText("Password"), password);
  await user.click(screen.getByRole("button", { name: "Log in" }));
}

function sentBody() {
  const [, init] = fetchMock.mock.lastCall ?? [];
  return JSON.parse(String(init?.body));
}

describe("LoginForm (A8)", () => {
  it("renders the labelled fields from the design with autocomplete hints", () => {
    renderForm();
    const phone = screen.getByLabelText("Mobile number");
    expect(phone).toHaveAttribute("type", "tel");
    expect(phone).toHaveAttribute("autocomplete", "username");
    expect(phone).toHaveAccessibleDescription(expect.stringContaining("+880"));
    expect(screen.getByLabelText("Password")).toHaveAttribute("autocomplete", "current-password");
    expect(screen.getByRole("checkbox", { name: "Keep me logged in on this device" })).toBeChecked();
    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
  });

  it("renders Bangla copy for bn", () => {
    renderForm("bn");
    expect(screen.getByLabelText("মোবাইল নম্বর")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "লগইন করুন" })).toBeInTheDocument();
  });

  it("shows and hides the password", async () => {
    const user = renderForm();
    const toggle = screen.getByRole("button", { name: "Show password" });
    expect(toggle).toHaveAttribute("aria-pressed", "false");
    await user.click(toggle);
    expect(screen.getByLabelText("Password")).toHaveAttribute("type", "text");
    expect(toggle).toHaveAttribute("aria-pressed", "true");
  });

  it("asks for both fields before calling the API", async () => {
    const user = renderForm();
    await user.click(screen.getByRole("button", { name: "Log in" }));
    const alert = screen.getByRole("alert");
    expect(alert).toHaveTextContent("Enter your mobile number.");
    expect(alert).toHaveTextContent("Enter your password.");
    expect(screen.getByLabelText("Mobile number")).toHaveAttribute("aria-invalid", "true");
    expect(screen.getByLabelText("Mobile number")).toHaveFocus();
    expect(fetchMock).not.toHaveBeenCalled();
  });

  it("sends rememberMe true by default (the box starts ticked, as designed)", async () => {
    fetchMock.mockResolvedValue(jsonResponse(adminSession));
    const user = renderForm();
    await fillAndSubmit(user);
    await waitFor(() => expect(router.replace).toHaveBeenCalled());
    expect(sentBody().rememberMe).toBe(true);
  });

  it("logs in with +880 and rememberMe unticked, then opens the admin home", async () => {
    fetchMock.mockResolvedValue(jsonResponse(adminSession));
    const user = renderForm();
    await user.click(screen.getByRole("checkbox", { name: "Keep me logged in on this device" }));
    await fillAndSubmit(user);

    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/en/admin"));
    expect(String(fetchMock.mock.lastCall?.[0])).toBe("/api/admin/session");
    expect(sentBody()).toEqual({ phone: "+8801811000000", password: "password1", rememberMe: false });
  });

  it("returns to a safe next= page after login", async () => {
    window.history.replaceState(null, "", "/en/admin/login?next=%2Fen%2Fadmin%2Freports");
    fetchMock.mockResolvedValue(jsonResponse(adminSession));
    const user = renderForm();
    await fillAndSubmit(user);
    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/en/admin/reports"));
  });

  it("ignores an unsafe next= page", async () => {
    window.history.replaceState(null, "", "/en/admin/login?next=%2F%2Fevil.example");
    fetchMock.mockResolvedValue(jsonResponse(adminSession));
    const user = renderForm();
    await fillAndSubmit(user);
    await waitFor(() => expect(router.replace).toHaveBeenCalledWith("/en/admin"));
  });

  it("says the phone or password is wrong on 401 BAD_CREDENTIALS, without saying which", async () => {
    fetchMock.mockResolvedValue(problemResponse(badCredentialsProblem));
    const user = renderForm();
    await fillAndSubmit(user);
    const alert = await screen.findByRole("alert");
    expect(alert).toHaveTextContent("The mobile number or password is wrong.");
    await waitFor(() => expect(alert).toHaveFocus());
    expect(router.replace).not.toHaveBeenCalled();
    expect(screen.getByRole("button", { name: "Log in" })).toBeEnabled();
  });

  it("shows the wait in minutes on 429 TOO_MANY_ATTEMPTS", async () => {
    fetchMock.mockResolvedValue(problemResponse(rateLimitedProblem)); // retryAfterSeconds: 300
    const user = renderForm();
    await fillAndSubmit(user);
    expect(await screen.findByRole("alert")).toHaveTextContent("Too many attempts. Try again in 5 minutes.");
  });

  it("shows the wait in seconds, in Bangla digits, for a short 429", async () => {
    fetchMock.mockResolvedValue(problemResponse({ ...rateLimitedProblem, retryAfterSeconds: 45 }));
    const user = renderForm("bn");
    await user.type(screen.getByLabelText("মোবাইল নম্বর"), "1811000000");
    await user.type(screen.getByLabelText("পাসওয়ার্ড"), "x");
    await user.click(screen.getByRole("button", { name: "লগইন করুন" }));
    expect(await screen.findByRole("alert")).toHaveTextContent("৪৫ সেকেন্ড");
  });

  it("falls back to a general wait message when the 429 has no retryAfterSeconds", async () => {
    fetchMock.mockResolvedValue(problemResponse({ ...rateLimitedProblem, retryAfterSeconds: undefined }));
    const user = renderForm();
    await fillAndSubmit(user);
    expect(await screen.findByRole("alert")).toHaveTextContent("Too many attempts. Try again in a little while.");
  });

  it("asks to check the number on 400 VALIDATION_FAILED", async () => {
    fetchMock.mockResolvedValue(problemResponse(validationProblem));
    const user = renderForm();
    await fillAndSubmit(user);
    expect(await screen.findByRole("alert")).toHaveTextContent("Check the mobile number and try again.");
  });

  it("says the device is offline when the request fails", async () => {
    fetchMock.mockRejectedValue(new TypeError("Failed to fetch"));
    const user = renderForm();
    await fillAndSubmit(user);
    expect(await screen.findByRole("alert")).toHaveTextContent("You seem to be offline.");
  });

  it("shows a general error for anything else", async () => {
    fetchMock.mockResolvedValue(problemResponse({ status: 500, title: "Internal Server Error" }));
    const user = renderForm();
    await fillAndSubmit(user);
    expect(await screen.findByRole("alert")).toHaveTextContent("Something went wrong. Please try again.");
  });

  it("disables the button while logging in", async () => {
    let resolve: (r: Response) => void = () => {};
    fetchMock.mockReturnValue(new Promise<Response>((r) => (resolve = r)));
    const user = renderForm();
    await fillAndSubmit(user);
    expect(screen.getByRole("button", { name: "Logging in…" })).toBeDisabled();
    resolve(jsonResponse(adminSession));
    await waitFor(() => expect(router.replace).toHaveBeenCalled());
  });
});
