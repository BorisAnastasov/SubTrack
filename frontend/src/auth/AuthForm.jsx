import { useState } from "react";
import { Link } from "react-router-dom";
import { postAuth } from "../api.js";
import { ErrorAlert, TimedMessage } from "../components/ErrorAlert.jsx";
import { AuthLayout } from "./AuthLayout.jsx";

export function AuthForm({ mode, onAuthenticated, notice, theme, onToggleTheme }) {
  const isRegister = mode === "register";
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [hasLoginFailed, setHasLoginFailed] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setError("");
    setSuccess("");

    if (isRegister && password !== confirmPassword) {
      setError("Those passwords don’t match. Please try again.");
      return;
    }

    setIsSubmitting(true);
    try {
      if (isRegister) {
        const message = await postAuth("register", { email, password });
        setSuccess(typeof message === "string" ? message : "Check your email for a link to verify your account.");
        setPassword("");
        setConfirmPassword("");
      } else {
        const auth = await postAuth("login", { email, password });
        onAuthenticated(auth);
      }
    } catch (requestError) {
      if (!isRegister) {
        setHasLoginFailed(true);
      }
      setError(requestError.message || "We couldn’t complete your request. Please try again.");
    } finally {
      setIsSubmitting(false);
    }
  }

  return (
    <AuthLayout mode={mode} theme={theme} onToggleTheme={onToggleTheme}>
      <div className="mb-[34px]">
        <span className="text-[9px] font-bold tracking-[1.7px] text-muted">{isRegister ? "GET STARTED" : "YOUR ACCOUNT"}</span>
        <h2 className="mt-[13px] mb-2 font-display text-[31px] font-semibold tracking-[-1.4px] text-secondary">{isRegister ? "Create your account" : "Welcome back"}</h2>
        <p className="m-0 text-[13px] leading-[1.6] text-muted">{isRegister ? "Start seeing your subscriptions in a new way." : "Sign in to pick up right where you left off."}</p>
      </div>

      {notice && <TimedMessage message={notice} className="my-[-13px] mt-[-13px] mb-[19px] text-[12px] leading-[1.5] text-primary-hover" />}
      {success && <TimedMessage message={success} className="my-[-13px] mt-[-13px] mb-[19px] text-[12px] leading-[1.5] text-primary-hover" />}

      <form className="grid gap-[19px]" onSubmit={handleSubmit}>
        <label className="grid gap-2 text-[12px] font-semibold text-secondary">
          <span>Email address</span>
          <input
            type="email"
            name="email"
            placeholder="you@example.com"
            autoComplete="email"
            maxLength={255}
            value={email}
            onChange={(event) => setEmail(event.target.value)}
            className="h-[49px] w-full rounded-md border border-border bg-surface px-[14px] text-[13px] font-normal text-secondary outline-none transition focus:border-primary focus:ring-[3px] focus:ring-primary/15"
            required
          />
        </label>

        <label className="grid gap-2 text-[12px] font-semibold text-secondary">
          <span>Password</span>
          <input
            type="password"
            name="password"
            placeholder={isRegister ? "At least 6 characters" : "Enter your password"}
            autoComplete={isRegister ? "new-password" : "current-password"}
            minLength={isRegister ? 6 : undefined}
            maxLength={100}
            value={password}
            onChange={(event) => setPassword(event.target.value)}
            className="h-[49px] w-full rounded-md border border-border bg-surface px-[14px] text-[13px] font-normal text-secondary outline-none transition focus:border-primary focus:ring-[3px] focus:ring-primary/15"
            required
          />
        </label>

        {isRegister && (
          <label className="grid gap-2 text-[12px] font-semibold text-secondary">
            <span>Confirm password</span>
            <input
              type="password"
              name="confirmPassword"
              placeholder="Enter your password again"
              autoComplete="new-password"
              minLength={6}
              maxLength={100}
              value={confirmPassword}
              onChange={(event) => setConfirmPassword(event.target.value)}
              className="h-[49px] w-full rounded-md border border-border bg-surface px-[14px] text-[13px] font-normal text-secondary outline-none transition focus:border-primary focus:ring-[3px] focus:ring-primary/15"
              required
            />
          </label>
        )}

        {error && <ErrorAlert message={error} className="rounded-md border border-danger/25 bg-danger/5 px-3 py-[11px] text-[12px] leading-[1.5] text-danger" />}

        <button className="mt-[3px] flex h-[50px] w-full items-center justify-between rounded-md bg-primary px-4 text-[13px] font-semibold text-surface transition hover:-translate-y-px hover:bg-primary-hover disabled:cursor-wait disabled:opacity-70" type="submit" disabled={isSubmitting}>
          <span>{isSubmitting ? "Please wait…" : isRegister ? "Create account" : "Sign in"}</span>
          {!isSubmitting && <span className="text-[17px] font-normal" aria-hidden="true">↗</span>}
        </button>
      </form>

      {!isRegister && hasLoginFailed && (
        <div className="mt-[15px] mb-[-8px] text-center text-[12px] text-muted">
          <Link className="font-semibold text-primary-hover hover:underline" to="/forgot-password">Forgot your password?</Link>
        </div>
      )}

      <div className="mt-[23px] text-center text-[12px] text-muted">
        {isRegister ? "Already have an account?" : "New to SubTrack?"}{" "}
        <Link className="font-semibold text-primary-hover hover:underline" to={isRegister ? "/login" : "/register"}>
          {isRegister ? "Sign in" : "Create an account"}
        </Link>
      </div>
    </AuthLayout>
  );
}
