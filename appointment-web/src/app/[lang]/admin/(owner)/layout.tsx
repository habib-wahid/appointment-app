import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { Suspense } from "react";
import { getDictionary, hasLocale } from "@/i18n/dictionaries";

export const metadata: Metadata = { robots: { index: false, follow: false } };

/**
 * Every owner page except login lives in this route group. Each page checks the
 * session itself with `requireOwnerSession` (see features/admin-auth/session.ts);
 * this layout gives those request-time checks the <Suspense> boundary that
 * cacheComponents needs, with a neutral fallback so no admin UI shows before the
 * check passes.
 */
export default async function OwnerLayout({ children, params }: LayoutProps<"/[lang]/admin">) {
  const { lang } = await params;
  if (!hasLocale(lang)) notFound();
  const dict = await getDictionary(lang);

  return (
    <Suspense
      fallback={
        <p role="status" className="flex flex-1 items-center justify-center p-5 text-muted">
          {dict.admin.loading}
        </p>
      }
    >
      {children}
    </Suspense>
  );
}
