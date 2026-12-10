import { useLayoutEffect, useRef } from "react";
import { NavLink, useLocation } from "react-router-dom";
import { Brand } from "./Brand.jsx";
import { ThemeToggle } from "./ThemeToggle.jsx";

const links = [
  { to: "/account", label: "Overview", end: true },
  { to: "/account/subscriptions", label: "Subscriptions" },
  { to: "/account/taxes", label: "Tax obligations" },
];

export function NavBar({ auth, onLogout, theme, onToggleTheme }) {
  const location = useLocation();
  const navRef = useRef(null);
  const indicatorRef = useRef(null);

  useLayoutEffect(() => {
    const nav = navRef.current;
    const indicator = indicatorRef.current;
    if (!nav || !indicator) return;

    const positionIndicator = () => {
      const activeLink = nav.querySelector('[aria-current="page"]');
      if (!activeLink) return;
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
      <nav ref={navRef} className="relative mx-auto flex items-center gap-[18px] max-[620px]:order-3 max-[620px]:w-full max-[620px]:justify-between" aria-label="Account navigation">
        {links.map(({ to, label, end }) => (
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
        <span className="m-0 max-w-[140px] overflow-hidden text-ellipsis whitespace-nowrap text-[12px] text-muted">{auth.email}</span>
        <ThemeToggle theme={theme} onToggle={onToggleTheme} />
        <button className="border-0 bg-transparent px-0 py-[5px] text-[12px] font-semibold text-primary-hover hover:underline" type="button" onClick={onLogout}>Sign out</button>
      </div>
    </header>
  );
}
