import { Brand } from "../components/Brand.jsx";
import { ThemeToggle } from "../components/ThemeToggle.jsx";

export function AuthLayout({ children, mode, theme, onToggleTheme }) {
  return (
    <main className="grid min-h-screen grid-cols-[minmax(390px,0.94fr)_1.06fr] gap-[18px] p-[18px] max-[850px]:grid-cols-[minmax(285px,0.8fr)_1.2fr] max-[850px]:gap-3 max-[850px]:p-3 max-[620px]:block max-[620px]:p-0">
      <section className="relative flex min-h-[calc(100vh-36px)] flex-col overflow-hidden rounded-xl bg-brand-panel px-10 pt-[34px] pb-[26px] text-surface after:pointer-events-none after:absolute after:right-[-130px] after:bottom-[-214px] after:h-[530px] after:w-[530px] after:rounded-full after:border after:border-white/10 after:shadow-[0_0_0_38px_rgba(255,255,255,0.025),0_0_0_78px_rgba(255,255,255,0.02)] after:content-[''] max-[850px]:min-h-[calc(100vh-24px)] max-[850px]:px-[25px] max-[850px]:pt-7 max-[850px]:pb-[22px] max-[620px]:hidden" aria-label="About SubTrack">
        <Brand />
        <div className="relative z-[1] mb-[45px] mt-auto max-w-[490px]">
          <span className="flex items-center gap-[9px] text-[10px] font-bold tracking-[1.5px] text-white/70"><span className="h-[7px] w-[7px] rounded-full bg-primary shadow-[0_0_0_4px_rgba(16,185,129,0.14)]" /> YOUR MONEY, IN RHYTHM</span>
          <h1 className="my-6 mb-[14px] font-display text-[clamp(42px,5vw,65px)] font-medium leading-[1.08] tracking-[-3.4px] max-[850px]:text-[clamp(38px,6vw,52px)]">Small charges.<br />A clearer picture.</h1>
          <p className="m-0 max-w-[365px] text-[14px] leading-[1.8] text-white/70">Bring every recurring payment into view and make room for what matters.</p>
        </div>
        <div className="relative z-[1] mb-[51px] mr-1 ml-0 w-full max-w-[410px] self-end rounded-[10px] border border-white/15 bg-white/[0.075] px-[21px] pt-5 pb-4 shadow-[0_15px_40px_rgba(15,23,42,0.12)] backdrop-blur-lg max-[850px]:p-4" aria-hidden="true">
          <div className="flex justify-between">
            <span className="text-[8px] font-bold tracking-[1.5px] text-white/65">MONTHLY OVERVIEW</span>
            <span className="text-[8px] font-bold tracking-[0.8px] text-white/75">THIS MONTH <span className="pl-1 text-[12px] text-primary">⌄</span></span>
          </div>
          <div className="mt-[21px] font-display text-[35px] font-semibold tracking-[-1.6px]">$128<span className="text-[23px] text-primary">.50</span></div>
          <div className="mt-0.5 text-[10px] text-white/60">across 6 subscriptions</div>
          <div className="mt-5 flex h-[65px] items-end gap-2 border-b border-white/15">
            {[35, 54, 42, 74, 52, 88, 63, 48, 69, 100, 72, 84].map((height, index) => (
              <span
                key={index}
                className={`min-w-1 flex-1 rounded-t-[3px] ${index === 9 ? "bg-primary" : "bg-primary/30"}`}
                style={{ height: `${height}%` }}
              />
            ))}
          </div>
          <div className="mt-[9px] flex justify-between text-[7px] font-semibold tracking-[0.7px] text-white/45"><span>JUN</span><span>JUL</span><span>AUG</span><span>SEP</span><span>OCT</span><span>NOV</span></div>
        </div>
        <div className="relative z-[1] flex justify-between text-[10px] text-white/50"><span>Less guesswork, more control.</span><span className="tracking-[1px]">01 — 03</span></div>
      </section>

      <section className="relative flex min-h-[calc(100vh-36px)] items-center justify-center rounded-xl bg-surface p-12 max-[850px]:min-h-[calc(100vh-24px)] max-[850px]:px-[25px] max-[850px]:py-9 max-[620px]:min-h-screen max-[620px]:items-start max-[620px]:rounded-none max-[620px]:px-6 max-[620px]:pt-5 max-[620px]:pb-[30px]">
        <div className="absolute top-6 right-6 z-[2]">
          <ThemeToggle theme={theme} onToggle={onToggleTheme} />
        </div>
        <div className="absolute top-6 left-6 hidden max-[620px]:block"><Brand compact /></div>
        <div className="mt-[-6px] w-full max-w-[390px] max-[620px]:my-auto max-[620px]:mt-auto max-[620px]:mb-auto max-[620px]:pt-[45px]">
          {children}
          <p className="mt-[47px] mb-0 text-center text-[10px] leading-[1.8] text-muted max-[620px]:mt-[35px]">Your account information stays private and secure.</p>
        </div>
        <div className="absolute right-[33px] bottom-[25px] text-[10px] text-muted max-[620px]:hidden">{mode === "register" ? "A better view starts here." : "Welcome back to a clearer view."}</div>
      </section>
    </main>
  );
}
