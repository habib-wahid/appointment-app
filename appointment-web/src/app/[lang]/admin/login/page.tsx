import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { ScissorsIcon } from "@/components/ui";
import { LoginForm } from "@/features/admin-auth/LoginForm";
import { getDictionary, hasLocale } from "@/i18n/dictionaries";

export async function generateMetadata({ params }: PageProps<"/[lang]/admin/login">): Promise<Metadata> {
  const { lang } = await params;
  if (!hasLocale(lang)) notFound();
  const dict = await getDictionary(lang);
  return { title: dict.adminLogin.metaTitle, robots: { index: false, follow: false } };
}

/**
 * Owner login (A8, Login artboard). Fully static: the form reads `?next=` in the
 * browser only after a successful login, so nothing here waits on the request.
 */
export default async function LoginPage({ params }: PageProps<"/[lang]/admin/login">) {
  const { lang } = await params;
  if (!hasLocale(lang)) notFound();
  const dict = await getDictionary(lang);
  const t = dict.adminLogin;

  return (
    <div className="flex flex-1 flex-col bg-ink">
      <div className="mx-auto flex w-full max-w-md flex-1 flex-col">
        <header className="flex flex-col gap-[18px] px-6 pt-[72px] pb-10">
          <div className="flex size-14 items-center justify-center rounded-card bg-gold text-ink">
            <ScissorsIcon />
          </div>
          <div>
            <p className="font-display text-[15px] font-bold tracking-[0.04em] text-gold">{dict.home.salonName}</p>
            <h1 className="mt-1.5 font-display text-[32px] leading-[1.15] font-bold text-surface">{t.title}</h1>
            <p className="mt-1.5 text-sm text-on-ink-muted">{t.subtitle}</p>
          </div>
        </header>

        <main className="flex flex-1 flex-col gap-4 rounded-t-[28px] bg-canvas px-5 py-7">
          <LoginForm lang={lang} labels={t} />
          <p className="mt-auto pt-4 text-center text-[13px] leading-normal text-muted">{t.forgot}</p>
        </main>
      </div>
    </div>
  );
}
