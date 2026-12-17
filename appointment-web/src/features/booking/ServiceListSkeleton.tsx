/** Loading state for the service list: five card-sized placeholders, announced once. */
export function ServiceListSkeleton({ label }: { label: string }) {
  return (
    <div role="status" className="flex flex-col gap-2.5 p-5">
      <span className="sr-only">{label}</span>
      {Array.from({ length: 5 }, (_, i) => (
        <div
          key={i}
          aria-hidden="true"
          className="flex min-h-18 items-center justify-between rounded-field border border-line bg-surface px-4 py-3.5 motion-safe:animate-pulse"
        >
          <div className="flex flex-col gap-2">
            <div className="h-4 w-32 rounded bg-neutral-chip" />
            <div className="h-3 w-16 rounded bg-neutral-chip" />
          </div>
          <div className="h-4 w-12 rounded bg-neutral-chip" />
        </div>
      ))}
    </div>
  );
}
