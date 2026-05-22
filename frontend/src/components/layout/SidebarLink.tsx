import { NavLink } from "react-router-dom";
import type { ComponentType } from "react";

type IconProps = {
  size?: number;
  color?: string;
  enabled?: boolean;
};

type SidebarLinkProps = {
  to: string;
  label: string;
  icon: ComponentType<IconProps>;
  onClick?: () => void;
};

function SidebarLink({ to, label, icon: Icon, onClick }: SidebarLinkProps) {
  return (
    <NavLink
      to={to}
      end={to === "/"}
      onClick={onClick}
      className={({ isActive }) => ["relative flex items-center gap-4  py-4 text-lg font-medium transition", isActive ? "bg-blue-100" : " hover:bg-blue-50"].join(" ")}
    >
      {({ isActive }) => (
        <>
          {isActive && <span className="h-[100%] absolute left-0 w-1 rounded-r-full bg-blue-400" />}
          <div className="flex items-center gap-4 ml-5">
            <Icon size={32} enabled={isActive} />
            <span className={isActive ? "text-gray-700" : "text-gray-400"}>{label}</span>
          </div>
        </>
      )}
    </NavLink>
  );
}

export default SidebarLink;
