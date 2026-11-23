import { Link, useNavigate } from "react-router-dom";
import { useForm } from "react-hook-form";

import Button from "../../../components/ui/Button";
import Input from "../../../components/ui/Input";
import { ROUTES } from "../../../lib/routes";
import { useOnboarding } from "../hooks/useOnboarding";
import { getApiError } from "../utils/apiError";

export default function RegisterForm() {
  const navigate = useNavigate();
  const {
    register,
    handleSubmit,
    watch,
    setError,
    clearErrors,
    formState: { errors },
  } = useForm({
    defaultValues: {
      companyName: "",
      ownerFullName: "",
      email: "",
      password: "",
      confirmPassword: "",
    },
  });
  const onboardingMutation = useOnboarding();
  const password = watch("password");

  const onSubmit = ({ confirmPassword: _confirmPassword, ...request }) => {
    clearErrors("root");

    onboardingMutation.mutate(request, {
      onSuccess: () => {
        navigate(ROUTES.LOGIN, {
          replace: true,
          state: {
            message: "Workspace created. Please sign in to continue.",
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
    });
  };

  return (
    <form className="space-y-5" onSubmit={handleSubmit(onSubmit)}>
      {errors.root ? (
        <p className="rounded-lg bg-red-50 px-4 py-3 text-sm text-red-700" role="alert">
          {errors.root.message}
        </p>
      ) : null}

      <Input
        label="Company Name"
        type="text"
        autoComplete="organization"
        error={errors.companyName}
        {...register("companyName", {
          required: "Company name is required.",
        })}
      />

      <Input
        label="Full Name"
        type="text"
        autoComplete="name"
        error={errors.ownerFullName}
        {...register("ownerFullName", {
          required: "Full name is required.",
        })}
      />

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
        autoComplete="new-password"
        error={errors.password}
        {...register("password", {
          required: "Password is required.",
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

      <Button type="submit" disabled={onboardingMutation.isPending}>
        {onboardingMutation.isPending ? "Creating Workspace..." : "Create Account"}
      </Button>

      <div className="pt-2 text-center">
        <p className="text-sm text-slate-500">
          Already have an account?
        </p>

        <Link
          to="/login"
          className="mt-1 inline-block text-sm font-medium text-blue-600 transition hover:text-blue-700"
        >
          Sign In
        </Link>
      </div>
    </form>
  );
}
