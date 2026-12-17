"use client";

import { useRouter } from "next/navigation";
import { useTransition } from "react";
import { Button } from "@/components/ui";

/** Re-renders the current page on the server, e.g. after the API was unreachable. */
export function RetryButton({ label, pendingLabel }: { label: string; pendingLabel: string }) {
  const router = useRouter();
  const [pending, startTransition] = useTransition();
  return (
    // aria-disabled, not disabled: a disabled button loses focus, dropping keyboard users to <body>.
    <Button
      variant="secondary"
      size="sm"
      aria-disabled={pending}
      onClick={() => {
        if (!pending) startTransition(() => router.refresh());
      }}
    >
      {pending ? pendingLabel : label}
    </Button>
  );
}
