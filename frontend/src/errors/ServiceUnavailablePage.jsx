import { StatusPage } from "./StatusPage.jsx";

export function ServiceUnavailablePage({ theme, onToggleTheme }) {
  return (
    <StatusPage
      code="503"
      title="Service Unavailable"
      message="We can’t reach the service right now. Please try again shortly."
      theme={theme}
      onToggleTheme={onToggleTheme}
    />
  );
}
