import { useSelector } from "react-redux";
import { Navigate, Outlet } from "react-router-dom";

import { ROUTES } from "../../lib/routes";

export default function GuestRoute() {
  const isAuthenticated = useSelector((state) => state.auth.isAuthenticated);

  return isAuthenticated ? <Navigate to={ROUTES.DASHBOARD} replace /> : <Outlet />;
}
