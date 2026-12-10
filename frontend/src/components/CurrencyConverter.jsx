import { useEffect, useState } from "react";
import { currencyRequest } from "../api.js";
import { formatDate } from "../utils/date.js";

function formatCurrency(amount, currency) {
  try {
    return new Intl.NumberFormat(undefined, { style: "currency", currency }).format(amount);
  } catch {
    return `${amount.toFixed(2)} ${currency}`;
  }
}

export function CurrencyConverter({ auth, currencyCodes: providedCurrencyCodes, onError }) {
  const [currencyCodes, setCurrencyCodes] = useState(providedCurrencyCodes || ["EUR", "USD"]);
  const [converter, setConverter] = useState({ amount: "1", from: "EUR", to: "USD" });
  const [conversion, setConversion] = useState(null);
  const [converting, setConverting] = useState(false);

  useEffect(() => {
    if (providedCurrencyCodes) {
      setCurrencyCodes(providedCurrencyCodes);
      return;
    }

    let active = true;
    currencyRequest("/rates?base=EUR", auth.accessToken)
      .then((result) => {
        if (!active) return;
        const codes = [...new Set([result.baseCurrency, ...Object.keys(result.rates || {})])].sort();
        setCurrencyCodes(codes);
        setConverter((current) => ({
          ...current,
          from: codes.includes(current.from) ? current.from : result.baseCurrency,
          to: codes.includes(current.to) ? current.to : (codes.includes("USD") ? "USD" : codes[0]),
        }));
      })
      .catch((requestError) => {
        if (active) onError?.(requestError.message || "Could not load currency rates.");
      });
    return () => { active = false; };
  }, [auth.accessToken, providedCurrencyCodes, onError]);

  useEffect(() => {
    setConverter((current) => ({
      ...current,
      from: currencyCodes.includes(current.from) ? current.from : currencyCodes[0],
      to: currencyCodes.includes(current.to) ? current.to : (currencyCodes.includes("USD") ? "USD" : currencyCodes[0]),
    }));
  }, [currencyCodes]);

  async function convertCurrency(event) {
    event.preventDefault();
    onError?.("");
    setConversion(null);
    setConverting(true);
    try {
      const params = new URLSearchParams({
        amount: converter.amount,
        from: converter.from,
        to: converter.to,
      });
      const result = await currencyRequest(`/convert?${params}`, auth.accessToken);
      setConversion(result);
    } catch (requestError) {
      onError?.(requestError.message || "Could not convert this amount.");
    } finally {
      setConverting(false);
    }
  }

  return (
    <section className="min-w-0 rounded-[9px] border border-border bg-surface p-[17px]">
      <div className="mb-[14px] flex items-start justify-between gap-2.5">
        <div><h2 className="mb-[5px] font-display text-[15px] tracking-[-0.3px]">Currency converter</h2><p className="m-0 text-[10px] text-muted">Exchange rates provided by Frankfurter</p></div>
      </div>
      <form className="grid grid-cols-[1.2fr_1fr_1fr_auto] items-end gap-2 max-[620px]:grid-cols-2" onSubmit={convertCurrency}>
        <label className="grid min-w-0 gap-[6px] text-[10px] font-semibold text-secondary">
          <span>Amount</span>
          <input className="h-[37px] w-full min-w-0 rounded-md border border-border bg-white px-[9px] text-[11px] outline-none focus:border-primary focus:ring-[3px] focus:ring-primary/10" type="number" min="0" step="0.01" value={converter.amount} onChange={(event) => setConverter((current) => ({ ...current, amount: event.target.value }))} required />
        </label>
        <label className="grid min-w-0 gap-[6px] text-[10px] font-semibold text-secondary">
          <span>From</span>
          <select className="h-[37px] w-full min-w-0 rounded-md border border-border bg-white px-[9px] text-[11px] outline-none focus:border-primary focus:ring-[3px] focus:ring-primary/10" value={converter.from} onChange={(event) => setConverter((current) => ({ ...current, from: event.target.value }))}>
            {currencyCodes.map((currency) => <option key={currency} value={currency}>{currency}</option>)}
          </select>
        </label>
        <label className="grid min-w-0 gap-[6px] text-[10px] font-semibold text-secondary">
          <span>To</span>
          <select className="h-[37px] w-full min-w-0 rounded-md border border-border bg-white px-[9px] text-[11px] outline-none focus:border-primary focus:ring-[3px] focus:ring-primary/10" value={converter.to} onChange={(event) => setConverter((current) => ({ ...current, to: event.target.value }))}>
            {currencyCodes.map((currency) => <option key={currency} value={currency}>{currency}</option>)}
          </select>
        </label>
        <button className="flex h-[37px] w-auto min-h-[37px] items-center justify-center rounded-md border border-border bg-surface px-[11px] text-[10px] font-semibold text-secondary hover:bg-background disabled:cursor-not-allowed disabled:opacity-50 max-[620px]:col-span-2 max-[620px]:w-full" type="submit" disabled={converting}>
          {converting ? "Converting…" : "Convert"}
        </button>
      </form>
      {conversion && <p className="mt-[11px] grid gap-1">
        <strong className="text-[14px]">{formatCurrency(Number(conversion.convertedAmount), conversion.toCurrency)}</strong>
        <span className="text-[9px] text-muted">{formatCurrency(Number(conversion.amount), conversion.fromCurrency)} · rate date {conversion.rateDate ? formatDate(conversion.rateDate) : "same currency"}</span>
      </p>}
    </section>
  );
}
