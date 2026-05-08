import { NavLink } from "react-router-dom";
import { DashboardIcon, SpecializationsIcon, DoctorsIcon } from "../icons";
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
];

function Navbar() {
  return (
    <aside className="bg-neutral-50 shadow-base">
      <div className="mx-auto max-w-5xl ">
        <NavLink to="/" className="flex items-center gap-2 py-4 text-2xl font-bold">
          <img src={img} alt="Logo" className="max-h-[50px] w-auto ml-5" />
        </NavLink>
        <div className="pt-10 grid gap-2">
          {sidebarLink.map((link) => (
            <SidebarLink key={link.to} to={link.to} label={link.label} icon={link.icon} />
          ))}
        </div>
      </div>
    </aside>
  );
}

export default Navbar;
