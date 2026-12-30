import { useEffect, useState } from "react";

export function TimedMessage({ message, className = "", role = "status" }) {
  const [fading, setFading] = useState(false);
  const [visible, setVisible] = useState(true);

  useEffect(() => {
    setFading(false);
    setVisible(true);
    const fadeTimeout = window.setTimeout(() => setFading(true), 2700);
    const dismissTimeout = window.setTimeout(() => setVisible(false), 3000);
    return () => {
      window.clearTimeout(fadeTimeout);
      window.clearTimeout(dismissTimeout);
    };
  }, [message]);

  if (!visible) return null;

  return (
    <div
      className={`transition-opacity duration-300 ${fading ? "pointer-events-none opacity-0" : "opacity-100"} ${className}`}
      role={role}
    >
      {message}
    </div>
  );
}

export function ErrorAlert({ message, className = "" }) {
  return <TimedMessage message={message} className={className} role="alert" />;
}
