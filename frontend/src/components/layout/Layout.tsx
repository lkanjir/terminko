import { Outlet } from "react-router-dom";
import Navbar from "./Navbar";

function Layout() {
  return (
    <div className="min-h-screen grid grid-cols-[280px_1fr]">
      <Navbar />
      <main className="w-full px-10 py-8">
        <Outlet />
      </main>
    </div>
  );
}

export default Layout;
