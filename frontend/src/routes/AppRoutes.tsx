import { Navigate, Route, Routes } from "react-router-dom";
import Layout from "../components/layout/Layout";
import SpecializationsPage from "../pages/SpecializationsPage";
import DoctorsPage from "../pages/DoctorsPage";
import HomePage from "../pages/HomePage";
import CallDetailsPage from "../pages/CallDetailsPage";

type PlaceholderPageProps = {
  title: string;
  description: string;
};

function PlaceholderPage({ title, description }: PlaceholderPageProps) {
  return (
    <section className="p-8">
      <h1 className="text-3xl font-semibold text-slate-900">{title}</h1>
      <p className="mt-3 text-slate-600">{description}</p>
    </section>
  );
}

function AppRoutes() {
  return (
    <Routes>
      <Route path="/" element={<Layout />}>
        <Route index element={<Navigate to="/dashboard" replace />} />
        <Route path="dashboard" element={<HomePage />} />
        <Route path="specializations" element={<SpecializationsPage />} />
        <Route path="doctors" element={<DoctorsPage />} />
        <Route path="call/:id" element={<CallDetailsPage />} />
        <Route path="settings" element={<PlaceholderPage title="Settings" description="Ovdje mozes prikazati postavke kada dodas stvarni sadrzaj." />} />
        <Route path="user" element={<PlaceholderPage title="User Profile" description="Ovdje mozes prikazati profil korisnika kada dodas stvarni sadrzaj." />} />
      </Route>
    </Routes>
  );
}

export default AppRoutes;
