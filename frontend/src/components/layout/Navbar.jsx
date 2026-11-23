import { useAuthSession } from "../../features/auth/hooks/useAuthSession";

export default function Navbar() {
  const { endSession } = useAuthSession();

  return (
    <header className="flex h-16 items-center justify-between border-b border-slate-200 bg-white px-6">
      <h2 className="text-lg font-semibold text-slate-800">
        Dashboard
      </h2>

      <div className="flex items-center gap-4">
        <span className="text-sm text-slate-500">
          Welcome
        </span>

        <button
          type="button"
          className="text-sm font-medium text-blue-600 transition hover:text-blue-700"
          onClick={endSession}
        >
          Sign out
        </button>
      </div>
    </header>
  );
}
