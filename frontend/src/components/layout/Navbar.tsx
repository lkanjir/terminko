import { DashboardIcon } from "../icons";

function Navbar() {
  return (
    <nav className="bg-neutral-50 shadow-base">
      <div className="mx-auto max-w-5xl px-4 py-3">
        <h1 className="text-xl font-bold">Terminko</h1>

        <br />
        <br />
        <DashboardIcon size={32} color="#111827" />
      </div>
    </nav>
  );
}

export default Navbar;
