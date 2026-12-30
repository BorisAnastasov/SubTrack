import { useEffect, useState } from "react";
import { Navigate, Route, Routes, useLocation, useNavigate } from "react-router-dom";
import { ApiUnavailableError, AUTH_STORAGE_KEY, authRequest, logoutAuth, readStoredAuth, restoreAuth } from "./api.js";
import { ErrorAlert } from "./components/ErrorAlert.jsx";
import { AuthForm } from "./auth/AuthForm.jsx";
import { ForgotPasswordPage } from "./auth/ForgotPasswordPage.jsx";
import { ResetPasswordPage } from "./auth/ResetPasswordPage.jsx";
import { VerifyEmailPage } from "./auth/VerifyEmailPage.jsx";
import { AccountLayout } from "./account/AccountLayout.jsx";
import { OverviewPage } from "./account/OverviewPage.jsx";
import { SubscriptionsPage } from "./account/SubscriptionsPage.jsx";
import { TaxObligationsPage } from "./account/TaxObligationsPage.jsx";
import { TaxGuidePage } from "./account/TaxGuidePage.jsx";
import { SettingsPage } from "./account/SettingsPage.jsx";
import { AdminUsersPage } from "./admin/AdminUsersPage.jsx";
import { AdminSettingsPage } from "./admin/AdminSettingsPage.jsx";
import { NotFoundPage } from "./errors/NotFoundPage.jsx";
import { InternalServerErrorPage } from "./errors/InternalServerErrorPage.jsx";
import { ServiceUnavailablePage } from "./errors/ServiceUnavailablePage.jsx";
import { AccessDeniedPage } from "./errors/AccessDeniedPage.jsx";

export default function App() {
  const [auth, setAuth] = useState(readStoredAuth);
  const [isRestoringSession, setIsRestoringSession] = useState(() => !readStoredAuth());
  const [theme, setTheme] = useState(() => {
    const storedAuth = readStoredAuth();
    return typeof storedAuth?.nightThemeEnabled === "boolean"
      ? storedAuth.nightThemeEnabled ? "dark" : "light"
      : localStorage.getItem("subtrack-theme") === "dark" ? "dark" : "light";
  });
  const [themeError, setThemeError] = useState("");
  const navigate = useNavigate();
  const location = useLocation();
  const isAdmin = auth?.roles?.includes("ROLE_ADMIN") ?? false;

  useEffect(() => {
    if (!isRestoringSession) {
      return undefined;
    }

    let active = true;
    restoreAuth()
      .then((restoredAuth) => {
        if (active && restoredAuth) {
          setAuth(restoredAuth);
        }
      })
      .catch((error) => {
        if (active && !(error instanceof ApiUnavailableError)) {
          setThemeError(error.message || "Could not restore your session.");
        }
      })
      .finally(() => {
        if (active) {
          setIsRestoringSession(false);
        }
      });

    return () => {
      active = false;
    };
  }, [isRestoringSession]);

  useEffect(() => {
    if (typeof auth?.nightThemeEnabled === "boolean") {
      setTheme(auth.nightThemeEnabled ? "dark" : "light");
    }
  }, [auth?.id, auth?.nightThemeEnabled]);

  useEffect(() => {
    document.documentElement.dataset.theme = theme;
    document.querySelector('meta[name="theme-color"]')?.setAttribute("content", theme === "dark" ? "#111827" : "#F8FAFC");
    localStorage.setItem("subtrack-theme", theme);
  }, [theme]);

  async function toggleTheme() {
    const nextTheme = theme === "dark" ? "light" : "dark";
    setThemeError("");

    if (auth?.accessToken) {
      try {
        await authRequest("/api/settings/preferred-theme", auth.accessToken, {
          method: "PUT",
          body: JSON.stringify({ nightThemeEnabled: nextTheme === "dark" }),
        });
      } catch (requestError) {
        setThemeError(requestError.message || "Could not save your preferred theme.");
        return;
      }

      const storedAuth = readStoredAuth() || auth;
      const nextAuth = { ...storedAuth, nightThemeEnabled: nextTheme === "dark" };
      sessionStorage.setItem(AUTH_STORAGE_KEY, JSON.stringify(nextAuth));
      window.dispatchEvent(new CustomEvent("subtrack-auth-refreshed", { detail: nextAuth }));
    }

    document.documentElement.dataset.theme = nextTheme;
    localStorage.setItem("subtrack-theme", nextTheme);
    setTheme(nextTheme);
  }

  useEffect(() => {
    function handleAuthRefreshed(event) {
      setAuth(event.detail);
    }

    function handleSessionExpired() {
      setAuth(null);
      navigate("/login", {
        replace: true,
        state: { notice: "Your session expired. Please sign in again." },
      });
    }

    function handleApiError(event) {
      setThemeError("");
      navigate(event.detail === 503 ? "/503" : "/500", { replace: true });
    }

    function handleAccessDenied() {
      navigate("/403", { replace: true });
    }

    window.addEventListener("subtrack-auth-refreshed", handleAuthRefreshed);
    window.addEventListener("subtrack-session-expired", handleSessionExpired);
    window.addEventListener("subtrack-api-error", handleApiError);
    window.addEventListener("subtrack-access-denied", handleAccessDenied);
    return () => {
      window.removeEventListener("subtrack-auth-refreshed", handleAuthRefreshed);
      window.removeEventListener("subtrack-session-expired", handleSessionExpired);
      window.removeEventListener("subtrack-api-error", handleApiError);
      window.removeEventListener("subtrack-access-denied", handleAccessDenied);
    };
  }, [navigate]);

  function handleAuthenticated(nextAuth) {
    sessionStorage.setItem(AUTH_STORAGE_KEY, JSON.stringify(nextAuth));
    setAuth(nextAuth);
    navigate("/", { replace: true });
  }

  async function handleLogout() {
    let logoutNotice = "You’re signed out.";
    sessionStorage.removeItem(AUTH_STORAGE_KEY);
    try {
      await logoutAuth(auth.accessToken);
    } catch {
      logoutNotice = "Signed out here, but the server could not confirm token revocation.";
    } finally {
      sessionStorage.removeItem(AUTH_STORAGE_KEY);
      setAuth(null);
      navigate("/login", { replace: true, state: { notice: logoutNotice } });
    }
  }

  return (
    <>
      {themeError && <ErrorAlert message={themeError} className="fixed top-4 left-1/2 z-[100] w-[min(90vw,450px)] -translate-x-1/2 rounded-md border border-danger/25 bg-white px-4 py-3 text-[12px] text-danger shadow-lg" />}
      {isRestoringSession ? null : <Routes>
        <Route path="/login" element={auth ? <Navigate to="/" replace /> : <AuthForm mode="login" onAuthenticated={handleAuthenticated} notice={location.state?.notice} theme={theme} onToggleTheme={toggleTheme} />} />
        <Route path="/register" element={auth ? <Navigate to="/" replace /> : <AuthForm mode="register" onAuthenticated={handleAuthenticated} theme={theme} onToggleTheme={toggleTheme} />} />
        <Route path="/forgot-password" element={auth ? <Navigate to="/" replace /> : <ForgotPasswordPage theme={theme} onToggleTheme={toggleTheme} />} />
        <Route path="/reset-password" element={auth ? <Navigate to="/" replace /> : <ResetPasswordPage theme={theme} onToggleTheme={toggleTheme} />} />
        <Route path="/verify-email" element={<VerifyEmailPage theme={theme} onToggleTheme={toggleTheme} />} />
        <Route
          path="/"
          element={auth ? <AccountLayout auth={auth} theme={theme} onToggleTheme={toggleTheme} /> : <Navigate to="/login" replace />}
        >
          <Route index element={isAdmin ? <Navigate to="/admin/users" replace /> : <OverviewPage auth={auth} />} />
          <Route path="subscriptions" element={isAdmin ? <Navigate to="/admin/users" replace /> : <SubscriptionsPage auth={auth} />} />
          <Route path="taxes" element={isAdmin ? <Navigate to="/admin/users" replace /> : <TaxObligationsPage auth={auth} />} />
          <Route path="tax-guide" element={isAdmin ? <Navigate to="/admin/users" replace /> : <TaxGuidePage />} />
          <Route path="settings" element={isAdmin
            ? <AdminSettingsPage auth={auth} onLogout={handleLogout} />
            : <SettingsPage auth={auth} onLogout={handleLogout} />} />
          <Route
            path="admin/users"
            element={isAdmin
              ? <AdminUsersPage auth={auth} />
              : <Navigate to="/403" replace />}
          />
        </Route>
        <Route path="/404" element={<NotFoundPage theme={theme} onToggleTheme={toggleTheme} />} />
        <Route path="/403" element={<AccessDeniedPage theme={theme} onToggleTheme={toggleTheme} />} />
        <Route path="/503" element={<ServiceUnavailablePage theme={theme} onToggleTheme={toggleTheme} />} />
        <Route path="/500" element={<InternalServerErrorPage theme={theme} onToggleTheme={toggleTheme} />} />
        <Route path="*" element={<NotFoundPage theme={theme} onToggleTheme={toggleTheme} />} />
      </Routes>}
    </>
  );
}
