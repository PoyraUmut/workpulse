import { useDispatch } from "react-redux";
import { useNavigate } from "react-router-dom";

import { ROUTES } from "../../../lib/routes";
import { clearSession, saveSession } from "../authSession";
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

  const endSession = () => {
    clearSession();
    dispatch(sessionEnded());
    navigate(ROUTES.LOGIN, { replace: true });
  };

  return { startSession, endSession };
}
