import { useEffect, useState } from "react";
import { useLocation, useNavigate } from "react-router-dom";

import Button from "../../../components/ui/Button";
import Input from "../../../components/ui/Input";
import { ROUTES } from "../../../lib/routes";
import { beginMfaSetup, confirmMfaSetup } from "../api/authApi";
import { getApiError } from "../utils/apiError";

export default function MfaSetupPage() {
  const location = useLocation();
  const navigate = useNavigate();
  const setupToken = location.state?.setupToken;
  const [setup, setSetup] = useState(null);
  const [code, setCode] = useState("");
  const [error, setError] = useState("");
  const [isLoading, setIsLoading] = useState(true);
  const [isSubmitting, setIsSubmitting] = useState(false);

  useEffect(() => {
    if (!setupToken) {
      navigate(ROUTES.LOGIN, { replace: true });
      return;
    }
    beginMfaSetup(setupToken)
      .then(setSetup)
      .catch((requestError) => setError(getApiError(requestError).message))
      .finally(() => setIsLoading(false));
  }, [navigate, setupToken]);

  const onSubmit = async (event) => {
    event.preventDefault();
    setError("");
    setIsSubmitting(true);
    try {
      await confirmMfaSetup(setupToken, code);
      navigate(ROUTES.LOGIN, {
        replace: true,
        state: { message: "Multi-factor authentication is enabled. Sign in again to continue." },
      });
    } catch (requestError) {
      setError(getApiError(requestError).message);
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className="flex min-h-screen items-center justify-center bg-slate-100 p-6">
      <div className="w-full max-w-lg space-y-5 rounded-xl border border-slate-200 bg-white p-8 shadow-sm">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Secure your WorkPulse account</h1>
          <p className="mt-2 text-sm text-slate-600">
            Administrator accounts must enable multi-factor authentication before accessing the workspace.
          </p>
        </div>
        {error ? <p className="rounded-lg bg-red-50 px-4 py-3 text-sm text-red-700" role="alert">{error}</p> : null}
        {isLoading ? <p className="text-sm text-slate-500">Preparing authenticator setup...</p> : null}
        {setup ? (
          <>
            <div className="space-y-2 rounded-lg bg-slate-50 p-4">
              <p className="text-sm font-medium text-slate-700">Add this account to your authenticator app</p>
              <p className="break-all font-mono text-sm text-slate-900">{setup.secret}</p>
              <p className="break-all text-xs text-slate-500">{setup.provisioningUri}</p>
            </div>
            <form className="space-y-4" onSubmit={onSubmit}>
              <Input
                label="Six-digit authenticator code"
                id="mfa-setup-code"
                name="code"
                value={code}
                onChange={(event) => setCode(event.target.value)}
                inputMode="numeric"
                autoComplete="one-time-code"
                maxLength={6}
              />
              <Button type="submit" disabled={isSubmitting || code.length !== 6}>
                {isSubmitting ? "Verifying..." : "Enable MFA"}
              </Button>
            </form>
          </>
        ) : null}
      </div>
    </div>
  );
}
