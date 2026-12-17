"use client";

import { useState } from "react";
import { BottomBar, Button } from "@/components/ui";
import type { Locale } from "@/i18n/config";
import { bookTimePath } from "./paths";
import { ServiceOption } from "./ServiceOption";

/** A service with its text already formatted on the server, so no Intl runs here. */
export type ServicePickerOption = { id: string; name: string; duration: string; price: string };

type Labels = { continue: string; noneSelected: string };

/**
 * Single-select service list plus the bottom bar (C1). The choice is mirrored into the URL
 * (`?service=<id>`, replacing the history entry) so a reload or the back button from step 2
 * keeps it, and Continue carries it to /book/time.
 */
export function ServicePicker({
  lang,
  headingId,
  options,
  labels,
  initialServiceId,
}: {
  lang: Locale;
  /** id of the heading that names the list. */
  headingId: string;
  options: ServicePickerOption[];
  labels: Labels;
  initialServiceId?: string;
}) {
  const [selectedId, setSelectedId] = useState(initialServiceId);
  const selected = options.find((o) => o.id === selectedId);

  function choose(id: string) {
    setSelectedId(id);
    const params = new URLSearchParams(window.location.search);
    params.set("service", id);
    window.history.replaceState(null, "", `?${params.toString()}`);
  }

  return (
    <>
      <div role="group" aria-labelledby={headingId} className="flex flex-col gap-2.5 p-5">
        {options.map((option) => (
          <ServiceOption
            key={option.id}
            name={option.name}
            duration={option.duration}
            price={option.price}
            selected={option.id === selectedId}
            large={lang === "bn"}
            onClick={() => choose(option.id)}
          />
        ))}
      </div>
      <BottomBar
        summary={{
          title: (
            <span role="status" className="flex flex-col">
              <span className={lang === "bn" ? "text-base" : undefined}>{selected ? selected.name : labels.noneSelected}</span>
              {selected && (
                <span className={lang === "bn" ? "text-sm font-normal text-muted" : "text-[13px] font-normal text-muted"}>
                  {`${selected.duration} · ${selected.price}`}
                </span>
              )}
            </span>
          ),
        }}
      >
        {selected ? (
          <Button
            href={bookTimePath(lang, selected.id)}
            // TODO(W1.2): drop once /book/time exists; until then a prefetch only fetches a 404.
            prefetch={false}
            size="md" className={lang === "bn" ? "text-[17px]" : "text-base"}>
            {labels.continue}
          </Button>
        ) : (
          <Button size="md" disabled className={lang === "bn" ? "text-[17px]" : "text-base"}>
            {labels.continue}
          </Button>
        )}
      </BottomBar>
    </>
  );
}
