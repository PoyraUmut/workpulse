import { forwardRef } from "react";

const Input = forwardRef(function Input(
  {
    label,
    type = "text",
    error,
    id,
    name,
    ...props
  },
  ref
) {
  return (
    <div>
      <label
        className="mb-2 block text-sm font-medium text-slate-700"
        htmlFor={id ?? name}
      >
        {label}
      </label>

      <input
        ref={ref}
        id={id ?? name}
        name={name}
        type={type}
        className="w-full rounded-lg border border-slate-300 px-4 py-2.5 outline-none transition focus:border-blue-600"
        aria-invalid={Boolean(error)}
        aria-describedby={error ? `${id ?? name}-error` : undefined}
        {...props}
      />

      {error ? (
        <p id={`${id ?? name}-error`} className="mt-1 text-sm text-red-600">
          {error.message}
        </p>
      ) : null}
    </div>
  );
});

export default Input;
