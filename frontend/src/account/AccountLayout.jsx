import { Outlet, useLocation } from "react-router-dom";
import { NavBar } from "../components/NavBar.jsx";
import { SiteFooter } from "../components/SiteFooter.jsx";

export function AccountLayout({ auth, onLogout, theme, onToggleTheme }) {
  const location = useLocation();

  return (
    <main className="flex min-h-screen flex-col bg-background px-[clamp(22px,6vw,88px)] pt-7 pb-2 max-[620px]:px-4 max-[620px]:pt-5 max-[620px]:pb-2">
      <NavBar auth={auth} onLogout={onLogout} theme={theme} onToggleTheme={onToggleTheme} />
      <div className="flex-1">
        <div className="account-page-transition" key={location.pathname}>
          <Outlet />
        </div>
      </div>
      <SiteFooter email={auth.email} />
    </main>
  );
}
