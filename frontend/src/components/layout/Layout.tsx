import { Outlet } from "react-router-dom";
import Navbar from "./Navbar";
import { useState } from "react";
import { ExpandIcon } from "../icons";

function Layout() {
  const [isSidebarOpen, setIsSidebarOpen] = useState(false);

  return (
    <div className="min-h-screen lg:grid lg:grid-cols-[280px_1fr]">
      {!isSidebarOpen && (
        <button
          onClick={() => setIsSidebarOpen(true)}
          className="fixed z-35 rounded-tr-xl rounded-br-xl bg-neutral-50 mt-3 py-3 pl-5 pr-2 text-white cursor-pointer shadow-lg lg:hidden hover:bg-neutral-200"
        >
          <ExpandIcon size={28} />
        </button>
      )}

      {isSidebarOpen && <div className="fixed inset-0 z-30 bg-black/40 lg:hidden" onClick={() => setIsSidebarOpen(false)}></div>}

      <Navbar isSidebarOpen={isSidebarOpen} onClose={() => setIsSidebarOpen(false)} />
      <main className="w-full px-4 py-20 sm:px-6 lg:px-10 lg:py-8">
        <Outlet />
      </main>
    </div>
  );
}

export default Layout;
