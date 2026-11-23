import LoginForm from "../components/LoginForm";
import { useLocation } from "react-router-dom";

export default function LoginPage() {
  const location = useLocation();

  return (
    <div className="flex min-h-screen items-center justify-center bg-slate-100 p-6">
      <div className="w-full max-w-md rounded-xl border border-slate-200 bg-white p-8 shadow-sm">
        <div className="mb-8 text-center">
          <h1 className="text-3xl font-bold text-blue-600">
            WorkPulse
          </h1>

          <p className="mt-2 text-sm text-slate-500">
            Sign in to your account
          </p>
        </div>

        {location.state?.message ? (
          <p className="mb-5 rounded-lg bg-emerald-50 px-4 py-3 text-sm text-emerald-700" role="status">
            {location.state.message}
          </p>
        ) : null}

        <LoginForm />
      </div>
    </div>
  );
}
