import { StatusPage } from "./StatusPage.jsx";

export function AccessDeniedPage({ theme, onToggleTheme }) {
  return (
    <StatusPage
      code="403"
      title="Access Denied"
      message="You don’t have permission to access this page or perform this action."
      theme={theme}
      onToggleTheme={onToggleTheme}
    />
  );
}
