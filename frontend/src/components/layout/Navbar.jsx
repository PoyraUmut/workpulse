export default function Navbar() {
  return (
    <header className="flex h-16 items-center justify-between border-b border-slate-200 bg-white px-6">
      <h2 className="text-lg font-semibold text-slate-800">
        Dashboard
      </h2>

      <div className="text-sm text-slate-500">
        Welcome
      </div>
    </header>
  );
}