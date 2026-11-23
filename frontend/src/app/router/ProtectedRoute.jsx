import { useSelector } from "react-redux";
import { Navigate, Outlet } from "react-router-dom";

import { ROUTES } from "../../lib/routes";

export default function ProtectedRoute() {
  const isAuthenticated = useSelector((state) => state.auth.isAuthenticated);

  return isAuthenticated ? <Outlet /> : <Navigate to={ROUTES.LOGIN} replace />;
}
