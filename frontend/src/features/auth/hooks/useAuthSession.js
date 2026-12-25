import { useDispatch } from "react-redux";
import { useNavigate } from "react-router-dom";
import { toast } from "sonner";

import { ROUTES } from "../../../lib/routes";
import { clearSession, saveSession } from "../authSession";
import { logout } from "../api/authApi";
import { sessionEnded, sessionStarted } from "../store/authSlice";

export function useAuthSession() {
  const dispatch = useDispatch();
  const navigate = useNavigate();

  const startSession = (loginResponse) => {
    const session = {
      accessToken: loginResponse.accessToken,
      tokenType: loginResponse.tokenType,
    };

    saveSession(session);
    dispatch(sessionStarted(session));
    navigate(ROUTES.DASHBOARD, { replace: true });
  };

  const endSession = async () => {
    try {
      await logout();
    } catch {
      toast.error("Oturum sunucuda sonlandırılamadı.");
    } finally {
      clearSession();
      dispatch(sessionEnded());
      navigate(ROUTES.LOGIN, { replace: true });
    }
  };

  return { startSession, endSession };
}
