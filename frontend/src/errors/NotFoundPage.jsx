import { StatusPage } from "./StatusPage.jsx";

export function NotFoundPage({ theme, onToggleTheme }) {
  return (
    <StatusPage
      code="404"
      title="Page Not Found"
      message="This page doesn’t exist or may have moved."
      theme={theme}
      onToggleTheme={onToggleTheme}
    />
  );
}
