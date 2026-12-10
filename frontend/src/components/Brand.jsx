import { Link } from "react-router-dom";
import logo from "../../assets/logo.png";

export function Brand({ compact = false }) {
  return (
    <Link className={`relative z-[1] inline-flex w-fit items-center gap-2.5 font-display text-[19px] font-extrabold tracking-[-0.8px] no-underline ${compact ? "text-secondary" : "text-inherit"}`} to="/">
      <img className="h-[30px] w-[30px] rounded-lg object-cover" src={logo} alt="" />
      <span>SubTrack</span>
    </Link>
  );
}
