import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { useForm } from "react-hook-form";

import Button from "../../../components/ui/Button";
import Input from "../../../components/ui/Input";
import { useAuthSession } from "../hooks/useAuthSession";
import { ROUTES } from "../../../lib/routes";
import { useLogin } from "../hooks/useLogin";
import { verifyMfaLoginUser } from "../services/authService";
import { getApiError } from "../utils/apiError";

export default function LoginForm() {
  const [mfaChallengeToken, setMfaChallengeToken] = useState(null);
  const [isVerifyingMfa, setIsVerifyingMfa] = useState(false);
  const {
    register,
    handleSubmit,
    setError,
    clearErrors,
    formState: { errors },
  } = useForm({
    defaultValues: {
      email: "",
      password: "",
      code: "",
    },
  });

  const loginMutation = useLogin();
  const navigate = useNavigate();
  const { startSession } = useAuthSession();

  const onSubmit = async (data) => {
    clearErrors("root");

    if (mfaChallengeToken) {
      setIsVerifyingMfa(true);
      try {
        const response = await verifyMfaLoginUser({
          challengeToken: mfaChallengeToken,
          code: data.code,
        });
        startSession(response);
      } catch (error) {
        const { message } = getApiError(error);
        setError("root", { type: "server", message });
      } finally {
        setIsVerifyingMfa(false);
      }
      return;
    }

    loginMutation.mutate(
      { email: data.email, password: data.password },
      {
        onSuccess: (response) => {
          if (response.mfaSetupRequired) {
            navigate(ROUTES.MFA_SETUP, { state: { setupToken: response.accessToken } });
            return;
          }
          if (response.mfaRequired) {
            setMfaChallengeToken(response.mfaChallengeToken);
            return;
          }
          startSession(response);
        },
        onError: (error) => {
          const { message, fieldErrors } = getApiError(error);
          Object.entries(fieldErrors).forEach(([field, fieldMessage]) => {
            setError(field, { type: "server", message: fieldMessage });
          });
          if (Object.keys(fieldErrors).length === 0) {
            setError("root", { type: "server", message });
          }
        },
      }
    );
  };

  const isPending = loginMutation.isPending || isVerifyingMfa;

  return (
    <form className="space-y-5" onSubmit={handleSubmit(onSubmit)}>
      {errors.root ? (
        <p className="rounded-lg bg-red-50 px-4 py-3 text-sm text-red-700" role="alert">
          {errors.root.message}
        </p>
      ) : null}

      {!mfaChallengeToken ? (
        <>
          <Input
            label="Email"
            type="email"
            autoComplete="email"
            error={errors.email}
            {...register("email", {
              required: "Email is required.",
              pattern: {
                value: /^\S+@\S+\.\S+$/,
                message: "Enter a valid email address.",
              },
            })}
          />

          <Input
            label="Password"
            type="password"
            autoComplete="current-password"
            error={errors.password}
            {...register("password", {
              required: "Password is required.",
            })}
          />
        </>
      ) : (
        <>
          <p className="text-sm text-slate-600">
            Enter the six-digit authenticator code or one of your unused recovery codes.
          </p>
          <Input
            label="Authentication code"
            type="text"
            autoComplete="one-time-code"
            error={errors.code}
            {...register("code", {
              required: "Authentication code is required.",
            })}
          />
        </>
      )}

      <Button type="submit" disabled={isPending}>
        {isPending
          ? "Please wait..."
          : mfaChallengeToken
            ? "Verify and Sign In"
            : "Sign In"}
      </Button>

      {mfaChallengeToken ? (
        <button
          type="button"
          className="w-full text-sm font-medium text-blue-600 hover:text-blue-700"
          onClick={() => {
            setMfaChallengeToken(null);
            setError("root", { type: "manual", message: "" });
          }}
        >
          Back to password
        </button>
      ) : (
        <div className="pt-2 text-center">
          <p className="text-sm text-slate-500">
            Don't have an account?
          </p>
          <Link
            to="/register"
            className="mt-1 inline-block text-sm font-medium text-blue-600 transition hover:text-blue-700"
          >
            Create an account
          </Link>
        </div>
      )}
    </form>
  );
}
