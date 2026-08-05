import Navbar from "../components/layout/Navbar";
import Sidebar from "../components/layout/Sidebar";

export default function AppLayout() {
  return (
    <div className="flex min-h-screen bg-slate-100">
      <Sidebar />

      <div className="flex flex-1 flex-col">
        <Navbar />

        <main className="flex-1 p-6">
          <h1 className="text-2xl font-semibold text-slate-800">
            Welcome to WorkPulse
          </h1>

          <p className="mt-2 text-slate-500">
            React Admin Panel is ready.
          </p>
        </main>
      </div>
    </div>
  );
}