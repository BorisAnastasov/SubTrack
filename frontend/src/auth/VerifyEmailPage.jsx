import { useEffect, useRef, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { postAuth } from "../api.js";
import { ErrorAlert, TimedMessage } from "../components/ErrorAlert.jsx";
import { AuthLayout } from "./AuthLayout.jsx";

export function VerifyEmailPage({ theme, onToggleTheme }) {
  const [searchParams] = useSearchParams();
  const [status, setStatus] = useState({ loading: true, success: false, error: false, message: "" });
  const [email, setEmail] = useState("");
  const [resending, setResending] = useState(false);
  const started = useRef(false);

  useEffect(() => {
    if (started.current) return;
    started.current = true;

    const token = searchParams.get("token");
    if (!token) {
      setStatus({ loading: false, success: false, error: true, message: "This verification link is missing its token." });
      return;
    }

    postAuth("verify-email", { token })
      .then((message) => setStatus({
        loading: false,
        success: true,
        error: false,
        message: typeof message === "string" ? message : "Your email is verified. You can now sign in.",
      }))
      .catch((requestError) => setStatus({
        loading: false,
        success: false,
        error: true,
        message: requestError.message || "We couldn't verify your email. Please request a new link.",
      }));
  }, [searchParams]);

  return (
    <AuthLayout mode="login" theme={theme} onToggleTheme={onToggleTheme}>
      <div className="mb-[34px]">
        <span className="text-[9px] font-bold tracking-[1.7px] text-muted">EMAIL VERIFICATION</span>
        <h2 className="mt-[13px] mb-2 font-display text-[31px] font-semibold tracking-[-1.4px]">{status.loading ? "Verifying your email…" : "Verification update"}</h2>
        {!status.loading && (status.error
          ? <ErrorAlert message={status.message} className="text-[13px] leading-[1.6] text-danger" />
          : <TimedMessage message={status.message} className="m-0 text-[13px] leading-[1.6] text-muted" />)}
      </div>
      {!status.loading && !status.success && (
        <form
          className="grid gap-[19px]"
          onSubmit={async (event) => {
            event.preventDefault();
            setResending(true);
            try {
              const message = await postAuth("resend-verification", { email });
              setStatus({ loading: false, success: false, error: false, message });
            } catch (requestError) {
              setStatus({ loading: false, success: false, error: true, message: requestError.message || "We couldn't send a verification link." });
            } finally {
              setResending(false);
            }
          }}
        >
          <label className="grid gap-2 text-[12px] font-semibold text-secondary">
            <span>Email address</span>
            <input
              type="email"
              name="email"
              autoComplete="email"
              value={email}
              onChange={(event) => setEmail(event.target.value)}
              className="h-[49px] w-full rounded-md border border-border bg-surface px-[14px] text-[13px] font-normal text-secondary outline-none transition focus:border-primary focus:ring-[3px] focus:ring-primary/15"
              required
            />
          </label>
          <button className="mt-[3px] flex h-[50px] w-full items-center justify-between rounded-md bg-primary px-4 text-[13px] font-semibold text-surface transition hover:-translate-y-px hover:bg-primary-hover disabled:cursor-wait disabled:opacity-70" type="submit" disabled={resending}>
            <span>{resending ? "Please wait…" : "Send a new verification link"}</span>
          </button>
        </form>
      )}
      {!status.loading && <div className="mt-[23px] text-center text-[12px] text-muted"><Link className="font-semibold text-primary-hover hover:underline" to="/login">Go to sign in</Link></div>}
    </AuthLayout>
  );
}
