import { NavLink } from "react-router-dom";
import { DashboardIcon, SpecializationsIcon, DoctorsIcon, SettingsIcon, UserIcon, CloseIcon, CalendarIcon } from "../icons";
import SidebarLink from "./SidebarLink";
import img from "../../assets/images/logo.png";
import { useAuth } from "../../auth/useAuth";

const sidebarLink = [
  {
    to: "/dashboard",
    label: "Dashboard",
    icon: DashboardIcon,
  },
  {
    to: "/specializations",
    label: "Specializations",
    icon: SpecializationsIcon,
  },
  {
    to: "/doctors",
    label: "Doctors",
    icon: DoctorsIcon,
  },
  {
    to: "/calendar",
    label: "Calendar",
    icon: CalendarIcon,
  },
  {
    to: "/settings",
    label: "Settings",
    icon: SettingsIcon,
  },
];

type NavbarProps = {
  isSidebarOpen: boolean;
  onClose: () => void;
};

function Navbar({ isSidebarOpen, onClose }: NavbarProps) {
  const auth = useAuth();

  return (
    <aside
      className={[
        "fixed left-0 top-0 z-40 h-screen w-[280px] bg-neutral-50 shadow-base transition-transform duration-300",
        isSidebarOpen ? "translate-x-0" : "-translate-x-full",
        "lg:sticky lg:top-0 lg:translate-x-0",
      ].join(" ")}
    >
      <div className="grid h-screen grid-rows-[auto_1fr_auto] items-start">
        <div className="flex items-center justify-between pr-4">
          <NavLink to="/" className="flex items-center gap-2 py-4 text-2xl font-bold">
            <img src={img} alt="Logo" className="ml-5 max-h-[50px] w-auto" />
          </NavLink>

          <button type="button" onClick={onClose} className="rounded-lg px-3 py-2 text-xl text-slate-700 hover:bg-slate-200 lg:hidden">
            <CloseIcon size={24} />
          </button>
        </div>

        <div role="navigation" className="grid gap-2 pt-10">
          {sidebarLink.map((link) => (
            <SidebarLink key={link.to} to={link.to} label={link.label} icon={link.icon} onClick={onClose} />
          ))}
        </div>

        <div className="mb-5 ml-5 mr-5 grid gap-3">
          <NavLink to="/user" className="grid grid-cols-[auto_1fr] items-center gap-2">
            <div className="clr-neutral-200 grid place-items-center rounded-full p-2">
              <UserIcon size={32} />
            </div>
            <span className="truncate">{auth.userName ?? "user"}</span>
          </NavLink>

          {auth.isConfigured && (
            <button type="button" onClick={() => void auth.logout()} className="rounded border border-slate-200 px-3 py-2 text-left text-sm text-slate-700 transition hover:bg-slate-100">
              Sign out
            </button>
          )}
        </div>
      </div>
    </aside>
  );
}

export default Navbar;
