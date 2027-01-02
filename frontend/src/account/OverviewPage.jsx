import { useEffect, useState } from "react";
import { apiRequest, authRequest, currencyRequest, subscriptionRequest } from "../api.js";
import { ErrorAlert } from "../components/ErrorAlert.jsx";
import { SubscriptionOverview } from "./subscription/components/SubscriptionOverview.jsx";
import { TaxObligationOverview } from "./tax-obligation/components/TaxObligationOverview.jsx";

const dashboardViews = ["subscriptions", "both", "taxes"];

function dashboardViewStorageKey(email) {
  return `subtrack-dashboard-view:${email}`;
}

function getSavedDashboardView(email) {
  const savedView = localStorage.getItem(dashboardViewStorageKey(email));
  return dashboardViews.includes(savedView) ? savedView : "both";
}

export function OverviewPage({ auth }) {
  const [dashboardView, setDashboardView] = useState(() => getSavedDashboardView(auth.email));
  const [subscriptions, setSubscriptions] = useState([]);
  const [summary, setSummary] = useState(null);
  const [upcoming, setUpcoming] = useState([]);
  const [taxSummary, setTaxSummary] = useState(null);
  const [taxPeriodAmounts, setTaxPeriodAmounts] = useState({ monthly: 0, annual: 0 });
  const [taxUpcoming, setTaxUpcoming] = useState([]);
  const [largestTaxObligations, setLargestTaxObligations] = useState([]);
  const [taxLoading, setTaxLoading] = useState(true);
  const [taxPeriodLoading, setTaxPeriodLoading] = useState(true);
  const [taxUpcomingLoading, setTaxUpcomingLoading] = useState(true);
  const [taxLargestLoading, setTaxLargestLoading] = useState(true);
  const [currencyCodes, setCurrencyCodes] = useState(["EUR", "USD"]);
  const [displayCurrency, setDisplayCurrency] = useState(auth.preferredCurrency || "EUR");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;
    Promise.all([
      subscriptionRequest("/query", auth.accessToken, {
        method: "POST",
        body: JSON.stringify({ subscriptionSortBy: "NEXT_DATE", directionSortBy: "ASCENDING" }),
      }),
      subscriptionRequest("/upcoming?days=30", auth.accessToken),
      currencyRequest("/rates?base=EUR", auth.accessToken),
    ]).then(([items, renewals, rates]) => {
      if (!active) return;
      setSubscriptions(items);
      setUpcoming(renewals);
      setCurrencyCodes([...new Set([rates.baseCurrency, ...Object.keys(rates.rates || {})])].sort());
    }).catch((requestError) => {
      if (active) setError(requestError.message || "Could not load overview data.");
    }).finally(() => {
      if (active) setLoading(false);
    });
    return () => { active = false; };
  }, [auth.accessToken]);

  useEffect(() => {
    let active = true;
    const query = displayCurrency ? `?currency=${encodeURIComponent(displayCurrency)}` : "";
    subscriptionRequest(`/summary${query}`, auth.accessToken)
      .then((result) => { if (active) setSummary(result); })
      .catch((requestError) => {
        if (active) setError(requestError.message || "Could not load spending summary.");
      });
    return () => { active = false; };
  }, [auth.accessToken, displayCurrency]);

  useEffect(() => {
    let active = true;

    apiRequest("/tax-obligations/summary", auth.accessToken)
      .then((result) => { if (active) setTaxSummary(result); })
      .catch((requestError) => { if (active) setError(requestError.message || "Could not load the tax summary."); })
      .finally(() => { if (active) setTaxLoading(false); });

    apiRequest("/tax-obligations/upcoming?days=30", auth.accessToken)
      .then((items) => { if (active) setTaxUpcoming(items); })
      .catch((requestError) => { if (active) setError(requestError.message || "Could not load upcoming tax obligations."); })
      .finally(() => { if (active) setTaxUpcomingLoading(false); });

    apiRequest("/tax-obligations/query", auth.accessToken, {
      method: "POST",
      body: JSON.stringify({
        isPaid: false,
        sortBy: "AMOUNT",
        directionSortBy: "DESCENDING",
      }),
    }).then((items) => {
      if (!active) return;
      setLargestTaxObligations(items);

      const today = new Date();
      const year = today.getFullYear();
      const month = String(today.getMonth() + 1).padStart(2, "0");
      const firstOfYear = `${year}-01-01`;
      const lastOfYear = `${year}-12-31`;
      const firstOfMonth = `${year}-${month}-01`;
      const lastDay = new Date(year, today.getMonth() + 1, 0).getDate();
      const lastOfMonth = `${year}-${month}-${String(lastDay).padStart(2, "0")}`;
      const unpaidInYear = items.filter((item) =>
        item.dueDate >= firstOfYear && item.dueDate <= lastOfYear
      );
      const monthly = unpaidInYear
        .filter((item) => item.dueDate >= firstOfMonth && item.dueDate <= lastOfMonth)
        .reduce((total, item) => total + Number(item.amount), 0);
      const annual = unpaidInYear.reduce((total, item) => total + Number(item.amount), 0);
      setTaxPeriodAmounts({ monthly, annual });
      setTaxPeriodLoading(false);
    }).catch((requestError) => {
      if (active) setError(requestError.message || "Could not load tax obligations.");
      if (active) setTaxPeriodLoading(false);
    }).finally(() => {
      if (active) setTaxLargestLoading(false);
    });

    return () => { active = false; };
  }, [auth.accessToken]);

  async function changePreferredCurrency(event) {
    const currency = event.target.value;
    setError("");
    try {
      await authRequest("/api/settings/preferred-currency", auth.accessToken, {
        method: "PUT",
        body: JSON.stringify({ currency }),
      });
      setDisplayCurrency(currency);
      const stored = JSON.parse(sessionStorage.getItem("subtrack-auth") || "{}");
      const nextAuth = { ...stored, preferredCurrency: currency };
      sessionStorage.setItem("subtrack-auth", JSON.stringify(nextAuth));
      window.dispatchEvent(new CustomEvent("subtrack-auth-refreshed", { detail: nextAuth }));
    } catch (requestError) {
      setError(requestError.message || "Could not update preferred currency.");
    }
  }

  function changeDashboardView(view) {
    localStorage.setItem(dashboardViewStorageKey(auth.email), view);
    setDashboardView(view);
  }

  return (
    <section className="mx-auto w-full max-w-[1120px]">
      <div className="flex items-end justify-between gap-6 py-[42px] pb-[27px] max-[620px]:flex-col max-[620px]:items-start max-[620px]:py-[30px] max-[620px]:pb-5">
        <div>
          <span className="text-[9px] font-bold tracking-[1.7px] text-muted">OVERVIEW</span>
          <h1 className="mt-3 mb-2 max-w-[650px] font-display text-[clamp(29px,4vw,42px)] font-semibold leading-[1.15] tracking-[-1.8px] max-[620px]:text-[31px]">Your account, at a glance.</h1>
          <p className="m-0 text-[13px] text-muted">Keep subscriptions and tax obligations in one place.</p>
        </div>
        <div className="relative grid shrink-0 grid-cols-3 rounded-lg border border-border bg-surface p-1 max-[620px]:w-full" role="group" aria-label="Choose dashboard sections">
          <span
            aria-hidden="true"
            className={`pointer-events-none absolute top-1 bottom-1 left-1 w-[calc((100%-8px)/3)] rounded-md bg-primary transition-transform duration-300 ease-in-out motion-reduce:transition-none ${dashboardView === "subscriptions" ? "translate-x-0" : dashboardView === "both" ? "translate-x-full" : "translate-x-[200%]"}`}
          />
          {[
            ["subscriptions", "Subscriptions", "Subs"],
            ["both", "Both", "Both"],
            ["taxes", "Tax obligations", "Taxes"],
          ].map(([view, label, compactLabel]) => (
            <button
              className={`relative z-[1] whitespace-nowrap rounded-md px-3 py-2 text-[11px] font-semibold transition-colors duration-200 motion-reduce:transition-none ${dashboardView === view ? "text-surface" : "text-muted hover:text-secondary"}`}
              type="button"
              aria-pressed={dashboardView === view}
              key={view}
              onClick={() => changeDashboardView(view)}
            >
              <span className="max-[620px]:hidden">{label}</span>
              <span className="hidden max-[620px]:inline">{compactLabel}</span>
            </button>
          ))}
        </div>
      </div>
      {error && <ErrorAlert message={error} className="mb-[15px] rounded-md border border-danger/25 bg-danger/5 px-3 py-[11px] text-[12px] leading-[1.5] text-danger" />}
      <div className="overview-panels mt-5" data-view={dashboardView}>
        <div
          className="overview-panel overview-subscriptions grid min-w-0 content-start gap-[15px]"
          aria-hidden={dashboardView === "taxes"}
          inert={dashboardView === "taxes"}
        >
          <SubscriptionOverview
            subscriptions={subscriptions}
            summary={summary}
            upcoming={upcoming}
            currencyCodes={currencyCodes}
            displayCurrency={displayCurrency}
            loading={loading}
            onChangePreferredCurrency={changePreferredCurrency}
          />
      </div>
      <div aria-hidden="true" className="overview-divider bg-border" />
      <div
        className="overview-panel overview-taxes min-w-0"
        aria-hidden={dashboardView === "subscriptions"}
        inert={dashboardView === "subscriptions"}
      >
        <TaxObligationOverview
          summary={taxSummary}
          monthlyAmount={taxPeriodAmounts.monthly}
          annualAmount={taxPeriodAmounts.annual}
          upcoming={taxUpcoming}
          largest={largestTaxObligations}
          loading={taxLoading}
          loadingPeriod={taxPeriodLoading}
          loadingUpcoming={taxUpcomingLoading}
          loadingLargest={taxLargestLoading}
          currency={displayCurrency}
        />
      </div>
      </div>
    </section>
  );
}
