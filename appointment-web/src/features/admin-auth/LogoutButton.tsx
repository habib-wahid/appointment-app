"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import { Button } from "@/components/ui";
import type { Locale } from "@/i18n/config";
import { ApiError, adminApi } from "@/lib/api/client";
import { loginPath } from "./paths";

type Labels = { logout: string; loggingOut: string; logoutFailed: string };

/**
 * Ends the owner session (DELETE /api/admin/session) from the browser, so the cleared
 * cookies reach it and the CSRF header comes from the browser's XSRF-TOKEN cookie.
 */
export function LogoutButton({ lang, labels }: { lang: Locale; labels: Labels }) {
  const router = useRouter();
  const [pending, setPending] = useState(false);
  const [failed, setFailed] = useState(false);

  async function logout() {
    setPending(true);
    setFailed(false);
    try {
      await adminApi.logout();
    } catch (error) {
      // 401: the session had already ended, which is what logging out wants anyway.
      if (!(error instanceof ApiError && error.status === 401)) {
        setFailed(true);
        setPending(false);
        return;
      }
    }
    router.replace(loginPath(lang));
    router.refresh();
  }

  return (
    <div className="flex flex-col gap-2">
      <Button variant="secondary" size="sm" onClick={logout} disabled={pending}>
        {pending ? labels.loggingOut : labels.logout}
      </Button>
      {failed && (
        <p role="alert" className="text-xs font-medium text-danger">
          {labels.logoutFailed}
        </p>
      )}
    </div>
  );
}
