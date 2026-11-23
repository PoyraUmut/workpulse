import { Link } from "react-router-dom";
import { useForm } from "react-hook-form";

import Button from "../../../components/ui/Button";
import Input from "../../../components/ui/Input";
import { useAuthSession } from "../hooks/useAuthSession";
import { useLogin } from "../hooks/useLogin";
import { getApiError } from "../utils/apiError";

export default function LoginForm() {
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
    },
  });

  const loginMutation = useLogin();
  const { startSession } = useAuthSession();

  const onSubmit = (data) => {
    clearErrors("root");

    loginMutation.mutate(data, {
      onSuccess: (response) => {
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
    });
  };

  return (
    <form
      className="space-y-5"
      onSubmit={handleSubmit(onSubmit)}
    >
      {errors.root ? (
        <p className="rounded-lg bg-red-50 px-4 py-3 text-sm text-red-700" role="alert">
          {errors.root.message}
        </p>
      ) : null}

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

      <Button
        type="submit"
        disabled={loginMutation.isPending}
      >
        {loginMutation.isPending ? "Signing In..." : "Sign In"}
      </Button>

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
    </form>
  );
}
