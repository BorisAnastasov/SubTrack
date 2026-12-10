import { Link } from "react-router-dom";
import { formatDate } from "../../../utils/date.js";

function formatCurrency(amount, currency = "USD") {
  try {
    return new Intl.NumberFormat(undefined, { style: "currency", currency }).format(Number(amount));
  } catch {
    return `${Number(amount).toFixed(2)} ${currency}`;
  }
}

export function SubscriptionOverview({
  subscriptions = [],
  summary,
  upcoming = [],
  currencyCodes = ["EUR", "USD"],
  displayCurrency,
  loading,
  onChangePreferredCurrency,
}) {
  const activeCount = subscriptions.filter((item) => item.status === "ACTIVE").length;
  const largestSubscriptions = subscriptions
    .filter((item) => item.status === "ACTIVE")
    .sort((a, b) => Number(b.price) - Number(a.price))
    .slice(0, 5);

  return (
    <>
      <div className="overview-section-heading text-right">
        <span className="text-[9px] font-bold tracking-[1.7px] text-muted">SUBSCRIPTIONS</span>
        <h2 className="mt-2 mb-2 font-display text-[24px] font-semibold leading-[1.15] tracking-[-1.2px]">Subscription overview.</h2>
        <p className="m-0 text-[13px] text-muted">A quick view of your recurring costs and upcoming renewals.</p>
      </div>

      <section className="overview-summary-grid" aria-label="Subscription totals">
        <article className="overview-summary-card">
          <div className="flex h-[30px] items-center justify-between gap-2">
            <span className="text-[9px] font-bold tracking-[1px] text-muted">MONTHLY COST</span>
            <label>
              <span className="sr-only">Display currency</span>
              <select className="min-h-[30px] rounded-md border border-border bg-white px-2 text-[10px] text-secondary outline-none focus:border-primary focus:ring-[3px] focus:ring-primary/10" value={displayCurrency} onChange={onChangePreferredCurrency}>
                {currencyCodes.map((currency) => <option key={currency} value={currency}>{currency}</option>)}
              </select>
            </label>
          </div>
          {summary?.monthlyCost?.length
            ? summary.monthlyCost.map((total) => <strong className="font-display text-[23px] tracking-[-0.8px] text-secondary" key={total.currency}>{formatCurrency(total.amount, total.currency)}</strong>)
            : <strong className="font-display text-[23px] tracking-[-0.8px] text-secondary">{formatCurrency(0)}</strong>}
          <small className="text-[11px] text-muted">Normalized monthly spend</small>
        </article>
        <article className="overview-summary-card">
          <div className="flex h-[30px] items-center justify-between gap-2">
            <span className="text-[9px] font-bold tracking-[1px] text-muted">ANNUAL COST</span>
          </div>
          {summary?.annualCost?.length
            ? summary.annualCost.map((total) => <strong className="font-display text-[23px] tracking-[-0.8px] text-secondary" key={total.currency}>{formatCurrency(total.amount, total.currency)}</strong>)
            : <strong className="font-display text-[23px] tracking-[-0.8px] text-secondary">{formatCurrency(0)}</strong>}
          <small className="text-[11px] text-muted">Estimated yearly spend</small>
        </article>
        <article className="overview-summary-card">
          <span className="flex h-[30px] items-center text-[9px] font-bold tracking-[1px] text-muted">ACTIVE SUBSCRIPTIONS</span>
          <strong className="font-display text-[23px] tracking-[-0.8px] text-secondary">{loading ? "—" : activeCount}</strong>
          <small className="text-[11px] text-muted">{subscriptions.length} subscriptions in total</small>
        </article>
        <article className="overview-summary-card">
          <span className="flex h-[30px] items-center text-[9px] font-bold tracking-[1px] text-muted">DUE IN 30 DAYS</span>
          <strong className="font-display text-[23px] tracking-[-0.8px] text-secondary">{loading ? "—" : upcoming.length}</strong>
          <small className="text-[11px] text-muted">Upcoming subscription renewals</small>
        </article>
      </section>

      <section className="rounded-[9px] border border-border bg-surface p-[22px] max-[620px]:p-[15px]">
        <div className="mb-[17px] flex items-center justify-between gap-4 max-[620px]:items-start">
          <div><h2 className="mb-[5px] font-display text-lg tracking-[-0.5px]">Coming up</h2><p className="m-0 text-[11px] text-muted">Your nearest renewals</p></div>
          <Link className="border-0 bg-transparent px-0 py-[5px] text-[12px] font-semibold text-primary-hover no-underline hover:underline" to="/account/subscriptions">View all</Link>
        </div>
        {loading ? <p className="m-0 py-[17px] pb-1 text-[12px] text-muted">Loading renewals…</p> : upcoming.length ? (
          <div className="grid grid-cols-[repeat(auto-fit,minmax(215px,1fr))] gap-2.5">
            {upcoming.slice(0, 6).map((item) => (
              <div className="flex min-w-0 items-center gap-[11px] rounded-[7px] border border-border p-[11px]" key={item.id}>
                <span className="grid h-[37px] w-[37px] flex-none place-items-center rounded-[9px] bg-primary-tint font-bold text-primary-hover">{item.name.slice(0, 1).toUpperCase()}</span>
                <span className="grid min-w-0 flex-1 gap-1 text-[11px]"><b className="overflow-hidden text-ellipsis whitespace-nowrap">{item.name}</b><small className="text-[10px] text-muted">{formatDate(item.nextBillingDate)}</small></span>
                <strong className="whitespace-nowrap text-[11px]">{formatCurrency(item.price, item.currency)}</strong>
              </div>
            ))}
          </div>
        ) : <p className="m-0 py-[17px] pb-1 text-[12px] text-muted">No renewals due in the next 30 days.</p>}
      </section>

      <section className="rounded-[9px] border border-border bg-surface p-[22px] max-[620px]:p-[15px]">
        <div className="mb-[17px] flex items-center justify-between gap-4 max-[620px]:items-start">
          <div><h2 className="mb-[5px] font-display text-lg tracking-[-0.5px]">Largest active subscriptions</h2><p className="m-0 text-[11px] text-muted">Highest listed prices</p></div>
        </div>
        {largestSubscriptions.length ? (
          <div className="grid grid-cols-2 gap-[9px] max-[900px]:grid-cols-1">
            {largestSubscriptions.map((item) => (
              <Link className="grid min-w-0 grid-cols-[37px_minmax(0,1fr)_auto] items-center gap-[11px] rounded-[7px] border border-border p-[11px] text-inherit no-underline" to="/account/subscriptions" key={item.id}>
                <span className="grid h-[37px] w-[37px] place-items-center rounded-[9px] bg-primary-tint font-bold text-primary-hover" style={item.categoryColor ? { backgroundColor: `${item.categoryColor}20`, color: item.categoryColor } : undefined}>
                  {item.name.slice(0, 1).toUpperCase()}
                </span>
                <span className="grid min-w-0 gap-1 text-[11px]"><b className="overflow-hidden text-ellipsis whitespace-nowrap">{item.name}</b><small className="overflow-hidden text-ellipsis whitespace-nowrap text-[9px] text-muted">{item.categoryName || "Uncategorized"} · {item.billingCycle.toLowerCase()}</small></span>
                <strong className="whitespace-nowrap text-[11px]">{formatCurrency(item.price, item.currency)}</strong>
              </Link>
            ))}
          </div>
        ) : <p className="m-0 py-[17px] pb-1 text-[12px] text-muted">No active subscriptions yet.</p>}
      </section>
    </>
  );
}
