import { useState } from "react";
import { ErrorAlert } from "../../components/ErrorAlert.jsx";

export function TaxObligationForm({ initialObligation, onSubmit, onCancel, saving = false, error = "" }) {
  const [form, setForm] = useState(() => initialObligation ? {
    title: initialObligation.title,
    amount: initialObligation.amount,
    dueDate: initialObligation.dueDate,
    reminderDaysBefore: initialObligation.reminderDaysBefore ?? 14,
    isPaid: Boolean(initialObligation.isPaid),
  } : {
    title: "",
    amount: "",
    dueDate: "",
    reminderDaysBefore: 14,
    isPaid: false,
  });

  function update(event) {
    const { name, value, type, checked } = event.target;
    setForm((current) => ({ ...current, [name]: type === "checkbox" ? checked : value }));
  }

  function handleSubmit(event) {
    event.preventDefault();
    onSubmit({
      ...form,
      title: form.title.trim(),
      amount: Number(form.amount),
      reminderDaysBefore: Number(form.reminderDaysBefore),
    });
  }

  return (
    <div className="fixed inset-0 z-10 grid overflow-auto bg-overlay/55 p-5 [place-items:center]" role="presentation" onMouseDown={(event) => {
      if (event.target === event.currentTarget) onCancel();
    }}>
      <section className="max-h-[calc(100vh-40px)] w-full max-w-[560px] overflow-y-auto rounded-[10px] bg-white p-[25px] shadow-[0_20px_70px_rgba(15,23,42,0.22)] max-[620px]:p-5" role="dialog" aria-modal="true" aria-labelledby="tax-form-title">
        <div className="mb-5 flex items-start justify-between">
          <div>
            <span className="text-[9px] font-bold tracking-[1.7px] text-muted">PAYMENT DEADLINE</span>
            <h2 id="tax-form-title" className="mt-2 font-display text-[22px] tracking-[-0.8px]">{initialObligation ? "Edit obligation" : "Add an obligation"}</h2>
          </div>
          <button className="border-0 bg-transparent px-[3px] text-[25px] leading-none text-muted" type="button" aria-label="Close form" onClick={onCancel}>×</button>
        </div>
        <form className="grid gap-[14px]" onSubmit={handleSubmit}>
          {error && <ErrorAlert message={error} className="rounded-md border border-danger/25 bg-danger/5 px-3 py-[11px] text-[12px] leading-[1.5] text-danger" />}
          <label className="grid gap-2 text-[11px] font-semibold text-secondary">
            <span>Title</span>
            <input className="h-[41px] w-full rounded-md border border-border bg-white px-[11px] text-[12px] font-normal text-secondary outline-none focus:border-primary focus:ring-[3px] focus:ring-primary/10" name="title" value={form.title} onChange={update} maxLength={100} required />
          </label>
          <div className="grid grid-cols-2 gap-3 max-[620px]:grid-cols-1 max-[620px]:gap-[14px]">
            <label className="grid gap-2 text-[11px] font-semibold text-secondary">
              <span>Amount</span>
              <input className="h-[41px] w-full rounded-md border border-border bg-white px-[11px] text-[12px] font-normal text-secondary outline-none focus:border-primary focus:ring-[3px] focus:ring-primary/10" name="amount" type="number" min="0.01" step="0.01" value={form.amount} onChange={update} required />
            </label>
            <label className="grid gap-2 text-[11px] font-semibold text-secondary">
              <span>Due date</span>
              <input className="h-[41px] w-full rounded-md border border-border bg-white px-[11px] text-[12px] font-normal text-secondary outline-none focus:border-primary focus:ring-[3px] focus:ring-primary/10" name="dueDate" type="date" value={form.dueDate} onChange={update} required />
            </label>
          </div>
          <label className="grid gap-2 text-[11px] font-semibold text-secondary">
            <span>Reminder (days before)</span>
            <input className="h-[41px] w-full rounded-md border border-border bg-white px-[11px] text-[12px] font-normal text-secondary outline-none focus:border-primary focus:ring-[3px] focus:ring-primary/10" name="reminderDaysBefore" type="number" min="0" max="365" value={form.reminderDaysBefore} onChange={update} />
          </label>
          <label className="flex items-center gap-2 text-[11px] font-semibold text-secondary">
            <input className="h-4 w-4 accent-primary" name="isPaid" type="checkbox" checked={form.isPaid} onChange={update} />
            <span>Already paid</span>
          </label>
          <div className="mt-1 flex justify-end gap-[9px]">
            <button className="flex h-[42px] w-auto items-center justify-center rounded-md border border-border bg-surface px-4 text-[11px] font-semibold text-secondary hover:bg-background disabled:cursor-not-allowed disabled:opacity-60" type="button" onClick={onCancel} disabled={saving}>Cancel</button>
            <button className="flex h-[42px] min-w-[140px] w-auto items-center justify-center rounded-md bg-primary px-4 text-[11px] font-semibold text-surface hover:bg-primary-hover disabled:cursor-not-allowed disabled:opacity-60" type="submit" disabled={saving}><span>{saving ? "Saving…" : initialObligation ? "Save changes" : "Add obligation"}</span></button>
          </div>
        </form>
      </section>
    </div>
  );
}
