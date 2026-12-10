export function SiteFooter({ email }) {
  return (
    <footer className="mt-auto flex items-center justify-between gap-4 border-t border-border/70 py-0 text-[10px] leading-4 text-muted max-[620px]:py-2.5">
      <span className="whitespace-nowrap">
        © {new Date().getFullYear()} <span className="font-semibold text-secondary">SubTrack</span>
      </span>
      <a className="inline-flex min-w-0 items-center gap-1.5 no-underline transition hover:text-primary" href="mailto:contact@subtrack.today">
        <span className="h-1.5 w-1.5 shrink-0 rounded-full bg-primary" aria-hidden="true" />
        <span className="truncate">contact@subtrack.today</span>
      </a>
    </footer>
  );
}
