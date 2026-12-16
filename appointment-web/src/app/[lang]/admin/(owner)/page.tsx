import { notFound } from "next/navigation";
import { AdminNav } from "@/components/ui";
import { adminNavItems } from "@/features/admin/nav";
import { LogoutButton } from "@/features/admin-auth/LogoutButton";
import { adminHomePath } from "@/features/admin-auth/paths";
import { requireOwnerSession } from "@/features/admin-auth/session";
import { getDictionary, hasLocale } from "@/i18n/dictionaries";

// Placeholder admin home until Today (W2.2) replaces it. Guarded like every (owner) page.
export default async function AdminHome({ params }: PageProps<"/[lang]/admin">) {
  const { lang } = await params;
  if (!hasLocale(lang)) notFound();
  const home = adminHomePath(lang);
  const session = await requireOwnerSession(lang, home);
  const dict = await getDictionary(lang);

  return (
    <div className="mx-auto flex w-full max-w-md flex-1 flex-col">
      <main className="flex flex-1 flex-col gap-3 p-5">
        <header className="flex items-start justify-between gap-3">
          <h1 className="font-display text-[28px] leading-[1.15] font-bold">{dict.admin.homeTitle}</h1>
          <LogoutButton
            lang={lang}
            labels={{
              logout: dict.admin.logout,
              loggingOut: dict.admin.loggingOut,
              logoutFailed: dict.admin.logoutFailed,
            }}
          />
        </header>
        <p className="text-sm text-muted">{dict.admin.signedInAs.replace("{phone}", session.phone)}</p>
        <p className="text-body">{dict.admin.comingSoon}</p>
      </main>
      <AdminNav items={adminNavItems(lang, dict.admin)} currentHref={home} label={dict.admin.navLabel} />
    </div>
  );
}
