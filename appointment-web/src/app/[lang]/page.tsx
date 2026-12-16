import { notFound } from "next/navigation";
import { LocaleToggle } from "@/features/i18n/LocaleToggle";
import { getDictionary, hasLocale } from "@/i18n/dictionaries";

// Placeholder until the service list screen (C1) is built. See docs/plan/phase-1-backlog.md.
export default async function Home({ params }: PageProps<"/[lang]">) {
  const { lang } = await params;
  if (!hasLocale(lang)) notFound();
  const dict = await getDictionary(lang);

  return (
    <main className="mx-auto flex w-full max-w-md flex-1 flex-col gap-3 p-5">
      <header className="flex items-center justify-between gap-3">
        <h1 className="font-display text-3xl font-bold">{dict.home.salonName}</h1>
        <LocaleToggle locale={lang} labels={dict.localeToggle} />
      </header>
      <p className="text-muted">{dict.home.comingSoon}</p>
    </main>
  );
}
