"use client";

import { useRouter } from "next/navigation";
import { useEffect, useRef, useState, type FormEvent } from "react";
import { Button, EyeIcon, Field, Notice } from "@/components/ui";
import { cx, focusRing } from "@/components/ui/cx";
import type { Locale } from "@/i18n/config";
import type en from "@/i18n/dictionaries/en.json";
import { formatNumber } from "@/i18n/format";
import { ApiError, adminApi } from "@/lib/api/client";
import { toErrorState } from "@/lib/api/errors";
import { safeNextPath } from "./paths";
import { toLoginPhone } from "./phone";

export type LoginLabels = typeof en.adminLogin;

type FieldErrors = { phone?: string; password?: string };

/** Copy for a failed POST /api/admin/session. The same text for an unknown phone and a wrong password. */
function loginErrorMessage(error: unknown, labels: LoginLabels, lang: Locale): string {
  const e = labels.errors;
  if (error instanceof ApiError && error.status === 400) return e.invalid;
  switch (toErrorState(error)) {
    case "unauthenticated":
      return e.badCredentials;
    case "rateLimited": {
      const seconds = error instanceof ApiError ? error.extras.retryAfterSeconds : undefined;
      if (typeof seconds !== "number" || !Number.isFinite(seconds) || seconds <= 0) return e.rateLimited;
      if (seconds < 60) return e.rateLimitedSeconds.replace("{count}", formatNumber(Math.ceil(seconds), lang));
      return e.rateLimitedMinutes.replace("{count}", formatNumber(Math.ceil(seconds / 60), lang));
    }
    case "offline":
      return e.offline;
    default:
      return e.unexpected;
  }
}

/**
 * Owner login form (A8, Login artboard). Runs in the browser on purpose: the session
 * and XSRF-TOKEN cookies from POST /api/admin/session only reach the browser when the
 * browser makes the call (ADR 0004).
 */
export function LoginForm({ lang, labels }: { lang: Locale; labels: LoginLabels }) {
  const router = useRouter();
  const [phone, setPhone] = useState("");
  const [password, setPassword] = useState("");
  const [rememberMe, setRememberMe] = useState(true);
  const [showPassword, setShowPassword] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [fieldErrors, setFieldErrors] = useState<FieldErrors>({});
  const [formError, setFormError] = useState<string | null>(null);
  const summaryRef = useRef<HTMLDivElement>(null);

  // After a failed login, move focus to the error summary so keyboard and screen-reader
  // users land on the reason (it is also announced through role="alert").
  useEffect(() => {
    if (formError) summaryRef.current?.focus();
  }, [formError]);

  async function onSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (submitting) return;

    const loginPhone = toLoginPhone(phone);
    const missing: FieldErrors = {
      phone: loginPhone ? undefined : labels.errors.phoneRequired,
      password: password ? undefined : labels.errors.passwordRequired,
    };
    setFieldErrors(missing);
    setFormError(null);
    if (missing.phone || missing.password) {
      document.getElementById(missing.phone ? "login-phone" : "login-password")?.focus();
      return;
    }

    setSubmitting(true);
    try {
      await adminApi.login({ phone: loginPhone, password, rememberMe });
    } catch (error) {
      setFormError(loginErrorMessage(error, labels, lang));
      setSubmitting(false);
      return;
    }
    // Read `next` only now, so the form needs no request-time data and prerenders.
    const next = new URLSearchParams(window.location.search).get("next");
    router.replace(safeNextPath(next, lang));
    router.refresh();
  }

  const summary = [fieldErrors.phone, fieldErrors.password, formError].filter((m): m is string => Boolean(m));

  return (
    <form noValidate onSubmit={onSubmit} className="flex flex-col gap-4">
      {summary.length > 0 && (
        <Notice
          ref={summaryRef}
          tabIndex={-1}
          tone="danger"
          role="alert"
          title={labels.errors.summaryTitle}
          className="outline-none focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-danger"
        >
          <ul>
            {summary.map((message, index) => (
              <li key={index}>{message}</li>
            ))}
          </ul>
        </Notice>
      )}

      <Field
        id="login-phone"
        name="phone"
        label={labels.phoneLabel}
        prefix={labels.phonePrefix}
        type="tel"
        inputMode="tel"
        autoComplete="username"
        value={phone}
        onChange={(event) => setPhone(event.target.value)}
        error={fieldErrors.phone}
      />

      <Field
        id="login-password"
        name="password"
        label={labels.passwordLabel}
        type={showPassword ? "text" : "password"}
        autoComplete="current-password"
        value={password}
        onChange={(event) => setPassword(event.target.value)}
        error={fieldErrors.password}
        suffix={
          <button
            type="button"
            aria-label={labels.showPassword}
            aria-pressed={showPassword}
            onClick={() => setShowPassword((shown) => !shown)}
            className={cx(
              "flex w-12 shrink-0 items-center justify-center",
              showPassword ? "text-ink" : "text-muted",
              focusRing,
              "focus-visible:-outline-offset-2",
            )}
          >
            <EyeIcon />
          </button>
        }
      />

      <div className="flex min-h-11 items-center gap-2.5">
        <input
          id="login-remember"
          name="rememberMe"
          type="checkbox"
          checked={rememberMe}
          onChange={(event) => setRememberMe(event.target.checked)}
          className="size-5 shrink-0 accent-ink"
        />
        <label htmlFor="login-remember" className="text-sm text-ink">
          {labels.rememberMe}
        </label>
      </div>

      <Button type="submit" size="lg" fullWidth disabled={submitting} className="mt-1">
        {submitting ? labels.submitting : labels.submit}
      </Button>
    </form>
  );
}
