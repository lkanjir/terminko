import { Outlet } from "react-router-dom";
import Navbar from "./Navbar";
import { useEffect, useState } from "react";
import { ExpandIcon } from "../icons";
import { forbiddenResponseEvent } from "../../services/api";

function Layout() {
  const [isSidebarOpen, setIsSidebarOpen] = useState(false);
  const [showForbidden, setShowForbidden] = useState(false);

  useEffect(() => {
    const handleForbidden = () => setShowForbidden(true);
    window.addEventListener(forbiddenResponseEvent, handleForbidden);
    return () => window.removeEventListener(forbiddenResponseEvent, handleForbidden);
  }, []);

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
        {showForbidden && (
          <div className="fixed inset-x-4 top-4 z-60 mx-auto flex max-w-lg items-center justify-between gap-4 rounded border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-900 shadow">
            <p role="alert">You don't have permission to access this resource or perform this action.</p>
            <button type="button" className="rounded px-2 py-1 font-semibold hover:bg-amber-100" onClick={() => setShowForbidden(false)}>
              Dismiss
            </button>
          </div>
        )}
        <Outlet />
      </main>
    </div>
  );
}

export default Layout;
