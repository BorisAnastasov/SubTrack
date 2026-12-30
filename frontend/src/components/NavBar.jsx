import { useLayoutEffect, useRef } from "react";
import { NavLink, useLocation } from "react-router-dom";
import { Brand } from "./Brand.jsx";
import { ThemeToggle } from "./ThemeToggle.jsx";

const links = [
  { to: "/", label: "Overview", end: true },
  { to: "/subscriptions", label: "Subscriptions" },
  { to: "/taxes", label: "Tax obligations" },
  { to: "/tax-guide", label: "Tips" },
];

export function NavBar({ auth, theme, onToggleTheme }) {
  const location = useLocation();
  const isAdmin = auth?.roles?.includes("ROLE_ADMIN") ?? false;
  const navRef = useRef(null);
  const indicatorRef = useRef(null);

  useLayoutEffect(() => {
    const nav = navRef.current;
    const indicator = indicatorRef.current;
    if (!nav || !indicator) return;

    const positionIndicator = () => {
      const activeLink = nav.querySelector('[aria-current="page"]');
      if (!activeLink) {
        indicator.style.width = "0px";
        return;
      }
      const navBounds = nav.getBoundingClientRect();
      const labelBounds = activeLink.firstElementChild.getBoundingClientRect();
      indicator.style.width = `${labelBounds.width}px`;
      indicator.style.transform = `translate3d(${labelBounds.left - navBounds.left}px, 0, 0)`;
    };

    positionIndicator();
    const observer = new ResizeObserver(positionIndicator);
    observer.observe(nav);
    nav.querySelectorAll("a").forEach((link) => observer.observe(link));
    return () => observer.disconnect();
  }, [location.pathname]);

  return (
    <header className="flex items-center justify-between border-b border-border pb-[27px] max-[620px]:flex-wrap max-[620px]:gap-3 max-[620px]:pb-[18px]">
      <Brand compact />
      <nav ref={navRef} className="relative mx-auto flex items-center gap-[18px] max-[620px]:order-3 max-[620px]:w-full max-[620px]:justify-between" aria-label="Main navigation">
        {(isAdmin ? [{ to: "/admin/users", label: "Users" }] : links).map(({ to, label, end }) => (
          <NavLink
            key={to}
            className={({ isActive }) => `relative z-[1] inline-flex px-0.5 py-[7px] text-[12px] font-semibold no-underline ${isActive ? "text-primary-hover" : "text-muted"}`}
            to={to}
            end={end}
          >
            <span>{label}</span>
          </NavLink>
        ))}
        <span ref={indicatorRef} className="pointer-events-none absolute bottom-0 left-0 h-0.5 w-0 rounded-full bg-gradient-to-r from-primary/40 via-primary to-primary/40 will-change-[width,transform] transition-[width,transform] duration-300 ease-in-out motion-reduce:transition-none" aria-hidden="true" />
      </nav>
      <div className="flex items-center gap-5 max-[620px]:gap-2.5">
        <NavLink
          aria-label="Settings"
          title="Settings"
          className={({ isActive }) => `inline-flex items-center justify-center p-1 ${isActive ? "text-primary-hover" : "text-muted hover:text-primary-hover"}`}
          to="/settings"
        >
          <svg aria-hidden="true" className="h-[18px] w-[18px]" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round">
            <path d="M12.22 2h-.44a2 2 0 0 0-2 1.72l-.08.57a2 2 0 0 1-1 1.39l-.54.31a2 2 0 0 1-1.72.08l-.52-.22a2 2 0 0 0-2.45.84l-.22.38a2 2 0 0 0 .45 2.55l.44.36a2 2 0 0 1 .61 1.73v.62a2 2 0 0 1-.61 1.73l-.44.36a2 2 0 0 0-.45 2.55l.22.38a2 2 0 0 0 2.45.84l.52-.22a2 2 0 0 1 1.72.08l.54.31a2 2 0 0 1 1 1.39l.08.57a2 2 0 0 0 2 1.72h.44a2 2 0 0 0 2-1.72l.08-.57a2 2 0 0 1 1-1.39l.54-.31a2 2 0 0 1 1.72-.08l.52.22a2 2 0 0 0 2.45-.84l.22-.38a2 2 0 0 0-.45-2.55l-.44-.36a2 2 0 0 1-.61-1.73v-.62a2 2 0 0 1 .61-1.73l.44-.36a2 2 0 0 0 .45-2.55l-.22-.38a2 2 0 0 0-2.45-.84l-.52.22a2 2 0 0 1-1.72-.08l-.54-.31a2 2 0 0 1-1-1.39l-.08-.57A2 2 0 0 0 12.22 2Z" />
            <circle cx="12" cy="12" r="3" />
          </svg>
        </NavLink>
        <ThemeToggle theme={theme} onToggle={onToggleTheme} />
      </div>
    </header>
  );
}
