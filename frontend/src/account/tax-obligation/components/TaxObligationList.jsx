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
        <article className={`flex items-center gap-[14px] rounded-lg border border-border p-[15px] ${obligation.isPaid ? "bg-background" : "bg-white"} max-[900px]:flex-wrap max-[620px]:gap-2.5 max-[620px]:p-3`} key={obligation.id}>
          <span className="grid h-[37px] w-[37px] flex-none place-items-center rounded-[9px] bg-primary-tint font-bold text-primary-hover">{obligation.title?.slice(0, 1).toUpperCase()}</span>
          <div className="min-w-0 flex-1 max-[900px]:min-w-[calc(100%-65px)]">
            <div className="flex items-center gap-[9px]">
              <h3 className="m-0 overflow-hidden text-ellipsis whitespace-nowrap text-[13px]">{obligation.title}</h3>
              <span className={`rounded-full px-[7px] py-1 text-[9px] font-semibold capitalize ${obligation.isPaid ? "bg-emerald-50 text-emerald-700" : "bg-yellow-50 text-yellow-700"}`}>
                {obligation.isPaid ? "Paid" : "Unpaid"}
              </span>
            </div>
            <p className="mt-[5px] mb-0 text-[10px] text-muted">Due {formatDate(obligation.dueDate)}</p>
            <small className="mt-[5px] block text-[10px] text-muted">Reminder {obligation.reminderDaysBefore ?? 0} days before</small>
          </div>
          <div className="grid min-w-[105px] gap-1 text-right max-[900px]:ml-[50px] max-[900px]:text-left max-[620px]:ml-[47px]">
            <strong className="text-[12px]">{formatAmount(obligation.amount, currency)}</strong>
            <small className="text-[9px] text-muted">amount</small>
          </div>
          <div className="flex max-w-[190px] flex-wrap items-center justify-end gap-[9px] max-[900px]:ml-auto max-[620px]:ml-0 max-[620px]:max-w-none max-[620px]:justify-start">
            <button className="border-0 bg-transparent px-0 py-[5px] text-[10px] font-semibold text-primary-hover hover:underline" type="button" onClick={() => onEdit(obligation)}>Edit</button>
            <button className="border-0 bg-transparent px-0 py-[5px] text-[10px] font-semibold text-primary-hover hover:underline" type="button" onClick={() => onTogglePaid(obligation)}>
              {obligation.isPaid ? "Mark unpaid" : "Mark paid"}
            </button>
            <button className="border-0 bg-transparent px-0 py-[5px] text-[10px] font-semibold text-danger hover:underline" type="button" onClick={() => onDelete(obligation)}>Delete</button>
          </div>
        </article>
      ))}
    </div>
  );
}
