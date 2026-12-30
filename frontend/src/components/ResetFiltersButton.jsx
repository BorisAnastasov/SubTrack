export function ResetFiltersButton({ onClick, disabled }) {
  return (
    <button
      className="grid h-[39px] w-[39px] flex-none place-items-center rounded-md border border-border bg-surface text-secondary hover:bg-background disabled:cursor-not-allowed disabled:opacity-40"
      type="button"
      aria-label="Reset search and filters"
      title="Reset search and filters"
      onClick={onClick}
      disabled={disabled}
    >
      <svg aria-hidden="true" viewBox="0 0 20 20" fill="none" className="h-4 w-4">
        <path d="M3.5 9a6.5 6.5 0 1 1 .8 4.7M3.5 4.5V9h4.5" stroke="currentColor" strokeWidth="1.7" strokeLinecap="round" strokeLinejoin="round" />
      </svg>
    </button>
  );
}
