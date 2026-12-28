import { useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { postAuth } from "../api.js";
import { ErrorAlert, TimedMessage } from "../components/ErrorAlert.jsx";
import { AuthLayout } from "./AuthLayout.jsx";

export function ResetPasswordPage({ theme, onToggleTheme }) {
  const [searchParams] = useSearchParams();
  const [password, setPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setError("");
    setMessage("");
    if (password !== confirmPassword) {
      setError("Those passwords don’t match. Please try again.");
      return;
    }

    const token = searchParams.get("token");
    if (!token) {
      setError("This reset link is missing its token.");
      return;
    }

    setIsSubmitting(true);
    try {
      const response = await postAuth("reset-password", { token, password });
      setMessage(typeof response === "string"
        ? response
        : "Password reset successfully. You can now sign in.");
      setPassword("");
      setConfirmPassword("");
    } catch (requestError) {
      setError(requestError.message || "We couldn’t reset your password. Please try again.");
    } finally {
      setIsSubmitting(false);
    }
  }

  return (
    <AuthLayout mode="login" theme={theme} onToggleTheme={onToggleTheme}>
      <div className="mb-[34px]">
        <span className="text-[9px] font-bold tracking-[1.7px] text-muted">PASSWORD RESET</span>
        <h2 className="mt-[13px] mb-2 font-display text-[31px] font-semibold tracking-[-1.4px]">Choose a new password</h2>
        <p className="m-0 text-[13px] leading-[1.6] text-muted">Enter and confirm your new password.</p>
      </div>
      {message && <TimedMessage message={message} className="mt-[-13px] mb-[19px] text-[12px] leading-[1.5] text-primary-hover" />}
      <form className="grid gap-[19px]" onSubmit={handleSubmit}>
        <label className="grid gap-2 text-[12px] font-semibold text-secondary">
          <span>New password</span>
          <input
            type="password"
            name="password"
            placeholder="At least 6 characters"
            autoComplete="new-password"
            minLength={6}
            maxLength={100}
            value={password}
            onChange={(event) => setPassword(event.target.value)}
            className="h-[49px] w-full rounded-md border border-border bg-surface px-[14px] text-[13px] font-normal text-secondary outline-none transition focus:border-primary focus:ring-[3px] focus:ring-primary/15"
            required
          />
        </label>
        <label className="grid gap-2 text-[12px] font-semibold text-secondary">
          <span>Confirm new password</span>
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
        {error && <ErrorAlert message={error} className="rounded-md border border-danger/25 bg-danger/5 px-3 py-[11px] text-[12px] leading-[1.5] text-danger" />}
        <button className="mt-[3px] flex h-[50px] w-full items-center justify-between rounded-md bg-primary px-4 text-[13px] font-semibold text-surface transition hover:-translate-y-px hover:bg-primary-hover disabled:cursor-wait disabled:opacity-70" type="submit" disabled={isSubmitting}>
          <span>{isSubmitting ? "Please wait…" : "Reset password"}</span>
        </button>
      </form>
      <div className="mt-[23px] text-center text-[12px] text-muted"><Link className="font-semibold text-primary-hover hover:underline" to="/login">Back to sign in</Link></div>
    </AuthLayout>
  );
}
