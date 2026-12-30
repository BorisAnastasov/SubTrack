import { Link } from "react-router-dom";
import { Brand } from "../components/Brand.jsx";
import { ThemeToggle } from "../components/ThemeToggle.jsx";

export function StatusPage({ code, title, message, theme, onToggleTheme }) {
  return (
    <main className="relative flex min-h-screen flex-col bg-background px-[clamp(22px,6vw,88px)] py-7 max-[620px]:px-4 max-[620px]:py-5">
      <header className="flex items-center justify-between">
        <Brand compact />
        {onToggleTheme && <ThemeToggle theme={theme} onToggle={onToggleTheme} />}
      </header>

      <section className="m-auto flex w-full max-w-[520px] flex-col items-center py-16 text-center">
        <div className="mb-6 inline-flex h-20 w-20 items-center justify-center rounded-full border border-border bg-surface font-display text-[20px] font-bold tracking-[-1px] text-primary shadow-sm">
          {code}
        </div>
        <h1 className="m-0 font-display text-[clamp(32px,6vw,48px)] leading-tight tracking-[-2px] text-secondary">
          {title}
        </h1>
        <p className="mt-4 mb-0 max-w-[390px] text-[14px] leading-[1.7] text-muted">
          {message}
        </p>
        <Link
          className="mt-7 inline-flex h-11 items-center justify-center rounded-md bg-primary px-5 text-[13px] font-bold text-white no-underline transition hover:bg-primary-hover"
          to="/"
        >
          Back to SubTrack
        </Link>
      </section>

      <footer className="text-center text-[10px] text-muted">
        © {new Date().getFullYear()} SubTrack
      </footer>
    </main>
  );
}
