import { Link, useNavigate, useSearchParams } from "react-router-dom";
import { useForm } from "react-hook-form";

import Button from "../../../components/ui/Button";
import Input from "../../../components/ui/Input";
import { useActivateInvitation } from "../hooks/useActivateInvitation";
import { getApiError } from "../utils/apiError";

export default function InvitationActivationPage() {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const token = searchParams.get("token");
  const {
    register,
    handleSubmit,
    watch,
    setError,
    clearErrors,
    formState: { errors },
  } = useForm({
    defaultValues: {
      password: "",
      confirmPassword: "",
    },
  });
  const activationMutation = useActivateInvitation();
  const password = watch("password");

  const onSubmit = ({ confirmPassword: _confirmPassword, password: newPassword }) => {
    clearErrors("root");

    if (!token) {
      setError("root", {
        type: "validation",
        message: "This invitation link is invalid or missing its token.",
      });
      return;
    }

    activationMutation.mutate(
      { token, password: newPassword },
      {
        onSuccess: () => {
          navigate("/login", {
            replace: true,
            state: {
              message: "Your account is active. Sign in with your new password.",
            },
          });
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

  return (
    <div className="flex min-h-screen items-center justify-center bg-slate-100 p-6">
      <div className="w-full max-w-md rounded-xl border border-slate-200 bg-white p-8 shadow-sm">
        <div className="mb-8 text-center">
          <h1 className="text-3xl font-bold text-blue-600">WorkPulse</h1>
          <p className="mt-2 text-sm text-slate-500">
            Activate your employee account
          </p>
        </div>

        {errors.root ? (
          <p className="mb-5 rounded-lg bg-red-50 px-4 py-3 text-sm text-red-700" role="alert">
            {errors.root.message}
          </p>
        ) : null}

        <form className="space-y-5" onSubmit={handleSubmit(onSubmit)}>
          <Input
            label="Password"
            type="password"
            autoComplete="new-password"
            error={errors.password}
            {...register("password", {
              required: "Password is required.",
              minLength: {
                value: 8,
                message: "Password must contain at least 8 characters.",
              },
              maxLength: {
                value: 72,
                message: "Password cannot exceed 72 characters.",
              },
            })}
          />

          <Input
            label="Confirm Password"
            type="password"
            autoComplete="new-password"
            error={errors.confirmPassword}
            {...register("confirmPassword", {
              required: "Please confirm your password.",
              validate: (value) => value === password || "Passwords do not match.",
            })}
          />

          <Button type="submit" disabled={activationMutation.isPending}>
            {activationMutation.isPending ? "Activating Account..." : "Activate Account"}
          </Button>
        </form>

        <div className="pt-6 text-center">
          <Link
            to="/login"
            className="text-sm font-medium text-blue-600 transition hover:text-blue-700"
          >
            Back to sign in
          </Link>
        </div>
      </div>
    </div>
  );
}
