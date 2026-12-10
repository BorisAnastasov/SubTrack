import { Brand } from "../components/Brand.jsx";
import { SubscriptionsPage } from "./SubscriptionsPage.jsx";

export function AccountPage({ auth, onLogout }) {
  return (
    <main className="flex min-h-screen flex-col bg-background px-[clamp(22px,6vw,88px)] pt-7 pb-[60px] max-[620px]:px-4 max-[620px]:pt-5 max-[620px]:pb-[35px]">
      <header className="flex items-center justify-between border-b border-border pb-[27px] max-[620px]:flex-wrap max-[620px]:gap-3 max-[620px]:pb-[18px]">
        <Brand compact />
        <div className="flex items-center gap-5 max-[620px]:gap-2.5">
          <span className="m-0 max-w-[140px] overflow-hidden text-ellipsis whitespace-nowrap text-[12px] text-muted">{auth.email}</span>
          <button className="border-0 bg-transparent px-0 py-[5px] text-[12px] font-semibold text-primary-hover hover:underline" type="button" onClick={onLogout}>Sign out</button>
        </div>
      </header>
      <SubscriptionsPage auth={auth} />
    </main>
  );
}
