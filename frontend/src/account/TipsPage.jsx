import { useEffect, useState } from "react";
import { apiRequest } from "../api.js";
import { ErrorAlert } from "../components/ErrorAlert.jsx";

function TaxIllustration() {
  return (
    <svg aria-hidden="true" viewBox="0 0 360 250" fill="none" className="h-full w-full">
      <path d="M56 207h248" stroke="currentColor" strokeOpacity=".12" strokeWidth="2" />
      <rect x="83" y="58" width="147" height="153" rx="14" fill="var(--color-surface)" stroke="var(--color-border)" strokeWidth="2" />
      <path d="M111 94h91M111 119h65M111 144h81" stroke="var(--color-border)" strokeWidth="7" strokeLinecap="round" />
      <rect x="165" y="139" width="117" height="72" rx="13" fill="var(--color-primary-tint)" stroke="var(--color-primary)" strokeWidth="2" />
      <path d="M184 177h21l10-17 13 27 10-16h23" stroke="var(--color-primary)" strokeWidth="4" strokeLinecap="round" strokeLinejoin="round" />
      <circle cx="252" cy="68" r="30" fill="var(--color-primary)" fillOpacity=".14" />
      <path d="M252 50v36M241 59h15a8 8 0 0 1 0 16h-15" stroke="var(--color-primary)" strokeWidth="3" strokeLinecap="round" />
      <circle cx="92" cy="52" r="8" fill="#f59e0b" fillOpacity=".7" />
      <path d="m285 116 5 5 11-12" stroke="var(--color-primary)" strokeWidth="3" strokeLinecap="round" strokeLinejoin="round" />
    </svg>
  );
}

function TopicIllustration({ type }) {
  if (type === "calendar") {
    return (
      <svg aria-hidden="true" viewBox="0 0 96 76" fill="none" className="h-[76px] w-24">
        <rect x="17" y="13" width="62" height="52" rx="9" fill="var(--color-surface)" stroke="var(--color-border)" strokeWidth="2" />
        <path d="M17 29h62M31 8v11M65 8v11" stroke="var(--color-primary)" strokeWidth="3" strokeLinecap="round" />
        <path d="M31 41h7M47 41h7M63 41h2M31 53h7M47 53h7" stroke="var(--color-border)" strokeWidth="5" strokeLinecap="round" />
        <circle cx="66" cy="53" r="8" fill="var(--color-primary-tint)" stroke="var(--color-primary)" strokeWidth="2" />
        <path d="m63 53 2 2 4-5" stroke="var(--color-primary)" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" />
      </svg>
    );
  }

  if (type === "records") {
    return (
      <svg aria-hidden="true" viewBox="0 0 96 76" fill="none" className="h-[76px] w-24">
        <rect x="24" y="12" width="48" height="55" rx="8" fill="var(--color-surface)" stroke="var(--color-border)" strokeWidth="2" />
        <path d="M36 28h24M36 39h24M36 50h13" stroke="var(--color-border)" strokeWidth="4" strokeLinecap="round" />
        <circle cx="65" cy="55" r="13" fill="var(--color-primary-tint)" stroke="var(--color-primary)" strokeWidth="2" />
        <path d="m60 55 4 4 7-8" stroke="var(--color-primary)" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round" />
        <path d="M17 20v38" stroke="var(--color-primary)" strokeOpacity=".5" strokeWidth="3" strokeLinecap="round" />
      </svg>
    );
  }

  return (
    <svg aria-hidden="true" viewBox="0 0 96 76" fill="none" className="h-[76px] w-24">
      <rect x="14" y="46" width="68" height="16" rx="8" fill="var(--color-primary-tint)" />
      <path d="M26 48V35a8 8 0 0 1 8-8h28a8 8 0 0 1 8 8v13" stroke="var(--color-primary)" strokeWidth="3" />
      <path d="M35 44V21a13 13 0 0 1 26 0v23" stroke="var(--color-border)" strokeWidth="3" />
      <circle cx="48" cy="20" r="5" fill="#f59e0b" />
      <path d="M34 54h28" stroke="var(--color-primary)" strokeWidth="3" strokeLinecap="round" />
    </svg>
  );
}

export function TipsPage({ auth }) {
  const [topics, setTopics] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;
    apiRequest("/tips", auth.accessToken)
      .then((result) => { if (active) setTopics(result); })
      .catch((requestError) => {
        if (active) setError(requestError.message || "Could not load tips.");
      })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [auth.accessToken]);

  return (
    <section className="mx-auto w-full max-w-[1100px] py-8 max-[620px]:py-5">
      {error && <ErrorAlert message={error} className="mb-[15px] rounded-md border border-danger/25 bg-danger/5 px-3 py-[11px] text-[12px] leading-[1.5] text-danger" />}
      <div className="grid items-center gap-8 overflow-hidden rounded-2xl border border-border bg-surface px-8 py-8 md:grid-cols-[1.1fr_.9fr] md:px-10">
        <div className="max-w-[510px]">
          <span className="inline-flex rounded-full bg-primary-tint px-3 py-1 text-[10px] font-bold tracking-[1px] text-primary-hover">
            HELPFUL REMINDERS
          </span>
          <h1 className="mt-4 font-display text-[clamp(28px,4vw,40px)] font-bold leading-[1.12] tracking-[-1.2px] text-secondary">
            A little more clarity, one step at a time.
          </h1>
          <p className="mt-4 max-w-[450px] text-[14px] leading-6 text-muted">
            Simple reminders to help you stay organized and keep important things on track.
          </p>
        </div>
        <div className="mx-auto h-[205px] w-full max-w-[340px] text-primary">
          <TaxIllustration />
        </div>
      </div>

      <div className="mt-9">
        <div className="mb-5">
          <p className="text-[10px] font-bold tracking-[1.2px] text-primary-hover">SMALL HABITS, LESS STRESS</p>
          <h2 className="mt-1 font-display text-[22px] font-bold tracking-[-.4px] text-secondary">A few helpful things to keep in mind</h2>
        </div>
        <div className="grid gap-4 md:grid-cols-3">
          {loading ? <p className="m-0 py-5 text-[12px] text-muted">Loading tips…</p> : topics.map((topic) => (
            <article key={topic.id} className="rounded-xl border border-border bg-surface p-5">
              <div className="mb-4 flex h-[82px] items-center justify-center rounded-lg bg-background">
                <TopicIllustration type={topic.illustration} />
              </div>
              <p className="text-[9px] font-bold tracking-[1px] text-primary-hover">{topic.eyebrow}</p>
              <h3 className="mt-2 font-display text-[16px] font-bold text-secondary">{topic.title}</h3>
              <p className="mt-2 text-[12px] leading-[1.7] text-muted">{topic.text}</p>
            </article>
          ))}
          {!loading && !error && !topics.length && <p className="m-0 py-5 text-[12px] text-muted">No tips are available right now.</p>}
        </div>
      </div>

    </section>
  );
}
