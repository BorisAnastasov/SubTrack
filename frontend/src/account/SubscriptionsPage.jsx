import { useEffect, useState } from "react";
import { authRequest, categoryRequest, currencyRequest, subscriptionRequest } from "../api.js";
import { ErrorAlert } from "../components/ErrorAlert.jsx";
import { ResetFiltersButton } from "../components/ResetFiltersButton.jsx";
import { CategoryForm, SubscriptionForm } from "./SubscriptionForms.jsx";
import { formatDate } from "../utils/date.js";

const initialSearchFilters = {
  search: "",
  status: "ALL",
  category: "ALL",
  cycle: "ALL",
  sortBy: "date",
  sortDirection: "ASCENDING",
};

const RESULTS_PER_PAGE = 6;
const DAY_IN_MILLISECONDS = 24 * 60 * 60 * 1000;

function monthlyEquivalent(subscription) {
  const price = Number(subscription.price);
  if (subscription.billingCycle === "WEEKLY") return price * 52 / 12;
  if (subscription.billingCycle === "YEARLY") return price / 12;
  return price;
}

function shiftBillingDate(value, billingCycle, amount) {
  const [year, month, day] = value.split("-").map(Number);
  if (!year || !month || !day) return null;

  if (billingCycle === "WEEKLY") {
    const date = new Date(Date.UTC(year, month - 1, day + amount * 7));
    return date.toISOString().slice(0, 10);
  }

  const monthsToShift = billingCycle === "YEARLY" ? amount * 12 : amount;
  const targetMonth = month - 1 + monthsToShift;
  const targetYear = year + Math.floor(targetMonth / 12);
  const normalizedMonth = ((targetMonth % 12) + 12) % 12;
  const lastDayOfMonth = new Date(Date.UTC(targetYear, normalizedMonth + 1, 0)).getUTCDate();
  return new Date(Date.UTC(targetYear, normalizedMonth, Math.min(day, lastDayOfMonth)))
    .toISOString()
    .slice(0, 10);
}

function getCycleProgress(subscription) {
  const nextBillingDate = subscription.nextBillingDate;
  if (!nextBillingDate || !/^\d{4}-\d{2}-\d{2}$/.test(nextBillingDate)) return null;

  const cycleStart = shiftBillingDate(nextBillingDate, subscription.billingCycle, -1);
  if (!cycleStart) return null;

  const today = new Date();
  const todayString = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, "0")}-${String(today.getDate()).padStart(2, "0")}`;
  const todayTime = Date.parse(`${todayString}T00:00:00Z`);
  const startTime = Date.parse(`${cycleStart}T00:00:00Z`);
  const nextTime = Date.parse(`${nextBillingDate}T00:00:00Z`);
  if (![todayTime, startTime, nextTime].every(Number.isFinite) || nextTime <= startTime) return null;

  const daysRemaining = Math.max(0, Math.ceil((nextTime - todayTime) / DAY_IN_MILLISECONDS));
  const cycleDays = (nextTime - startTime) / DAY_IN_MILLISECONDS;
  return {
    daysRemaining,
    isOverdue: nextTime < todayTime,
    percentageRemaining: Math.min(100, Math.round((daysRemaining / cycleDays) * 100)),
  };
}

function formatCurrency(amount, currency) {
  try {
    return new Intl.NumberFormat(undefined, { style: "currency", currency }).format(amount);
  } catch {
    return `${amount.toFixed(2)} ${currency}`;
  }
}

function sortCategories(categories) {
  return [...categories].sort((a, b) =>
    Number(a.deletable) - Number(b.deletable) || a.name.localeCompare(b.name));
}

export function SubscriptionsPage({ auth }) {
  const [subscriptions, setSubscriptions] = useState([]);
  const [categories, setCategories] = useState([]);
  const [summary, setSummary] = useState(null);
  const [upcoming, setUpcoming] = useState([]);
  const [currencyCodes, setCurrencyCodes] = useState(["EUR", "USD"]);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [deletingCategoryId, setDeletingCategoryId] = useState(null);
  const [deletingSubscriptionId, setDeletingSubscriptionId] = useState(null);
  const [error, setError] = useState("");
  const [featureError, setFeatureError] = useState("");
  const [formSubscription, setFormSubscription] = useState(null);
  const [showForm, setShowForm] = useState(false);
  const [showCategoryForm, setShowCategoryForm] = useState(false);
  const [search, setSearch] = useState(initialSearchFilters.search);
  const [visibleCount, setVisibleCount] = useState(RESULTS_PER_PAGE);
  const [statusFilter, setStatusFilter] = useState(initialSearchFilters.status);
  const [categoryFilter, setCategoryFilter] = useState(initialSearchFilters.category);
  const [cycleFilter, setCycleFilter] = useState(initialSearchFilters.cycle);
  const [upcomingDays, setUpcomingDays] = useState(30);
  const [sortBy, setSortBy] = useState(initialSearchFilters.sortBy);
  const [sortDirection, setSortDirection] = useState(initialSearchFilters.sortDirection);
  const [summaryCurrency, setSummaryCurrency] = useState(auth.preferredCurrency || "EUR");

  async function changePreferredCurrency(event) {
    const currency = event.target.value;
    setFeatureError("");
    try {
      await authRequest("/api/settings/preferred-currency", auth.accessToken, {
        method: "PUT",
        body: JSON.stringify({ currency }),
      });
      setSummaryCurrency(currency);
      const stored = JSON.parse(sessionStorage.getItem("subtrack-auth") || "{}");
      const nextAuth = { ...stored, preferredCurrency: currency };
      sessionStorage.setItem("subtrack-auth", JSON.stringify(nextAuth));
      window.dispatchEvent(new CustomEvent("subtrack-auth-refreshed", { detail: nextAuth }));
    } catch (requestError) {
      setFeatureError(requestError.message || "Could not update preferred currency.");
    }
  }

  async function loadSubscriptions(isActive = () => true) {
    setError("");
    try {
      const items = await subscriptionRequest("/query", auth.accessToken, {
        method: "POST",
        body: JSON.stringify({
          searchTerm: search.trim() || null,
          status: statusFilter === "ALL" ? null : statusFilter,
          categoryId: categoryFilter === "ALL" ? null : Number(categoryFilter),
          billingCycle: cycleFilter === "ALL" ? null : cycleFilter,
          sortBy: {
            date: "NEXT_DATE",
            name: "NAME",
            status: "STATUS",
            category: "CATEGORY",
            cycle: "BILLING_CYCLE",
          }[sortBy],
          sortDirection,
        }),
      });
      if (isActive()) setSubscriptions(items);
    } catch (requestError) {
      if (isActive()) setError(requestError.message || "Could not load subscriptions.");
    } finally {
      if (isActive()) setLoading(false);
    }
  }

  useEffect(() => {
    let active = true;
    setLoading(true);
    setVisibleCount(RESULTS_PER_PAGE);
    const timer = setTimeout(() => loadSubscriptions(() => active), search ? 250 : 0);
    return () => {
      active = false;
      clearTimeout(timer);
    };
  }, [auth.accessToken, search, statusFilter, categoryFilter, cycleFilter, sortBy, sortDirection]);

  useEffect(() => {
    let active = true;
    subscriptionRequest("/options", auth.accessToken)
      .then((options) => { if (active) setCategories(sortCategories(options.categories || [])); })
      .catch((requestError) => {
        if (active) setError(requestError.message || "Could not load subscription options.");
      });
    return () => { active = false; };
  }, [auth.accessToken]);

  useEffect(() => {
    let active = true;
    const query = summaryCurrency ? `?currency=${encodeURIComponent(summaryCurrency)}` : "";
    subscriptionRequest(`/summary${query}`, auth.accessToken)
        .then((result) => { if (active) setSummary(result); })
        .catch((requestError) => { if (active) setFeatureError(requestError.message || "Could not load spending summary."); });
    return () => { active = false; };
  }, [auth.accessToken, summaryCurrency, subscriptions]);

  useEffect(() => {
    let active = true;
    subscriptionRequest(`/upcoming?days=${upcomingDays}`, auth.accessToken)
      .then((items) => { if (active) setUpcoming(items); })
      .catch((requestError) => { if (active) setFeatureError(requestError.message || "Could not load upcoming renewals."); });
    return () => { active = false; };
  }, [auth.accessToken, upcomingDays, subscriptions]);

  useEffect(() => {
    let active = true;
    currencyRequest("/rates?base=EUR", auth.accessToken)
      .then((result) => {
        if (!active) return;
        const codes = [...new Set([result.baseCurrency, ...Object.keys(result.rates || {})])].sort();
        setCurrencyCodes(codes);
      })
      .catch((requestError) => { if (active) setFeatureError(requestError.message || "Could not load currency rates."); });
    return () => { active = false; };
  }, [auth.accessToken]);

  async function saveSubscription(payload) {
    setBusy(true);
    try {
      const saved = await subscriptionRequest(
        formSubscription ? `/edit/${formSubscription.id}` : "/create",
        auth.accessToken,
        { method: formSubscription ? "PUT" : "POST", body: JSON.stringify(payload) },
      );
      setSubscriptions((current) => formSubscription
        ? current.map((item) => item.id === saved.id ? saved : item)
        : [saved, ...current]);
      setShowForm(false);
      setFormSubscription(null);
    } finally {
      setBusy(false);
    }
  }

  async function changeStatus(subscription, status) {
    setError("");
    try {
      const updated = await subscriptionRequest(`/${subscription.id}/status`, auth.accessToken, {
        method: "PATCH",
        body: JSON.stringify({ status }),
      });
      setSubscriptions((current) => current.map((item) => item.id === updated.id ? updated : item));
    } catch (requestError) {
      setError(requestError.message || "Could not update subscription status.");
    }
  }

  async function deleteSubscription(subscription) {
    if (!window.confirm(`Permanently delete "${subscription.name}"? This cannot be undone.`)) return;

    setError("");
    setDeletingSubscriptionId(subscription.id);
    try {
      await subscriptionRequest(`/${subscription.id}`, auth.accessToken, { method: "DELETE" });
      setSubscriptions((current) => current.filter((item) => item.id !== subscription.id));
    } catch (requestError) {
      setError(requestError.message || "Could not delete this subscription.");
    } finally {
      setDeletingSubscriptionId(null);
    }
  }

  async function createCategory(payload) {
    setBusy(true);
    try {
      const created = await categoryRequest("", auth.accessToken, {
        method: "POST",
        body: JSON.stringify(payload),
      });
      setCategories((current) => sortCategories([...current, created]));
      setShowCategoryForm(false);
    } finally {
      setBusy(false);
    }
  }

  async function deleteCategory(category) {
    const confirmed = window.confirm(
      `Are you sure you want to delete "${category.name}"? Subscriptions in this category will become uncategorized.`,
    );
    if (!confirmed) return;

    setError("");
    setDeletingCategoryId(category.id);
    try {
      await categoryRequest(`/${category.id}`, auth.accessToken, { method: "DELETE" });
      setCategories((current) => current.filter((item) => item.id !== category.id));
      setSubscriptions((current) => current.map((item) => item.categoryId === category.id
        ? { ...item, categoryId: null, categoryName: null, categoryColor: null }
        : item));
      if (categoryFilter === String(category.id)) setCategoryFilter("ALL");
    } catch (requestError) {
      setError(requestError.message || "Could not delete this category.");
    } finally {
      setDeletingCategoryId(null);
    }
  }

  function openEdit(subscription) {
    setFormSubscription(subscription);
    setShowForm(true);
  }

  function exportCsv() {
    setFeatureError("");
    const csvValue = (value) => `"${String(value ?? "").replaceAll('"', '""')}"`;
    const rows = [
      ["name", "price", "currency", "billingCycle", "startDate", "nextBillingDate", "paymentMethod", "category", "status", "notes"],
      ...filteredSubscriptions.map((item) => [
        item.name,
        item.price,
        item.currency,
        item.billingCycle,
        item.startDate,
        item.nextBillingDate,
        item.paymentMethod,
        item.categoryName,
        item.status,
        item.notes,
      ]),
    ];
    const csv = new Blob([rows.map((row) => row.map(csvValue).join(",")).join("\n") + "\n"], {
      type: "text/csv;charset=utf-8",
    });
    const url = URL.createObjectURL(csv);
    const link = document.createElement("a");
    link.href = url;
    link.download = "subtrack-subscriptions.csv";
    link.click();
    URL.revokeObjectURL(url);
  }

  const filteredSubscriptions = subscriptions;
  const visibleSubscriptions = filteredSubscriptions.slice(0, visibleCount);
  const searchFiltersChanged = search !== initialSearchFilters.search
    || statusFilter !== initialSearchFilters.status
    || categoryFilter !== initialSearchFilters.category
    || cycleFilter !== initialSearchFilters.cycle
    || sortBy !== initialSearchFilters.sortBy
    || sortDirection !== initialSearchFilters.sortDirection;

  function resetSearchFilters() {
    setSearch(initialSearchFilters.search);
    setStatusFilter(initialSearchFilters.status);
    setCategoryFilter(initialSearchFilters.category);
    setCycleFilter(initialSearchFilters.cycle);
    setSortBy(initialSearchFilters.sortBy);
    setSortDirection(initialSearchFilters.sortDirection);
  }

  return (
    <>
      <section className="mx-auto w-full max-w-[1120px]">
        <div className="flex items-end justify-between gap-6 py-[42px] pb-[27px] max-[620px]:flex-col max-[620px]:items-start max-[620px]:py-[30px] max-[620px]:pb-5">
          <div>
            <span className="text-[9px] font-bold tracking-[1.7px] text-muted">YOUR RECURRING PAYMENTS</span>
            <h1 className="mt-3 mb-2 max-w-[650px] font-display text-[clamp(29px,4vw,42px)] font-semibold leading-[1.15] tracking-[-1.8px] max-[620px]:text-[31px]">A clearer view of your subscriptions.</h1>
            <p className="m-0 text-[13px] text-muted">Keep track of what renews, when it renews, and what it costs.</p>
          </div>
          <button className="mt-[3px] flex h-[50px] min-w-[176px] w-auto items-center justify-center whitespace-nowrap rounded-md bg-primary px-4 text-[13px] font-semibold text-surface transition hover:-translate-y-px hover:bg-primary-hover max-[620px]:w-full" type="button" onClick={() => {
            setFormSubscription(null);
            setShowForm(true);
          }}><span><span aria-hidden="true">+</span> Add subscription</span></button>
        </div>
        {error && <ErrorAlert message={error} className="mb-[15px] rounded-md border border-danger/25 bg-danger/5 px-3 py-[11px] text-[12px] leading-[1.5] text-danger" />}
        {featureError && <ErrorAlert message={featureError} className="mb-[15px] rounded-md border border-danger/25 bg-danger/5 px-3 py-[11px] text-[12px] leading-[1.5] text-danger" />}

        <section className="grid grid-cols-3 gap-[15px] max-[900px]:grid-cols-2 max-[620px]:gap-[9px]" aria-label="Subscription totals">
          <article className="flex min-h-[130px] flex-col gap-[11px] rounded-[9px] border border-border bg-surface p-5 max-[620px]:min-h-[105px] max-[620px]:p-4 justify-center">
            <span className="text-[9px] font-bold tracking-[1px] text-muted">MONTHLY COST</span>
            {summary?.monthlyCost?.length ? summary.monthlyCost.map((total) =>
              <strong className="font-display text-[23px] tracking-[-0.8px] text-secondary" key={total.currency}>{formatCurrency(Number(total.amount), total.currency)}</strong>) : <strong className="font-display text-[23px] tracking-[-0.8px] text-secondary">{formatCurrency(0, summaryCurrency || "USD")}</strong>}
            <small className="text-[11px] text-muted">Active subscriptions · normalized</small>
          </article>
          <article className="flex min-h-[130px] flex-col gap-[11px] rounded-[9px] border border-border bg-surface p-5 max-[620px]:min-h-[105px] max-[620px]:p-4 justify-center">
            <span className="text-[9px] font-bold tracking-[1px] text-muted">ANNUAL COST</span>
            {summary?.annualCost?.length ? summary.annualCost.map((total) =>
              <strong className="font-display text-[23px] tracking-[-0.8px] text-secondary" key={total.currency}>{formatCurrency(Number(total.amount), total.currency)}</strong>) : <strong className="font-display text-[23px] tracking-[-0.8px] text-secondary">{formatCurrency(0, summaryCurrency || "USD")}</strong>}
            <small className="text-[11px] text-muted">Estimated yearly spend</small>
          </article>
          <article className="flex h-[130px] min-h-0 flex-col overflow-hidden rounded-[9px] border border-border bg-surface p-5 max-[620px]:col-span-2 max-[620px]:h-[105px] max-[620px]:p-4">
            <span className="text-[9px] font-bold tracking-[1px] text-muted">MONTHLY BY CATEGORY</span>
            <div className="flex min-h-0 flex-1 flex-col gap-1 overflow-y-auto pr-2">
              {summary?.spendingByCategory?.length ? summary.spendingByCategory.map((category) => (
                <div className="flex items-center justify-between gap-2.5 text-[11px]" key={`${category.categoryId || "none"}-${category.currency}`}>
                  <b>{category.categoryName}</b>
                  <strong className="whitespace-nowrap">{formatCurrency(Number(category.monthlyCost), category.currency)}</strong>
                </div>
              )) : <small className="text-[11px] text-muted">No active subscription spend yet</small>}
            </div>
          </article>
        </section>

        <div className="mt-[15px] grid grid-cols-[minmax(180px,0.8fr)_minmax(220px,1fr)] gap-3 max-[900px]:grid-cols-2 max-[620px]:mt-2.5 max-[620px]:grid-cols-1 max-[620px]:gap-[9px]">
          <section className="min-w-0 rounded-[9px] border border-border bg-surface p-[17px]">
            <div className="mb-[14px] flex items-start justify-between gap-2.5">
              <div><h2 className="mb-[5px] font-display text-[15px] tracking-[-0.3px] font-bold">Preferred currency</h2><p className="m-0 text-[10px] text-muted">Convert your totals to one currency</p></div>
            </div>
            <label className="grid gap-[6px] text-[10px] font-semibold text-secondary">
              <span>Display currency</span>
              <select className="h-[37px] w-full min-w-0 rounded-md border border-border bg-white px-[9px] text-[11px] outline-none focus:border-primary focus:ring-[3px] focus:ring-primary/10" value={summaryCurrency} onChange={changePreferredCurrency}>
                {currencyCodes.map((currency) => <option key={currency} value={currency}>{currency}</option>)}
              </select>
            </label>
          </section>
          <section className="min-w-0 rounded-[9px] border border-border bg-surface p-[17px] max-[900px]:col-span-2 max-[620px]:col-span-1">
            <div className="mb-[14px] flex items-start justify-between gap-2.5">
              <div><h2 className="mb-[5px] font-display text-[15px] tracking-[-0.3px] font-bold">Categories</h2><p className="m-0 text-[10px] text-muted  font-bold">Organize subscriptions your way</p></div>
              <button className="border-0 bg-transparent px-0 py-[5px] text-[12px] font-semibold text-primary-hover hover:underline" type="button" onClick={() => setShowCategoryForm(true)}><span aria-hidden="true">+</span> Add</button>
            </div>
            <div className="flex flex-wrap gap-[7px]">
              {categories.map((category) => (
                <span className="inline-flex items-center gap-[6px] rounded-full border border-border px-2 py-1.5 text-[10px] text-secondary" key={category.id}>
                  <i className="h-2 w-2 rounded-full bg-primary" style={category.color ? { backgroundColor: category.color } : undefined} />
                  {category.name}
                  {category.deletable === true && <button
                    className="grid h-5 w-5 place-items-center rounded-full border border-danger/20 bg-danger/5 p-0 text-danger transition-colors hover:border-danger/40 hover:bg-danger/10 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-danger disabled:cursor-wait disabled:opacity-50"
                    type="button"
                    aria-label={`Delete ${category.name} category`}
                    title={`Delete ${category.name}`}
                    onClick={() => deleteCategory(category)}
                    disabled={deletingCategoryId === category.id}
                  >
                    {deletingCategoryId === category.id ? <span className="text-[11px] leading-none">…</span> : <svg aria-hidden="true" className="h-[10px] w-[10px]" viewBox="0 0 12 12" fill="none">
                      <path d="m3 3 6 6M9 3 3 9" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" />
                    </svg>}
                  </button>}
                </span>
              ))}
            </div>
          </section>
        </div>

        <section className="mt-5 rounded-[9px] border border-border bg-surface p-[22px] max-[620px]:mt-3 max-[620px]:p-[15px]">
          <div className="mb-[17px] flex items-center justify-between gap-4 max-[620px]:items-start">
            <div><h2 className="mb-[5px] font-display text-lg tracking-[-0.5px]">Coming up</h2><p className="m-0 text-[11px] text-muted">Upcoming renewals for active subscriptions</p></div>
            <label>
              <span className="sr-only">Upcoming payment range</span>
              <select className="min-h-[39px] rounded-md border border-border bg-white px-[11px] text-[11px] text-secondary outline-none focus:border-primary focus:ring-[3px] focus:ring-primary/10" value={upcomingDays} onChange={(event) => setUpcomingDays(Number(event.target.value))}>
                <option value="7">Next 7 days</option>
                <option value="30">Next 30 days</option>
                <option value="90">Next 90 days</option>
              </select>
            </label>
          </div>
          {loading ? <p className="m-0 py-[17px] pb-1 text-[12px] text-muted">Loading renewals…</p> : upcoming.length ? <div className="grid grid-cols-[repeat(auto-fit,minmax(215px,1fr))] gap-2.5">{upcoming.map((item) => (
            <div className="flex min-w-0 items-center gap-[11px] rounded-[7px] border border-border p-[11px]" key={item.id}>
              <span className="grid h-[37px] w-[37px] flex-none place-items-center rounded-[9px] bg-primary-tint font-bold text-primary-hover">{item.name.slice(0, 1).toUpperCase()}</span>
              <span className="grid min-w-0 flex-1 gap-1 text-[11px]"><b className="overflow-hidden text-ellipsis whitespace-nowrap">{item.name}</b><small className="text-[10px] text-muted">{formatDate(item.nextBillingDate)}</small></span>
              <strong className="whitespace-nowrap text-[11px]">{formatCurrency(Number(item.price), item.currency)}</strong>
            </div>
          ))}</div> : <p className="m-0 py-[17px] pb-1 text-[12px] text-muted">Nothing due in the next {upcomingDays} days.</p>}
        </section>

        <section className="mt-5 rounded-[9px] border border-border bg-surface p-[22px] max-[620px]:mt-3 max-[620px]:p-[15px]">
          <div className="mb-[17px] flex items-center justify-between gap-4 max-[620px]:items-start">
            <div>
              <div className="flex items-center gap-2">
                <h2 className="mb-[5px] font-display text-lg tracking-[-0.5px]">All subscriptions</h2>
                <ResetFiltersButton onClick={resetSearchFilters} disabled={!searchFiltersChanged} />
              </div>
              <p className="m-0 text-[11px] text-muted">{loading ? "Updating results…" : `Showing ${visibleSubscriptions.length} of ${filteredSubscriptions.length} matching ${filteredSubscriptions.length === 1 ? "payment" : "payments"}`}</p>
            </div>
            <button className="flex h-9 w-auto items-center justify-center rounded-md border border-border bg-surface px-[13px] text-[11px] font-semibold text-secondary hover:bg-background disabled:cursor-not-allowed disabled:opacity-50" type="button" onClick={exportCsv} disabled={!filteredSubscriptions.length}>Export CSV</button>
          </div>
          <div className="mb-[13px] grid grid-cols-[minmax(170px,1fr)_repeat(5,minmax(120px,0.6fr))] gap-2 max-[900px]:grid-cols-2 max-[620px]:grid-cols-2">
            <input className="min-h-[39px] min-w-0 rounded-md border border-border bg-white px-[11px] text-[11px] text-secondary outline-none focus:border-primary focus:ring-[3px] focus:ring-primary/10 max-[900px]:col-span-2 max-[620px]:col-span-2" aria-label="Search subscriptions" placeholder="Search subscriptions…" value={search} onChange={(event) => setSearch(event.target.value)} />
            <select className="min-h-[39px] min-w-0 rounded-md border border-border bg-white px-[11px] text-[11px] text-secondary outline-none focus:border-primary focus:ring-[3px] focus:ring-primary/10" aria-label="Filter by status" value={statusFilter} onChange={(event) => setStatusFilter(event.target.value)}>
              <option value="ALL">All statuses</option><option value="ACTIVE">Active</option><option value="PAUSED">Paused</option><option value="CANCELLED">Cancelled</option>
            </select>
            <select className="min-h-[39px] min-w-0 rounded-md border border-border bg-white px-[11px] text-[11px] text-secondary outline-none focus:border-primary focus:ring-[3px] focus:ring-primary/10" aria-label="Filter by category" value={categoryFilter} onChange={(event) => setCategoryFilter(event.target.value)}>
              <option value="ALL">All categories</option>{categories.map((category) => <option key={category.id} value={category.id}>{category.name}</option>)}
            </select>
            <select className="min-h-[39px] min-w-0 rounded-md border border-border bg-white px-[11px] text-[11px] text-secondary outline-none focus:border-primary focus:ring-[3px] focus:ring-primary/10" aria-label="Filter by billing cycle" value={cycleFilter} onChange={(event) => setCycleFilter(event.target.value)}>
              <option value="ALL">All cycles</option><option value="WEEKLY">Weekly</option><option value="MONTHLY">Monthly</option><option value="YEARLY">Yearly</option>
            </select>
            <select className="min-h-[39px] min-w-0 rounded-md border border-border bg-white px-[11px] text-[11px] text-secondary outline-none focus:border-primary focus:ring-[3px] focus:ring-primary/10" aria-label="Sort subscriptions" value={sortBy} onChange={(event) => setSortBy(event.target.value)}>
              <option value="date">Sort: next date</option><option value="name">Sort: name</option>
              <option value="status">Sort: status</option><option value="category">Sort: category</option>
              <option value="cycle">Sort: billing cycle</option>
            </select>
            <select className="min-h-[39px] min-w-0 rounded-md border border-border bg-white px-[11px] text-[11px] text-secondary outline-none focus:border-primary focus:ring-[3px] focus:ring-primary/10" aria-label="Sort direction" value={sortDirection} onChange={(event) => setSortDirection(event.target.value)}>
              <option value="ASCENDING">Ascending</option><option value="DESCENDING">Descending</option>
            </select>
          </div>
          {loading ? <p className="m-0 py-[17px] pb-1 text-[12px] text-muted">Loading subscriptions…</p> : filteredSubscriptions.length ? (
            <div className="grid gap-[9px] overflow-x-auto">{visibleSubscriptions.map((item) => {
              const cycleProgress = item.status === "ACTIVE" ? getCycleProgress(item) : null;
              return (
              <article className="flex min-w-[620px] items-center gap-2.5 rounded-lg border border-border bg-white p-3" key={item.id}>
                <span className="grid h-[37px] w-[37px] flex-none place-items-center rounded-[9px] bg-primary-tint font-bold text-primary-hover" style={item.categoryColor ? { backgroundColor: `${item.categoryColor}20`, color: item.categoryColor } : undefined}>
                  {item.name.slice(0, 1).toUpperCase()}
                </span>
                <div className="min-w-0 flex-1">
                  <div className="flex items-center gap-[9px]"><h3 className="m-0 overflow-hidden text-ellipsis whitespace-nowrap text-[13px]">{item.name}</h3><span className={`rounded-full px-[7px] py-1 text-[9px] font-semibold capitalize ${item.status === "ACTIVE" ? "bg-emerald-50 text-emerald-700" : item.status === "PAUSED" ? "bg-yellow-50 text-yellow-700" : "bg-red-50 text-red-700"}`}>{item.status.toLowerCase()}</span></div>
                  <p className="mt-[5px] mb-0 text-[10px] text-muted">{item.categoryName || "Uncategorized"} · {item.billingCycle.toLowerCase()} · Next {formatDate(item.nextBillingDate)}</p>
                  {item.paymentMethod && <small className="mt-[5px] block text-[10px] text-muted">{item.paymentMethod}</small>}
                  {item.notes && <small className="mt-[5px] block max-w-[440px] overflow-hidden text-ellipsis whitespace-nowrap text-[10px] text-muted">{item.notes}</small>}
                </div>
                {cycleProgress && (
                  <div className="grid w-[180px] shrink-0 content-center gap-1" aria-label="Billing cycle remaining">
                    <span className="truncate text-[11px] font-medium leading-4 text-muted">
                      {cycleProgress.isOverdue ? "0 days left" : `${cycleProgress.daysRemaining} ${cycleProgress.daysRemaining === 1 ? "day" : "days"} left`}
                    </span>
                    <div
                      className="h-2 overflow-hidden rounded-full bg-border/60"
                      role="progressbar"
                      aria-label="Time remaining in billing cycle"
                      aria-valuemin={0}
                      aria-valuemax={100}
                      aria-valuenow={cycleProgress.percentageRemaining}
                      aria-valuetext={`${cycleProgress.daysRemaining} ${cycleProgress.daysRemaining === 1 ? "day" : "days"} remaining`}
                    >
                      <div className="h-full rounded-full bg-primary transition-[width]" style={{ width: `${cycleProgress.percentageRemaining}%` }} />
                    </div>
                  </div>
                )}
                {!cycleProgress && <div className="w-[180px] shrink-0" aria-hidden="true" />}
                <div className="grid w-[110px] shrink-0 gap-1 text-right">
                  <strong className="text-[12px]">{formatCurrency(Number(item.price), item.currency)}</strong>
                  <small className="text-[9px] text-muted">per {item.billingCycle.toLowerCase()}</small>
                  <small className="text-[9px] text-muted">{formatCurrency(monthlyEquivalent(item), item.currency)} / mo</small>
                </div>
                <div className="flex shrink-0 flex-nowrap items-center justify-end gap-[9px] whitespace-nowrap">
                  <button className="border-0 bg-transparent px-0 py-[5px] text-[10px] font-semibold text-primary-hover hover:underline" type="button" onClick={() => openEdit(item)}>Edit</button>
                  {item.status === "ACTIVE" && <button className="border-0 bg-transparent px-0 py-[5px] text-[10px] font-semibold text-primary-hover hover:underline" type="button" onClick={() => changeStatus(item, "PAUSED")}>Pause</button>}
                  {item.status === "PAUSED" && <button className="border-0 bg-transparent px-0 py-[5px] text-[10px] font-semibold text-primary-hover hover:underline" type="button" onClick={() => changeStatus(item, "ACTIVE")}>Resume</button>}
                  {item.status !== "CANCELLED" && <button className="border-0 bg-transparent px-0 py-[5px] text-[10px] font-semibold text-danger hover:underline" type="button" onClick={() => changeStatus(item, "CANCELLED")}>Cancel</button>}
                  {item.status === "CANCELLED" && <button className="border-0 bg-transparent px-0 py-[5px] text-[10px] font-semibold text-primary-hover hover:underline" type="button" onClick={() => changeStatus(item, "ACTIVE")}>Restore</button>}
                  <button className="border-0 bg-transparent px-0 py-[5px] text-[10px] font-semibold text-danger hover:underline disabled:cursor-wait disabled:opacity-50" type="button" onClick={() => deleteSubscription(item)} disabled={deletingSubscriptionId === item.id} aria-label={`Delete ${item.name} subscription`}>{deletingSubscriptionId === item.id ? "Deleting…" : "Delete"}</button>
                  {!!item.statusHistory?.length && <details className="relative text-[10px] text-muted">
                    <summary className="cursor-pointer">History</summary>
                    <ul className="absolute right-0 z-[1] mt-[7px] w-max max-w-[260px] rounded-md border border-border bg-white py-[9px] pr-3 pl-[25px] shadow-[0_8px_20px_rgba(15,23,42,0.1)]">{item.statusHistory.map((entry, index) => (
                      <li key={`${entry.changedAt}-${index}`}>{entry.fromStatus ? `${entry.fromStatus.toLowerCase()} → ` : ""}{entry.toStatus.toLowerCase()} · {formatDate(entry.changedAt)}</li>
                    ))}</ul>
                  </details>}
                </div>
              </article>
              );
            })}</div>
          ) : <p className="m-0 py-[17px] pb-1 text-[12px] text-muted">{subscriptions.length ? "No subscriptions match those filters." : "No subscriptions yet. Add one to get started."}</p>}
          {!loading && visibleSubscriptions.length > RESULTS_PER_PAGE && visibleSubscriptions.length === filteredSubscriptions.length && (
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
          {!loading && visibleSubscriptions.length < filteredSubscriptions.length && (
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
      </section>
      {showForm && <SubscriptionForm
        initialSubscription={formSubscription}
        categories={categories}
        preferredCurrency={summaryCurrency}
        busy={busy}
        onSubmit={saveSubscription}
        onCancel={() => { setShowForm(false); setFormSubscription(null); }}
      />}
      {showCategoryForm && <CategoryForm
        busy={busy}
        onSubmit={createCategory}
        onCancel={() => setShowCategoryForm(false)}
      />}
    </>
  );
}
