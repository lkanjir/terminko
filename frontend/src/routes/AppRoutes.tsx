import { Navigate, Route, Routes } from "react-router-dom";
import Layout from "../components/layout/Layout";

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
        <Route path="dashboard" element={<PlaceholderPage title="Dashboard" description="Pocetna dashboard stranica je spojena na sidebar rutu." />} />
        <Route path="specializations" element={<PlaceholderPage title="Specializations" description="Ovdje mozes prikazati specijalizacije kada dodas stvarni sadrzaj." />} />
        <Route path="doctors" element={<PlaceholderPage title="Doctors" description="Ovdje mozes prikazati listu doktora kada dodas stvarni sadrzaj." />} />
        <Route path="settings" element={<PlaceholderPage title="Settings" description="Ovdje mozes prikazati postavke kada dodas stvarni sadrzaj." />} />
        <Route path="user" element={<PlaceholderPage title="User Profile" description="Ovdje mozes prikazati profil korisnika kada dodas stvarni sadrzaj." />} />
      </Route>
    </Routes>
  );
}

export default AppRoutes;
