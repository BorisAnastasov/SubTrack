import { useState } from "react";
import { Link } from "react-router-dom";
import { postAuth } from "../api.js";
import { ErrorAlert, TimedMessage } from "../components/ErrorAlert.jsx";
import { AuthLayout } from "./AuthLayout.jsx";

export function ForgotPasswordPage({ theme, onToggleTheme }) {
  const [email, setEmail] = useState("");
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setError("");
    setMessage("");
    setIsSubmitting(true);
    try {
      const response = await postAuth("forgot-password", { email });
      setMessage(typeof response === "string"
        ? response
        : "If an account exists for this email, a password reset link will be sent.");
      setEmail("");
    } catch (requestError) {
      setError(requestError.message || "We couldn’t send a reset link. Please try again.");
    } finally {
      setIsSubmitting(false);
    }
  }

  return (
    <AuthLayout mode="login" theme={theme} onToggleTheme={onToggleTheme}>
      <div className="mb-[34px]">
        <span className="text-[9px] font-bold tracking-[1.7px] text-muted">PASSWORD RESET</span>
        <h2 className="mt-[13px] mb-2 font-display text-[31px] font-semibold tracking-[-1.4px]">Forgot your password?</h2>
        <p className="m-0 text-[13px] leading-[1.6] text-muted">Enter your email and we’ll send you a secure reset link.</p>
      </div>
      {message && <TimedMessage message={message} className="mt-[-13px] mb-[19px] text-[12px] leading-[1.5] text-primary-hover" />}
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
        {error && <ErrorAlert message={error} className="rounded-md border border-danger/25 bg-danger/5 px-3 py-[11px] text-[12px] leading-[1.5] text-danger" />}
        <button className="mt-[3px] flex h-[50px] w-full items-center justify-between rounded-md bg-primary px-4 text-[13px] font-semibold text-surface transition hover:-translate-y-px hover:bg-primary-hover disabled:cursor-wait disabled:opacity-70" type="submit" disabled={isSubmitting}>
          <span>{isSubmitting ? "Please wait…" : "Send reset link"}</span>
        </button>
      </form>
      <div className="mt-[23px] text-center text-[12px] text-muted"><Link className="font-semibold text-primary-hover hover:underline" to="/login">Back to sign in</Link></div>
    </AuthLayout>
  );
}
