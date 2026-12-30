import { useEffect, useState } from "react";
import { AUTH_STORAGE_KEY, authRequest, readStoredAuth } from "../api.js";
import { ErrorAlert, TimedMessage } from "../components/ErrorAlert.jsx";

export function AdminSettingsPage({ auth, onLogout }) {
  const [nightThemeEnabled, setNightThemeEnabled] = useState(auth.nightThemeEnabled === true);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [saved, setSaved] = useState(false);

  useEffect(() => {
    let active = true;
    authRequest("/api/settings", auth.accessToken)
      .then((settings) => {
        if (active) setNightThemeEnabled(settings.nightThemeEnabled);
      })
      .catch((requestError) => {
        if (active) setError(requestError.message || "Could not load settings.");
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [auth.accessToken]);

  async function saveTheme(event) {
    event.preventDefault();
    setSaving(true);
    setError("");
    setSaved(false);
    try {
      await authRequest("/api/settings/preferred-theme", auth.accessToken, {
        method: "PUT",
        body: JSON.stringify({ nightThemeEnabled }),
      });
      const storedAuth = readStoredAuth() || auth;
      const nextAuth = { ...storedAuth, nightThemeEnabled };
      sessionStorage.setItem(AUTH_STORAGE_KEY, JSON.stringify(nextAuth));
      window.dispatchEvent(new CustomEvent("subtrack-auth-refreshed", { detail: nextAuth }));
      document.documentElement.dataset.theme = nightThemeEnabled ? "dark" : "light";
      localStorage.setItem("subtrack-theme", nightThemeEnabled ? "dark" : "light");
      setSaved(true);
    } catch (requestError) {
      setError(requestError.message || "Could not save your preferred theme.");
    } finally {
      setSaving(false);
    }
  }

  return (
    <section className="mx-auto w-full max-w-[760px] py-8 max-[620px]:py-5">
      <h1 className="m-0 text-[24px] font-semibold text-foreground">Settings</h1>
      <p className="mt-2 text-[13px] text-muted">Manage your admin preferences.</p>

      {loading ? (
        <div className="mt-6 text-[13px] text-muted">Loading settings...</div>
      ) : (
        <form className="mt-6 space-y-4" onSubmit={saveTheme}>
          <label className="flex cursor-pointer items-center justify-between rounded-xl border border-border bg-surface p-5">
            <span>
              <span className="block text-[12px] font-semibold text-foreground">Dark theme</span>
              <span className="mt-1 block text-[12px] text-muted">Use the dark color theme across SubTrack.</span>
            </span>
            <input
              className="peer sr-only"
              type="checkbox"
              role="switch"
              checked={nightThemeEnabled}
              onChange={(event) => setNightThemeEnabled(event.target.checked)}
            />
            <span aria-hidden="true" className={`relative h-6 w-11 shrink-0 rounded-full transition-colors peer-focus-visible:outline-2 peer-focus-visible:outline-offset-2 peer-focus-visible:outline-primary ${nightThemeEnabled ? "bg-primary" : "bg-border"}`}>
              <span className={`absolute top-0.5 left-0.5 h-5 w-5 rounded-full bg-white shadow transition-transform ${nightThemeEnabled ? "translate-x-5" : ""}`} />
            </span>
          </label>

          {error && <ErrorAlert message={error} className="text-[12px] text-danger" />}
          {saved && <TimedMessage message="Settings saved." className="text-[12px] text-primary-hover" />}

          <button
            className="h-[40px] rounded-md border-0 bg-primary px-5 text-[12px] font-semibold text-white disabled:opacity-60"
            type="submit"
            disabled={saving}
          >
            {saving ? "Saving..." : "Save settings"}
          </button>
        </form>
      )}

      {!loading && (
        <div className="mt-6 flex items-center justify-between rounded-xl border border-border bg-surface p-5">
          <span>
            <span className="block text-[12px] font-semibold text-foreground">Sign out</span>
            <span className="mt-1 block text-[12px] text-muted">Sign out of your SubTrack admin account on this device.</span>
          </span>
          <button
            className="rounded-md border border-border bg-surface px-4 py-2 text-[12px] font-semibold text-primary-hover transition hover:bg-background"
            type="button"
            onClick={onLogout}
          >
            Sign out
          </button>
        </div>
      )}
    </section>
  );
}
