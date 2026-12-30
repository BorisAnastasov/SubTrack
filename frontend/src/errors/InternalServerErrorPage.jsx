import { StatusPage } from "./StatusPage.jsx";

export function InternalServerErrorPage({ theme, onToggleTheme }) {
  return (
    <StatusPage
      code="500"
      title="Internal Server Error"
      message="Something went wrong on our end. Please try again."
      theme={theme}
      onToggleTheme={onToggleTheme}
    />
  );
}
