import { unstable_rethrow } from "next/navigation";
import { Notice } from "@/components/ui";
import type { Locale } from "@/i18n/config";
import type { Dictionary } from "@/i18n/dictionaries";
import { formatNumber, formatPrice } from "@/i18n/format";
import type { Service } from "@/lib/api/types";
import { selectedServiceId } from "./paths";
import { RetryButton } from "./RetryButton";
import { ServicePicker } from "./ServicePicker";
import { loadServices } from "./services";

type Props = {
  lang: Locale;
  dict: Dictionary["chooseService"];
  /** id of the page heading that names the list. */
  headingId: string;
  searchParams: Promise<Record<string, string | string[] | undefined>>;
};

/**
 * Async Server Component: loads the services and renders the list, the empty state or a
 * retryable error. Render it inside <Suspense>, because the services load at request time.
 */
export async function ServiceList({ lang, dict, headingId, searchParams }: Props) {
  // Read the request first: it makes this subtree request-time, so `next build` never calls the API.
  const { service } = await searchParams;
  let services: Service[];
  try {
    services = await loadServices();
  } catch (error) {
    unstable_rethrow(error);
    console.error("Could not load /api/public/services", error);
    // This runs on the server, so a failure here is never the customer being offline: it is
    // the API being down or erroring. (Errors also lose their class crossing the "use cache"
    // boundary, so `toErrorState` would only ever answer "unexpected".) One retryable message.
    return (
      <div className="flex flex-col items-start gap-3 p-5">
        <Notice tone="danger" role="alert" title={dict.errorTitle} className="w-full">
          {dict.errorBody}
        </Notice>
        <RetryButton label={dict.retry} pendingLabel={dict.retrying} />
      </div>
    );
  }

  if (services.length === 0) {
    return (
      <div className="p-5">
        <Notice tone="soft" title={dict.emptyTitle}>
          {dict.emptyBody}
        </Notice>
      </div>
    );
  }

  const options = services.map((s) => ({
    id: s.id,
    name: s.name[lang],
    duration: dict.durationMin.replace("{count}", formatNumber(s.durationMin, lang)),
    price: formatPrice(s.price, lang),
  }));

  const initialServiceId = selectedServiceId(service, services);
  return (
    <ServicePicker
      // A new ?service= from a navigation (not this picker) resets the choice.
      key={initialServiceId ?? ""}
      lang={lang}
      headingId={headingId}
      options={options}
      initialServiceId={initialServiceId}
      labels={{ continue: dict.continue, noneSelected: dict.noneSelected }}
    />
  );
}
