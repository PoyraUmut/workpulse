export default function Sidebar() {
  return (
    <aside className="flex h-screen w-64 shrink-0 flex-col border-r border-slate-200 bg-white">
      <div className="border-b border-slate-200 p-6">
        <h1 className="text-2xl font-bold text-blue-600">
          WorkPulse
        </h1>
      </div>

      <nav className="flex-1 p-4">
        Sidebar
      </nav>
    </aside>
  );
}