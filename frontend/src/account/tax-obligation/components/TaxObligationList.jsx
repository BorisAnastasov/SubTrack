import { formatDate } from "../../../utils/date.js";

function formatAmount(amount, currency) {
  try {
    return new Intl.NumberFormat(undefined, { style: "currency", currency }).format(Number(amount));
  } catch {
    return `${Number(amount).toFixed(2)} ${currency}`;
  }
}

export function TaxObligationList({ obligations = [], currency = "EUR", onEdit, onTogglePaid, onDelete }) {
  if (!obligations.length) {
    return (
      <p className="m-0 py-[17px] pb-1 text-[12px] text-muted">No tax obligations match those filters.</p>
    );
  }

  return (
    <div className="grid gap-[9px]">
      {obligations.map((obligation) => (
        <article className={`grid grid-cols-[37px_minmax(0,1fr)_120px_225px] items-center gap-[14px] rounded-lg border border-border p-[15px] ${obligation.isPaid ? "bg-background" : "bg-white"} max-[900px]:grid-cols-[37px_minmax(0,1fr)_120px] max-[900px]:gap-2.5 max-[620px]:grid-cols-[32px_minmax(0,1fr)_105px] max-[620px]:p-3`} key={obligation.id}>
          <span className="grid h-[37px] w-[37px] flex-none place-items-center rounded-[9px] bg-primary-tint font-bold text-primary-hover">{obligation.title?.slice(0, 1).toUpperCase()}</span>
          <div className="min-w-0">
            <div className="flex items-center gap-[9px]">
              <h3 className="m-0 overflow-hidden text-ellipsis whitespace-nowrap text-[13px]">{obligation.title}</h3>
              <span className={`rounded-full px-[7px] py-1 text-[9px] font-semibold capitalize ${obligation.isPaid ? "bg-emerald-50 text-emerald-700" : "bg-yellow-50 text-yellow-700"}`}>
                {obligation.isPaid ? "Paid" : "Unpaid"}
              </span>
            </div>
            <p className="mt-[5px] mb-0 text-[10px] text-muted">Due {formatDate(obligation.dueDate)}</p>
            <small className="mt-[5px] block text-[10px] text-muted">Reminder {obligation.reminderDaysBefore ?? 0} days before</small>
          </div>
          <div className="grid min-w-0 justify-items-center gap-1 text-center">
            <strong className="text-[12px]">{formatAmount(obligation.amount, currency)}</strong>
            <small className="text-[9px] text-muted">amount</small>
          </div>
          <div className="flex flex-nowrap items-center justify-end gap-[7px] max-[900px]:col-start-1 max-[900px]:col-end-4 max-[900px]:justify-start">
            <button className="crud-action-button crud-action-primary shrink-0" type="button" onClick={() => onEdit(obligation)}>Edit</button>
            <button className={`crud-action-button shrink-0 ${obligation.isPaid ? "crud-action-neutral" : "crud-action-success"}`} type="button" onClick={() => onTogglePaid(obligation)}>
              {!obligation.isPaid && <svg aria-hidden="true" className="h-3 w-3" viewBox="0 0 16 16" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round"><path d="m3 8 3.2 3.2L13 4.5" /></svg>}
              {obligation.isPaid ? "Mark unpaid" : "Mark paid"}
            </button>
            <button className="crud-action-button crud-action-danger shrink-0" type="button" onClick={() => onDelete(obligation)}>Delete</button>
          </div>
        </article>
      ))}
    </div>
  );
}
