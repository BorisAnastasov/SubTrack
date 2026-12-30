import { useEffect, useState } from "react";
import { AUTH_STORAGE_KEY, authRequest, readStoredAuth } from "../api.js";
import { ErrorAlert, TimedMessage } from "../components/ErrorAlert.jsx";

const currencyNames = new Intl.DisplayNames(["en"], { type: "currency" });
const currencies = Intl.supportedValuesOf("currency")
  .map((code) => ({ code, name: currencyNames.of(code) }))
  .sort((left, right) => left.name.localeCompare(right.name) || left.code.localeCompare(right.code));

export function SettingsPage({ auth, onLogout }) {
  const [preferredCurrency, setPreferredCurrency] = useState(auth.preferredCurrency || "EUR");
  const [nightThemeEnabled, setNightThemeEnabled] = useState(auth.nightThemeEnabled === true);
  const [emailReminderEnabled, setEmailReminderEnabled] = useState(auth.emailReminderEnabled === true);
  const [reminderDaysBefore, setReminderDaysBefore] = useState(auth.reminderDaysBefore ?? 3);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [saved, setSaved] = useState(false);

  useEffect(() => {
    let active = true;
    authRequest("/api/settings", auth.accessToken)
      .then((settings) => {
        if (!active) return;
        setPreferredCurrency(settings.preferredCurrency);
        setNightThemeEnabled(settings.nightThemeEnabled);
        setEmailReminderEnabled(settings.emailReminderEnabled);
        setReminderDaysBefore(settings.reminderDaysBefore ?? auth.reminderDaysBefore ?? 3);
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

  useEffect(() => {
    if (typeof auth.nightThemeEnabled === "boolean") {
      setNightThemeEnabled(auth.nightThemeEnabled);
    }
  }, [auth.nightThemeEnabled]);

  useEffect(() => {
    if (typeof auth.reminderDaysBefore === "number") {
      setReminderDaysBefore(auth.reminderDaysBefore);
    }
  }, [auth.reminderDaysBefore]);

  async function saveSettings(event) {
    event.preventDefault();
    setSaving(true);
    setError("");
    setSaved(false);
    try {
      const settings = await authRequest("/api/settings", auth.accessToken, {
        method: "PUT",
        body: JSON.stringify({
          currency: preferredCurrency,
          nightThemeEnabled,
          emailReminderEnabled,
          reminderDaysBefore: Number(reminderDaysBefore),
        }),
      });
      setReminderDaysBefore(settings.reminderDaysBefore ?? reminderDaysBefore);
      const storedAuth = readStoredAuth() || auth;
      const nextAuth = {
        ...storedAuth,
        preferredCurrency: settings.preferredCurrency,
        nightThemeEnabled: settings.nightThemeEnabled,
        emailReminderEnabled: settings.emailReminderEnabled,
        reminderDaysBefore: settings.reminderDaysBefore,
      };
      sessionStorage.setItem(AUTH_STORAGE_KEY, JSON.stringify(nextAuth));
      window.dispatchEvent(new CustomEvent("subtrack-auth-refreshed", { detail: nextAuth }));
      document.documentElement.dataset.theme = settings.nightThemeEnabled ? "dark" : "light";
      setSaved(true);
    } catch (requestError) {
      setError(requestError.message || "Could not save settings.");
    } finally {
      setSaving(false);
    }
  }

  return (
    <section className="mx-auto w-full max-w-[760px] py-8 max-[620px]:py-5">
      <h1 className="m-0 text-[24px] font-semibold text-foreground">Settings</h1>
      <p className="mt-2 text-[13px] text-muted">Manage your preferences.</p>

      {loading ? (
        <div className="mt-6 text-[13px] text-muted">Loading settings...</div>
      ) : (
        <form className="mt-6 space-y-4" onSubmit={saveSettings}>
          <div className="rounded-xl border border-border bg-white p-5">
            <label className="block text-[12px] font-semibold text-foreground" htmlFor="preferred-currency">
              Preferred currency
            </label>
            <select
              id="preferred-currency"
              className="mt-2 h-[40px] w-full rounded-md border border-border bg-white px-3 text-[13px] outline-none focus:border-primary"
              value={preferredCurrency}
              onChange={(event) => setPreferredCurrency(event.target.value)}
            >
              {currencies.map(({ code, name }) => (
                <option key={code} value={code}>{name} ({code})</option>
              ))}
            </select>
          </div>

          <label className="flex cursor-pointer items-center justify-between rounded-xl border border-border bg-white p-5">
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

          <label className="flex cursor-pointer items-center justify-between rounded-xl border border-border bg-white p-5">
            <span>
              <span className="block text-[12px] font-semibold text-foreground">Renewal email reminders</span>
              <span className="mt-1 block text-[12px] text-muted">Receive a digest before active subscriptions renew.</span>
            </span>
            <input
              className="peer sr-only"
              type="checkbox"
              role="switch"
              checked={emailReminderEnabled}
              onChange={(event) => setEmailReminderEnabled(event.target.checked)}
            />
            <span aria-hidden="true" className={`relative h-6 w-11 shrink-0 rounded-full transition-colors peer-focus-visible:outline-2 peer-focus-visible:outline-offset-2 peer-focus-visible:outline-primary ${emailReminderEnabled ? "bg-primary" : "bg-border"}`}>
              <span className={`absolute top-0.5 left-0.5 h-5 w-5 rounded-full bg-white shadow transition-transform ${emailReminderEnabled ? "translate-x-5" : ""}`} />
            </span>
          </label>

          {emailReminderEnabled && (
            <div className="rounded-xl border border-border bg-white p-5">
              <label className="block text-[12px] font-semibold text-foreground" htmlFor="reminder-days-before">
                Days before renewal
              </label>
              <input
                id="reminder-days-before"
                className="mt-2 h-[40px] w-full rounded-md border border-border bg-white px-3 text-[13px] outline-none focus:border-primary"
                type="number"
                min="0"
                max="365"
                value={reminderDaysBefore}
                onChange={(event) => setReminderDaysBefore(event.target.value)}
              />
              <p className="mt-1 text-[12px] text-muted">Default reminder timing for subscriptions without their own override.</p>
            </div>
          )}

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
        <div className="mt-6 flex items-center justify-between rounded-xl border border-border bg-white p-5">
          <span>
            <span className="block text-[12px] font-semibold text-foreground">Sign out</span>
            <span className="mt-1 block text-[12px] text-muted">Sign out of your SubTrack account on this device.</span>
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
