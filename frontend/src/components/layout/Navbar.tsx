import { NavLink } from "react-router-dom";
import { DashboardIcon, SpecializationsIcon, DoctorsIcon, SettingsIcon, UserIcon } from "../icons";
import SidebarLink from "./SidebarLink";
import img from "../../assets/images/logo.png";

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
    to: "/settings",
    label: "Settings",
    icon: SettingsIcon,
  },
];

function Navbar() {
  return (
    <aside className="bg-neutral-50 shadow-base">
      <div className="mx-auto max-w-5xl grid grid-rows-[auto_1fr_auto] items-start h-screen sticky top-0">
        <NavLink to="/" className="flex items-center gap-2 py-4 text-2xl font-bold">
          <img src={img} alt="Logo" className="max-h-[50px] w-auto ml-5" />
        </NavLink>

        <div role="navigation" className="pt-10 grid gap-2">
          {sidebarLink.map((link) => (
            <SidebarLink key={link.to} to={link.to} label={link.label} icon={link.icon} />
          ))}
        </div>

        <NavLink to="/user" className="grid grid-cols-[auto_1fr] items-center gap-2  ml-5 mb-5">
          <div className="clr-neutral-200 p-2 grid place-items-center rounded-full ">
            <UserIcon size={32} />
          </div>
          <span>username</span>
        </NavLink>
      </div>
    </aside>
  );
}

export default Navbar;
