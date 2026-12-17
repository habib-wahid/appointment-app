import { notFound } from "next/navigation";
import { Suspense } from "react";
import { ScissorsIcon, StepProgress } from "@/components/ui";
import { ServiceList } from "@/features/booking/ServiceList";
import { ServiceListSkeleton } from "@/features/booking/ServiceListSkeleton";
import { LocaleToggle } from "@/features/i18n/LocaleToggle";
import { getDictionary, hasLocale } from "@/i18n/dictionaries";

const HEADING_ID = "choose-service-title";

// Customer home = booking step 1, Choose a service (C1; canvas Main / MainBn).
// The header and heading are prerendered; the list loads at request time inside Suspense.
export default async function Home({ params, searchParams }: PageProps<"/[lang]">) {
  const { lang } = await params;
  if (!hasLocale(lang)) notFound();
  const dict = await getDictionary(lang);
  const copy = dict.chooseService;
  const bn = lang === "bn";

  return (
    <main className="mx-auto flex w-full max-w-md flex-1 flex-col">
      <header className="flex items-center justify-between gap-3 px-5 pt-5 pb-2">
        <div className="flex min-w-0 items-center gap-2.5">
          <span aria-hidden="true" className="flex size-10 shrink-0 items-center justify-center rounded-control bg-ink text-gold">
            <ScissorsIcon size={20} />
          </span>
          <div className="min-w-0">
            <p lang="en" className="font-display text-base font-bold tracking-[0.02em]">
              {dict.home.salonName}
            </p>
            <p className={bn ? "text-[13px] text-muted" : "text-xs text-muted"}>{dict.home.tagline}</p>
          </div>
        </div>
        <LocaleToggle locale={lang} labels={dict.localeToggle} />
      </header>

      <div className="px-5 pt-3">
        <StepProgress total={3} current={1} label={copy.step} className={bn ? "[&_p]:text-[13px]" : undefined} />
        <h1
          id={HEADING_ID}
          className={
            bn
              ? "mt-2.5 mb-0.5 text-[28px] leading-[1.25] font-bold"
              : "mt-3 mb-1 font-display text-[28px] leading-[1.15] font-bold"
          }
        >
          {copy.title}
        </h1>
        <p className={bn ? "text-[15px] text-muted" : "text-sm text-muted"}>{copy.subtitle}</p>
      </div>

      <Suspense fallback={<ServiceListSkeleton label={copy.loading} />}>
        <ServiceList lang={lang} dict={copy} headingId={HEADING_ID} searchParams={searchParams} />
      </Suspense>
    </main>
  );
}
