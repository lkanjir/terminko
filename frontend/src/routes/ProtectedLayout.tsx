import { Navigate, useLocation } from "react-router-dom";
import Layout from "../components/layout/Layout";
import { useAuth } from "../auth/useAuth";

export default function ProtectedLayout() {
  const auth = useAuth();
  const location = useLocation();

  if (auth.isConfigured && !auth.isAuthenticated) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  }

  return <Layout />;
}
