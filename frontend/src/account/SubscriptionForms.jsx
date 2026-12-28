import { useState } from "react";
import { ErrorAlert } from "../components/ErrorAlert.jsx";
import { formatDate, isValidDate } from "../utils/date.js";

export function SubscriptionForm({ initialSubscription, categories, preferredCurrency = "EUR", busy, onSubmit, onCancel }) {
  const [form, setForm] = useState(() => initialSubscription ? {
    name: initialSubscription.name,
    price: initialSubscription.price,
    currency: initialSubscription.currency,
    billingCycle: initialSubscription.billingCycle,
    startDate: initialSubscription.startDate || "",
    nextBillingDate: initialSubscription.nextBillingDate,
    paymentMethod: initialSubscription.paymentMethod || "",
    reminderDaysBefore: initialSubscription.reminderDaysBefore ?? "",
    categoryId: initialSubscription.categoryId || "",
    notes: initialSubscription.notes || "",
  } : {
    name: "",
    price: "",
    currency: preferredCurrency,
    billingCycle: "MONTHLY",
    startDate: "",
    nextBillingDate: "",
    paymentMethod: "",
    reminderDaysBefore: "",
    categoryId: "",
    notes: "",
  });
  const [error, setError] = useState("");

  function updateField(event) {
    setForm((current) => ({ ...current, [event.target.name]: event.target.value }));
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setError("");
    if ((!initialSubscription && !isValidDate(form.startDate))
      || (form.startDate && !isValidDate(form.startDate))
      || !isValidDate(form.nextBillingDate)) {
      setError("Enter a valid date in YYYY-MM-DD format.");
      return;
    }

    try {
      await onSubmit({
        ...form,
        startDate: form.startDate || null,
        price: Number(form.price),
        categoryId: form.categoryId ? Number(form.categoryId) : null,
        paymentMethod: form.paymentMethod.trim(),
        reminderDaysBefore: form.reminderDaysBefore === "" ? null : Number(form.reminderDaysBefore),
        notes: form.notes.trim(),
      });
    } catch (requestError) {
      setError(requestError.message || "Could not save this subscription.");
    }
  }

  return (
    <div className="fixed inset-0 z-10 grid overflow-auto bg-overlay/55 p-5 [place-items:center]" role="presentation" onMouseDown={(event) => {
      if (event.target === event.currentTarget && !busy) onCancel();
    }}>
      <section className="max-h-[calc(100vh-40px)] w-full max-w-[560px] overflow-y-auto rounded-[10px] bg-white p-[25px] shadow-[0_20px_70px_rgba(15,23,42,0.22)] max-[620px]:p-5" role="dialog" aria-modal="true" aria-labelledby="subscription-form-title">
        <div className="mb-5 flex items-start justify-between">
          <div>
            <span className="text-[9px] font-bold tracking-[1.7px] text-muted">{initialSubscription ? "SUBSCRIPTION DETAILS" : "NEW RECURRING PAYMENT"}</span>
            <h2 id="subscription-form-title" className="mt-2 font-display text-[22px] tracking-[-0.8px]">{initialSubscription ? "Edit subscription" : "Add a subscription"}</h2>
          </div>
          <button className="border-0 bg-transparent px-[3px] text-[25px] leading-none text-muted" type="button" aria-label="Close form" onClick={onCancel}>×</button>
        </div>
        <form className="grid gap-[14px]" onSubmit={handleSubmit}>
          <label className="grid gap-2 text-[11px] font-semibold text-secondary">
            <span>Name</span>
            <input className="h-[41px] w-full rounded-md border border-border bg-white px-[11px] text-[12px] font-normal text-secondary outline-none focus:border-primary focus:ring-[3px] focus:ring-primary/10" name="name" value={form.name} onChange={updateField} maxLength={100} required />
          </label>
          <div className="grid grid-cols-2 gap-3 max-[620px]:grid-cols-1 max-[620px]:gap-[14px]">
            <label className="grid gap-2 text-[11px] font-semibold text-secondary">
              <span>Price</span>
              <input className="h-[41px] w-full rounded-md border border-border bg-white px-[11px] text-[12px] font-normal text-secondary outline-none focus:border-primary focus:ring-[3px] focus:ring-primary/10" name="price" type="number" min="0.01" step="0.01" value={form.price} onChange={updateField} required />
            </label>
            <label className="grid gap-2 text-[11px] font-semibold text-secondary">
              <span>Currency</span>
              <input className="h-[41px] w-full rounded-md border border-border bg-white px-[11px] text-[12px] font-normal text-secondary outline-none focus:border-primary focus:ring-[3px] focus:ring-primary/10" name="currency" value={form.currency} onChange={updateField} maxLength={3} minLength={3} pattern="[A-Z]{3}" title="Use a 3-letter uppercase code, such as USD" required />
            </label>
          </div>
          <div className="grid grid-cols-2 gap-3 max-[620px]:grid-cols-1 max-[620px]:gap-[14px]">
            <label className="grid gap-2 text-[11px] font-semibold text-secondary">
              <span>Billing cycle</span>
              <select className="h-[41px] w-full rounded-md border border-border bg-white px-[11px] text-[12px] font-normal text-secondary outline-none focus:border-primary focus:ring-[3px] focus:ring-primary/10" name="billingCycle" value={form.billingCycle} onChange={updateField}>
                <option value="WEEKLY">Weekly</option>
                <option value="MONTHLY">Monthly</option>
                <option value="YEARLY">Yearly</option>
              </select>
            </label>
            <label className="grid gap-2 text-[11px] font-semibold text-secondary">
              <span>Start date</span>
              <input className="h-[41px] w-full rounded-md border border-border bg-white px-[11px] text-[12px] font-normal text-secondary outline-none focus:border-primary focus:ring-[3px] focus:ring-primary/10" name="startDate" type="date" value={form.startDate} onChange={updateField} required={!initialSubscription} />
            </label>
          </div>
          <label className="grid gap-2 text-[11px] font-semibold text-secondary">
            <span>Next billing date</span>
            <input className="h-[41px] w-full rounded-md border border-border bg-white px-[11px] text-[12px] font-normal text-secondary outline-none focus:border-primary focus:ring-[3px] focus:ring-primary/10" name="nextBillingDate" type="date" placeholder="YYYY-MM-DD" value={form.nextBillingDate} onChange={updateField} required />
          </label>
          <label className="grid gap-2 text-[11px] font-semibold text-secondary">
            <span>Renewal reminder override</span>
            <input
              className="h-[41px] w-full rounded-md border border-border bg-white px-[11px] text-[12px] font-normal text-secondary outline-none focus:border-primary focus:ring-[3px] focus:ring-primary/10"
              name="reminderDaysBefore"
              type="number"
              min="0"
              max="365"
              value={form.reminderDaysBefore}
              onChange={updateField}
              placeholder="Use account default"
            />
          </label>
          <div className="grid grid-cols-2 gap-3 max-[620px]:grid-cols-1 max-[620px]:gap-[14px]">
            <label className="grid gap-2 text-[11px] font-semibold text-secondary">
              <span>Category</span>
              <select className="h-[41px] w-full rounded-md border border-border bg-white px-[11px] text-[12px] font-normal text-secondary outline-none focus:border-primary focus:ring-[3px] focus:ring-primary/10" name="categoryId" value={form.categoryId} onChange={updateField}>
                <option value="">Uncategorized</option>
                {categories.map((category) => <option key={category.id} value={category.id}>{category.name}</option>)}
              </select>
            </label>
            <label className="grid gap-2 text-[11px] font-semibold text-secondary">
              <span>Payment method</span>
              <input className="h-[41px] w-full rounded-md border border-border bg-white px-[11px] text-[12px] font-normal text-secondary outline-none focus:border-primary focus:ring-[3px] focus:ring-primary/10" name="paymentMethod" value={form.paymentMethod} onChange={updateField} maxLength={50} placeholder="e.g. Visa ending 1234" />
            </label>
          </div>
          <label className="grid gap-2 text-[11px] font-semibold text-secondary">
            <span>Notes</span>
            <textarea className="w-full resize-y rounded-md border border-border bg-white px-[11px] py-2.5 text-[12px] font-normal text-secondary outline-none focus:border-primary focus:ring-[3px] focus:ring-primary/10" name="notes" value={form.notes} onChange={updateField} rows="3" maxLength="2000" placeholder="Anything you want to remember" />
          </label>
          {error && <ErrorAlert message={error} className="rounded-md border border-danger/25 bg-danger/5 px-3 py-[11px] text-[12px] leading-[1.5] text-danger" />}
          <div className="mt-1 flex justify-end gap-[9px]">
            <button className="flex h-[42px] w-auto items-center justify-center rounded-md border border-border bg-surface px-4 text-[11px] font-semibold text-secondary hover:bg-background disabled:cursor-not-allowed disabled:opacity-50" type="button" onClick={onCancel} disabled={busy}>Cancel</button>
            <button className="flex h-[42px] min-w-[140px] w-auto items-center justify-center rounded-md bg-primary px-4 text-[11px] font-semibold text-surface hover:bg-primary-hover disabled:cursor-wait disabled:opacity-70" type="submit" disabled={busy}>
              <span>{busy ? "Saving…" : initialSubscription ? "Save changes" : "Add subscription"}</span>
            </button>
          </div>
        </form>
      </section>
    </div>
  );
}
export function CategoryForm({ busy, onSubmit, onCancel }) {
  const [name, setName] = useState("");
  const [color, setColor] = useState("#10b981");
  const [error, setError] = useState("");

  async function handleSubmit(event) {
    event.preventDefault();
    setError("");
    try {
      await onSubmit({ name: name.trim(), color });
    } catch (requestError) {
      setError(requestError.message || "Could not create this category.");
    }
  }

  return (
    <div className="fixed inset-0 z-10 grid overflow-auto bg-overlay/55 p-5 [place-items:center]" role="presentation" onMouseDown={(event) => {
      if (event.target === event.currentTarget && !busy) onCancel();
    }}>
      <section className="max-h-[calc(100vh-40px)] w-full max-w-[560px] overflow-y-auto rounded-[10px] bg-white p-[25px] shadow-[0_20px_70px_rgba(15,23,42,0.22)] max-[620px]:p-5" role="dialog" aria-modal="true" aria-labelledby="category-form-title">
        <div className="mb-5 flex items-start justify-between">
          <div>
            <span className="text-[9px] font-bold tracking-[1.7px] text-muted">MAKE IT YOURS</span>
            <h2 id="category-form-title" className="mt-2 font-display text-[22px] tracking-[-0.8px]">Create a category</h2>
          </div>
          <button className="border-0 bg-transparent px-[3px] text-[25px] leading-none text-muted" type="button" aria-label="Close form" onClick={onCancel}>×</button>
        </div>
        <form className="grid gap-[14px]" onSubmit={handleSubmit}>
          <label className="grid gap-2 text-[11px] font-semibold text-secondary">
            <span>Name</span>
            <input className="h-[41px] w-full rounded-md border border-border bg-white px-[11px] text-[12px] font-normal text-secondary outline-none focus:border-primary focus:ring-[3px] focus:ring-primary/10" value={name} onChange={(event) => setName(event.target.value)} maxLength={50} required />
          </label>
          <label className="grid gap-2 text-[11px] font-semibold text-secondary">
            <span>Color</span>
            <input className="h-[39px] w-[54px] rounded-md border border-border bg-white p-1" type="color" value={color} onChange={(event) => setColor(event.target.value)} />
          </label>
          {error && <ErrorAlert message={error} className="rounded-md border border-danger/25 bg-danger/5 px-3 py-[11px] text-[12px] leading-[1.5] text-danger" />}
          <div className="mt-1 flex justify-end gap-[9px]">
            <button className="flex h-[42px] w-auto items-center justify-center rounded-md border border-border bg-surface px-4 text-[11px] font-semibold text-secondary hover:bg-background disabled:cursor-not-allowed disabled:opacity-50" type="button" onClick={onCancel} disabled={busy}>Cancel</button>
            <button className="flex h-[42px] min-w-[140px] w-auto items-center justify-center rounded-md bg-primary px-4 text-[11px] font-semibold text-surface hover:bg-primary-hover disabled:cursor-wait disabled:opacity-70" type="submit" disabled={busy}>
              <span>{busy ? "Saving…" : "Create category"}</span>
            </button>
          </div>
        </form>
      </section>
    </div>
  );
}
