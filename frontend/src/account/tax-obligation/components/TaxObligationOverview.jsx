import { Link } from "react-router-dom";
import { formatDate } from "../../../utils/date.js";

function formatAmount(amount, currency) {
  try {
    return new Intl.NumberFormat(undefined, { style: "currency", currency }).format(Number(amount));
  } catch {
    return `${Number(amount).toFixed(2)} ${currency}`;
  }
}

function SummaryCard({ label, value, detail }) {
  return (
    <article className="overview-summary-card">
      <span className="flex h-[30px] items-center text-[9px] font-bold tracking-[1px] text-muted">{label}</span>
      <strong className="min-w-0 truncate whitespace-nowrap font-display text-[23px] tracking-[-0.8px] text-secondary">{value}</strong>
      {detail && <small className="truncate whitespace-nowrap text-[11px] text-muted">{detail}</small>}
    </article>
  );
}

export function TaxObligationOverview({
  summary,
  monthlyAmount,
  annualAmount,
  upcoming = [],
  largest = [],
  loading,
  loadingPeriod,
  loadingUpcoming,
  loadingLargest,
  currency,
}) {
  return (
    <>
      <div className="overview-section-heading">
        <span className="text-[9px] font-bold tracking-[1.7px] text-muted">TAX OBLIGATIONS</span>
        <h2 className="mt-2 mb-2 font-display text-[24px] font-semibold leading-[1.15] tracking-[-1.2px]">Tax obligations, at a glance.</h2>
        <p className="m-0 text-[13px] text-muted">A quick view of your unpaid tax deadlines.</p>
      </div>

      <section className="grid gap-[15px]">
        <div className="overview-summary-grid" aria-label="Tax obligation summary">
          <SummaryCard label="MONTHLY DUE" value={loading || loadingPeriod ? "—" : formatAmount(monthlyAmount, currency)} detail="Unpaid obligations due this month" />
          <SummaryCard label="ANNUAL DUE" value={loading || loadingPeriod ? "—" : formatAmount(annualAmount, currency)} detail="Unpaid obligations due this year" />
          <SummaryCard label="UNPAID OBLIGATIONS" value={loading ? "—" : summary?.unpaidCount ?? 0} detail={formatAmount(summary?.unpaidAmount ?? 0, currency)} />
          <SummaryCard label="OVERDUE" value={loading ? "—" : summary?.overdueCount ?? 0} detail={formatAmount(summary?.overdueAmount ?? 0, currency)} />
        </div>

        <section className="rounded-[9px] border border-border bg-surface p-[22px] max-[620px]:p-[15px]">
          <div className="mb-[17px] flex items-center justify-between gap-4">
            <div><h2 className="mb-[5px] font-display text-lg tracking-[-0.5px]">Upcoming tax payments</h2><p className="m-0 text-[11px] text-muted">Unpaid obligations due in the next 30 days</p></div>
            <Link className="whitespace-nowrap text-[12px] font-semibold text-primary-hover no-underline hover:underline" to="/account/taxes">View all</Link>
          </div>
          {loadingUpcoming ? <p className="m-0 py-2 text-[12px] text-muted">Loading tax obligations…</p> : upcoming.length ? (
            <div className="grid gap-2">
              {upcoming.slice(0, 3).map((item) => (
                <div className="flex items-center gap-3 rounded-[7px] border border-border p-[11px]" key={item.id}>
                  <span className="min-w-0 flex-1">
                    <strong className="block overflow-hidden text-ellipsis whitespace-nowrap text-[11px]">{item.title}</strong>
                    <small className="text-[10px] text-muted">Due {formatDate(item.dueDate)}</small>
                  </span>
                  <strong className="whitespace-nowrap text-[11px]">{formatAmount(item.amount, currency)}</strong>
                </div>
              ))}
            </div>
          ) : <p className="m-0 py-2 text-[12px] text-muted">No unpaid tax obligations due in the next 30 days.</p>}
        </section>

        <section className="rounded-[9px] border border-border bg-surface p-[22px] max-[620px]:p-[15px]">
          <div className="mb-[17px] flex items-center justify-between gap-4">
            <div><h2 className="mb-[5px] font-display text-lg tracking-[-0.5px]">Largest unpaid obligations</h2><p className="m-0 text-[11px] text-muted">Your highest unpaid tax amounts</p></div>
            <Link className="whitespace-nowrap text-[12px] font-semibold text-primary-hover no-underline hover:underline" to="/account/taxes">Manage</Link>
          </div>
          {loadingLargest ? <p className="m-0 py-2 text-[12px] text-muted">Loading obligations…</p> : largest.length ? (
            <div className="grid gap-2">
              {largest.slice(0, 3).map((item) => (
                <div className="flex items-center gap-3 rounded-[7px] border border-border p-[11px]" key={item.id}>
                  <span className="min-w-0 flex-1">
                    <strong className="block overflow-hidden text-ellipsis whitespace-nowrap text-[11px]">{item.title}</strong>
                    <small className="text-[10px] text-muted">Due {formatDate(item.dueDate)}</small>
                  </span>
                  <strong className="whitespace-nowrap text-[11px]">{formatAmount(item.amount, currency)}</strong>
                </div>
              ))}
            </div>
          ) : <p className="m-0 py-2 text-[12px] text-muted">No unpaid tax obligations yet.</p>}
        </section>
      </section>
    </>
  );
}
