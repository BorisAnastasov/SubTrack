import { useEffect, useState } from "react";
import { apiRequest, authRequest, currencyRequest } from "../api.js";
import { ErrorAlert } from "../components/ErrorAlert.jsx";
import { ResetFiltersButton } from "../components/ResetFiltersButton.jsx";
import { formatDate } from "../utils/date.js";
import { TaxObligationForm } from "./tax-obligation/TaxObligationForm.jsx";
import { TaxObligationList } from "./tax-obligation/components/TaxObligationList.jsx";

const initialFilters = {
  searchTerm: "",
  paid: "ALL",
  fromDate: "",
  toDate: "",
  sortBy: "DUE_DATE",
  sortDirection: "ASCENDING",
};

const RESULTS_PER_PAGE = 6;

function formatAmount(amount, currency) {
  try {
    return new Intl.NumberFormat(undefined, { style: "currency", currency }).format(Number(amount));
  } catch {
    return `${Number(amount).toFixed(2)} ${currency}`;
  }
}

function SummaryCard({ label, value, detail }) {
  return (
    <article className="flex min-h-[112px] flex-col justify-center gap-2 rounded-[9px] border border-border bg-surface p-4">
      <span className="text-[9px] font-bold tracking-[1px] text-muted">{label}</span>
      <strong className="font-display text-[22px] tracking-[-0.8px] text-secondary">{value}</strong>
      {detail && <small className="text-[10px] text-muted">{detail}</small>}
    </article>
  );
}

export function TaxObligationsPage({ auth }) {
  const [obligations, setObligations] = useState([]);
  const [summary, setSummary] = useState(null);
  const [periodAmounts, setPeriodAmounts] = useState({ monthly: 0, annual: 0 });
  const [upcoming, setUpcoming] = useState([]);
  const [loadingUpcoming, setLoadingUpcoming] = useState(true);
  const [filters, setFilters] = useState(initialFilters);
  const [visibleCount, setVisibleCount] = useState(RESULTS_PER_PAGE);
  const [upcomingDays, setUpcomingDays] = useState(30);
  const [showForm, setShowForm] = useState(false);
  const [editing, setEditing] = useState(null);
  const [loadingList, setLoadingList] = useState(true);
  const [loadingSummary, setLoadingSummary] = useState(true);
  const [loadingPeriod, setLoadingPeriod] = useState(true);
  const [busy, setBusy] = useState(false);
  const [refreshKey, setRefreshKey] = useState(0);
  const [currencyCodes, setCurrencyCodes] = useState(["EUR", "USD"]);
  const [preferredCurrency, setPreferredCurrency] = useState(auth?.preferredCurrency || "EUR");
  const [error, setError] = useState("");
  const [formError, setFormError] = useState("");
  const currency = preferredCurrency;

  useEffect(() => {
    let active = true;
    currencyRequest("/rates?base=EUR", auth.accessToken)
      .then((result) => {
        if (active) {
          setCurrencyCodes([...new Set([result.baseCurrency, ...Object.keys(result.rates || {})])].sort());
        }
      })
      .catch((requestError) => {
        if (active) setError(requestError.message || "Could not load currency options.");
      });
    return () => { active = false; };
  }, [auth.accessToken]);

  async function changePreferredCurrency(event) {
    const nextCurrency = event.target.value;
    setError("");
    try {
      await authRequest("/api/settings/preferred-currency", auth.accessToken, {
        method: "PUT",
        body: JSON.stringify({ currency: nextCurrency }),
      });
      setPreferredCurrency(nextCurrency);
      const stored = JSON.parse(sessionStorage.getItem("subtrack-auth") || "{}");
      const nextAuth = { ...stored, preferredCurrency: nextCurrency };
      sessionStorage.setItem("subtrack-auth", JSON.stringify(nextAuth));
      window.dispatchEvent(new CustomEvent("subtrack-auth-refreshed", { detail: nextAuth }));
    } catch (requestError) {
      setError(requestError.message || "Could not update preferred currency.");
    }
  }

  useEffect(() => {
    let active = true;
    setLoadingSummary(true);
    apiRequest("/tax-obligations/summary", auth.accessToken)
      .then((result) => { if (active) setSummary(result); })
      .catch((requestError) => { if (active) setError(requestError.message || "Could not load the tax summary."); })
      .finally(() => { if (active) setLoadingSummary(false); });
    return () => { active = false; };
  }, [auth.accessToken, refreshKey]);

  useEffect(() => {
    let active = true;
    setLoadingPeriod(true);
    const today = new Date();
    const year = today.getFullYear();
    const month = String(today.getMonth() + 1).padStart(2, "0");
    const firstOfYear = `${year}-01-01`;
    const lastOfYear = `${year}-12-31`;
    const firstOfMonth = `${year}-${month}-01`;
    const lastDay = new Date(year, today.getMonth() + 1, 0).getDate();
    const lastOfMonth = `${year}-${month}-${String(lastDay).padStart(2, "0")}`;

    apiRequest("/tax-obligations/query", auth.accessToken, {
      method: "POST",
      body: JSON.stringify({ isPaid: false, fromDate: firstOfYear, toDate: lastOfYear }),
    })
      .then((items) => {
        if (!active) return;
        const unpaidInPeriod = items.filter((item) => item.dueDate >= firstOfYear && item.dueDate <= lastOfYear);
        const monthly = unpaidInPeriod
          .filter((item) => item.dueDate >= firstOfMonth && item.dueDate <= lastOfMonth)
          .reduce((total, item) => total + Number(item.amount), 0);
        const annual = unpaidInPeriod.reduce((total, item) => total + Number(item.amount), 0);
        setPeriodAmounts({ monthly, annual });
      })
      .catch((requestError) => { if (active) setError(requestError.message || "Could not load monthly and annual tax totals."); })
      .finally(() => { if (active) setLoadingPeriod(false); });

    return () => { active = false; };
  }, [auth.accessToken, refreshKey]);

  useEffect(() => {
    let active = true;
    setLoadingUpcoming(true);
    apiRequest(`/tax-obligations/upcoming?days=${upcomingDays}`, auth.accessToken)
      .then((items) => { if (active) setUpcoming(items); })
      .catch((requestError) => { if (active) setError(requestError.message || "Could not load upcoming tax obligations."); })
      .finally(() => { if (active) setLoadingUpcoming(false); });
    return () => { active = false; };
  }, [auth.accessToken, refreshKey, upcomingDays]);

  useEffect(() => {
    let active = true;
    setLoadingList(true);
    setError("");
    const timer = setTimeout(() => {
      apiRequest("/tax-obligations/query", auth.accessToken, {
        method: "POST",
        body: JSON.stringify({
          searchTerm: filters.searchTerm.trim() || null,
          isPaid: filters.paid === "ALL" ? null : filters.paid === "PAID",
          fromDate: filters.fromDate || null,
          toDate: filters.toDate || null,
          sortBy: filters.sortBy,
          directionSortBy: filters.sortDirection,
        }),
      }).then((items) => {
        if (active) setObligations(items);
      }).catch((requestError) => {
        if (active) setError(requestError.message || "Could not load tax obligations.");
      }).finally(() => {
        if (active) setLoadingList(false);
      });
    }, filters.searchTerm ? 250 : 0);

    return () => {
      active = false;
      clearTimeout(timer);
    };
  }, [auth.accessToken, filters, refreshKey]);

  useEffect(() => {
    setVisibleCount(RESULTS_PER_PAGE);
  }, [filters]);

  function updateFilter(name, value) {
    setFilters((current) => ({ ...current, [name]: value }));
  }

  const searchFiltersChanged = Object.keys(initialFilters).some((key) => filters[key] !== initialFilters[key]);
  const visibleObligations = obligations.slice(0, visibleCount);

  function openForm(obligation = null) {
    setEditing(obligation);
    setFormError("");
    setShowForm(true);
  }

  async function save(payload) {
    setBusy(true);
    setFormError("");
    try {
      await apiRequest(
        editing ? `/tax-obligations/${editing.id}` : "/tax-obligations/create",
        auth.accessToken,
        { method: editing ? "PUT" : "POST", body: JSON.stringify(payload) },
      );
      setShowForm(false);
      setEditing(null);
      setRefreshKey((key) => key + 1);
    } catch (requestError) {
      setFormError(requestError.message || "Could not save this tax obligation.");
    } finally {
      setBusy(false);
    }
  }

  async function togglePaid(obligation) {
    setError("");
    try {
      await apiRequest(`/tax-obligations/${obligation.id}/paid`, auth.accessToken, {
        method: "PATCH",
        body: JSON.stringify({ isPaid: !obligation.isPaid }),
      });
      setRefreshKey((key) => key + 1);
    } catch (requestError) {
      setError(requestError.message || "Could not update the payment status.");
    }
  }

  async function deleteObligation(obligation) {
    if (!window.confirm(`Delete "${obligation.title}"? This cannot be undone.`)) return;

    setError("");
    try {
      await apiRequest(`/tax-obligations/${obligation.id}`, auth.accessToken, { method: "DELETE" });
      setRefreshKey((key) => key + 1);
    } catch (requestError) {
      setError(requestError.message || "Could not delete this tax obligation.");
    }
  }

  async function exportCsv() {
    setError("");
    try {
      const csv = await apiRequest("/tax-obligations/export", auth.accessToken, { responseType: "blob" });
      const url = URL.createObjectURL(csv);
      const link = document.createElement("a");
      link.href = url;
      link.download = "subtrack-tax-obligations.csv";
      document.body.append(link);
      link.click();
      link.remove();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
    } catch (requestError) {
      setError(requestError.message || "Could not export tax obligations.");
    }
  }

  return (
    <section className="mx-auto w-full max-w-[1120px]">
      <div className="flex items-end justify-between gap-6 py-[42px] pb-[27px] max-[620px]:flex-col max-[620px]:items-start max-[620px]:py-[30px] max-[620px]:pb-5">
        <div>
          <span className="text-[9px] font-bold tracking-[1.7px] text-muted">TAX OBLIGATIONS</span>
          <h1 className="mt-3 mb-2 max-w-[650px] font-display text-[clamp(29px,4vw,42px)] font-semibold leading-[1.15] tracking-[-1.2px] max-[620px]:text-[31px]">Stay ahead of every deadline.</h1>
          <p className="m-0 text-[13px] text-muted">Track deadlines, payment status, and reminders. Amounts shown in {currency}.</p>
        </div>
        <div className="flex gap-2 max-[620px]:w-full">
          <button className="flex h-[46px] items-center justify-center whitespace-nowrap rounded-md bg-primary px-4 text-[12px] font-semibold text-surface transition hover:-translate-y-px hover:bg-primary-hover max-[620px]:flex-1" type="button" onClick={() => openForm()}><span aria-hidden="true">+</span>&nbsp;Add obligation</button>
        </div>
      </div>

      {error && <ErrorAlert message={error} className="mb-[15px] rounded-md border border-danger/25 bg-danger/5 px-3 py-[11px] text-[12px] leading-[1.5] text-danger" />}

      <>
          <div className="mb-5 grid grid-cols-3 gap-[10px] max-[900px]:grid-cols-2 max-[420px]:grid-cols-1" aria-label="Tax obligation summary">
            <SummaryCard label="MONTHLY DUE" value={loadingPeriod ? "—" : formatAmount(periodAmounts.monthly, currency)} detail="Unpaid obligations due this month" />
            <SummaryCard label="ANNUAL DUE" value={loadingPeriod ? "—" : formatAmount(periodAmounts.annual, currency)} detail="Unpaid obligations due this year" />
            <SummaryCard label="OVERDUE" value={loadingSummary ? "—" : summary?.overdueCount ?? 0} detail={formatAmount(summary?.overdueAmount ?? 0, currency)} />
          </div>

          <div className="mb-5 grid grid-cols-[minmax(180px,0.8fr)_minmax(220px,1fr)] gap-3 max-[900px]:grid-cols-2 max-[620px]:grid-cols-1">
          <section className="min-w-0 rounded-[9px] border border-border bg-surface p-[17px]" aria-label="Preferred currency">
            <div className="mb-[14px]">
              <h2 className="mb-[5px] font-display text-[15px] font-bold tracking-[-0.3px]">Preferred currency</h2>
              <p className="m-0 text-[10px] text-muted">Choose the currency for displaying tax amounts</p>
            </div>
            <label className="grid gap-[6px] text-[10px] font-semibold text-secondary">
              <span>Display currency</span>
              <select className="h-[37px] w-full min-w-0 rounded-md border border-border bg-white px-[9px] text-[11px] outline-none focus:border-primary focus:ring-[3px] focus:ring-primary/10" value={preferredCurrency} onChange={changePreferredCurrency}>
                {currencyCodes.map((code) => <option key={code} value={code}>{code}</option>)}
              </select>
            </label>
          </section>

            <SummaryCard
              label="DUE IN 30 DAYS"
              value={loadingSummary ? "—" : summary?.dueInNext30DaysCount ?? 0}
              detail={formatAmount(summary?.dueInNext30DaysAmount ?? 0, currency)}
            />
            </div>

            <section className="mb-5 rounded-[9px] border border-border bg-surface p-[22px] max-[620px]:p-[15px]">
              <div className="mb-[17px] flex items-center justify-between gap-4 max-[620px]:items-start">
                <div><h2 className="mb-[5px] font-display text-lg tracking-[-0.5px]">Upcoming payments</h2><p className="m-0 text-[11px] text-muted">Unpaid obligations due within {upcomingDays} days</p></div>
                <label>
                  <span className="sr-only">Upcoming payment range</span>
                  <select className="min-h-[39px] rounded-md border border-border bg-white px-[11px] text-[11px] text-secondary outline-none focus:border-primary focus:ring-[3px] focus:ring-primary/10" value={upcomingDays} onChange={(event) => setUpcomingDays(Number(event.target.value))}>
                    <option value="7">Next 7 days</option>
                    <option value="30">Next 30 days</option>
                    <option value="90">Next 90 days</option>
                  </select>
                </label>
              </div>
              {loadingUpcoming ? <p className="m-0 py-[17px] pb-1 text-[12px] text-muted">Loading upcoming payments…</p> : upcoming.length ? (
                <div className="grid grid-cols-[repeat(auto-fit,minmax(215px,1fr))] gap-2.5">
                  {upcoming.map((item) => (
                    <div className="flex min-w-0 items-center gap-[11px] rounded-[7px] border border-border p-[11px]" key={item.id}>
                      <span className="grid h-[37px] w-[37px] flex-none place-items-center rounded-[9px] bg-primary-tint font-bold text-primary-hover">{item.title.slice(0, 1).toUpperCase()}</span>
                      <span className="grid min-w-0 flex-1 gap-1 text-[11px]"><b className="overflow-hidden text-ellipsis whitespace-nowrap">{item.title}</b><small className="text-[10px] text-muted">{formatDate(item.dueDate)}</small></span>
                      <strong className="whitespace-nowrap text-[11px]">{formatAmount(item.amount, currency)}</strong>
                    </div>
                  ))}
                </div>
              ) : <p className="m-0 py-[17px] pb-1 text-[12px] text-muted">Nothing due in the next {upcomingDays} days.</p>}
            </section>

          <section className="mt-5 rounded-[9px] border border-border bg-surface p-[22px] max-[620px]:mt-3 max-[620px]:p-[15px]" aria-label="All tax obligations">
            <div className="mb-[17px] flex items-center justify-between gap-4 max-[620px]:items-start">
              <div>
                <div className="flex items-center gap-2">
                  <h2 className="mb-[5px] font-display text-lg tracking-[-0.5px]">All obligations</h2>
                  <ResetFiltersButton onClick={() => setFilters({ ...initialFilters })} disabled={!searchFiltersChanged} />
                </div>
                <p className="m-0 text-[11px] text-muted">{loadingList ? "Updating results…" : `Showing ${visibleObligations.length} of ${obligations.length} matching ${obligations.length === 1 ? "obligation" : "obligations"}`}</p>
              </div>
              <div className="flex items-center gap-3">
                {loadingList && <span className="text-[10px] text-muted" role="status">Loading…</span>}
                <button className="flex h-9 w-auto items-center justify-center rounded-md border border-border bg-surface px-[13px] text-[11px] font-semibold text-secondary hover:bg-background disabled:cursor-not-allowed disabled:opacity-50" type="button" onClick={exportCsv} disabled={!obligations.length}>Export CSV</button>
              </div>
            </div>
            <div className="mb-[13px]" aria-label="Search and filter tax obligations">
              <div className="grid grid-cols-[minmax(0,1.5fr)_minmax(180px,1fr)] gap-3 max-[700px]:grid-cols-1">
                <input className="min-h-[39px] min-w-0 rounded-md border border-border bg-white px-[11px] text-[11px] text-secondary outline-none focus:border-primary focus:ring-[3px] focus:ring-primary/10" aria-label="Search tax obligations" placeholder="Search by title…" value={filters.searchTerm} onChange={(event) => updateFilter("searchTerm", event.target.value)} />
                <select className="min-h-[39px] min-w-0 rounded-md border border-border bg-white px-[11px] text-[11px] text-secondary outline-none focus:border-primary focus:ring-[3px] focus:ring-primary/10" aria-label="Filter by payment status" value={filters.paid} onChange={(event) => updateFilter("paid", event.target.value)}>
                  <option value="ALL">All payment statuses</option>
                  <option value="UNPAID">Unpaid</option>
                  <option value="PAID">Paid</option>
                </select>
                <div className="grid grid-cols-2 gap-2">
                  <label className="grid min-w-0 gap-1 text-[9px] font-semibold text-muted">
                    Due from
                    <input className="min-h-[39px] min-w-0 rounded-md border border-border bg-white px-[11px] text-[11px] text-secondary outline-none focus:border-primary focus:ring-[3px] focus:ring-primary/10" type="date" value={filters.fromDate} onChange={(event) => updateFilter("fromDate", event.target.value)} />
                  </label>
                  <label className="grid min-w-0 gap-1 text-[9px] font-semibold text-muted">
                    Due through
                    <input className="min-h-[39px] min-w-0 rounded-md border border-border bg-white px-[11px] text-[11px] text-secondary outline-none focus:border-primary focus:ring-[3px] focus:ring-primary/10" type="date" value={filters.toDate} onChange={(event) => updateFilter("toDate", event.target.value)} />
                  </label>
                </div>
                <div className="grid grid-cols-2 gap-2">
                  <select className="min-h-[39px] min-w-0 rounded-md border border-border bg-white px-[11px] text-[11px] text-secondary outline-none focus:border-primary focus:ring-[3px] focus:ring-primary/10" aria-label="Sort tax obligations by" value={filters.sortBy} onChange={(event) => updateFilter("sortBy", event.target.value)}>
                    <option value="DUE_DATE">Sort by due date</option>
                    <option value="TITLE">Sort by title</option>
                    <option value="AMOUNT">Sort by amount</option>
                    <option value="PAID">Sort by payment status</option>
                  </select>
                  <select className="min-h-[39px] min-w-0 rounded-md border border-border bg-white px-[11px] text-[11px] text-secondary outline-none focus:border-primary focus:ring-[3px] focus:ring-primary/10" aria-label="Sort direction" value={filters.sortDirection} onChange={(event) => updateFilter("sortDirection", event.target.value)}>
                    <option value="ASCENDING">Ascending</option>
                    <option value="DESCENDING">Descending</option>
                  </select>
                </div>
              </div>
            </div>
            <TaxObligationList
              obligations={visibleObligations}
              currency={currency}
              onEdit={openForm}
              onTogglePaid={togglePaid}
              onDelete={deleteObligation}
            />
            {!loadingList && visibleObligations.length > RESULTS_PER_PAGE && visibleObligations.length === obligations.length && (
              <div className="mt-4 flex justify-center">
                <button
                  className="min-h-[39px] rounded-md border border-border bg-surface px-4 text-[11px] font-semibold text-secondary transition hover:bg-background focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
                  type="button"
                  onClick={() => setVisibleCount(RESULTS_PER_PAGE)}
                >
                  Show less
                </button>
              </div>
            )}
            {!loadingList && visibleObligations.length < obligations.length && (
              <div className="mt-4 flex justify-center">
                <button
                  className="min-h-[39px] rounded-md border border-border bg-surface px-4 text-[11px] font-semibold text-secondary transition hover:bg-background focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-primary"
                  type="button"
                  onClick={() => setVisibleCount((count) => count + RESULTS_PER_PAGE)}
                >
                  Load more
                </button>
              </div>
            )}
          </section>
        </>

      {showForm && <TaxObligationForm
        initialObligation={editing}
        onSubmit={save}
        onCancel={() => { setEditing(null); setShowForm(false); setFormError(""); }}
        saving={busy}
        error={formError}
      />}
    </section>
  );
}
