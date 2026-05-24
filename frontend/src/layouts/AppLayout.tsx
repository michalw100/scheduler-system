import { Link, NavLink, Outlet } from "react-router-dom";
import { Clock } from "lucide-react";
import { cn } from "@/lib/utils";

const navLink = ({ isActive }: { isActive: boolean }) =>
  cn(
    "px-3 py-1.5 rounded-md text-sm font-medium transition-colors",
    isActive ? "bg-primary text-primary-foreground" : "text-muted-foreground hover:text-foreground hover:bg-accent"
  );

export function AppLayout() {
  return (
    <div className="min-h-screen flex flex-col">
      <header className="border-b bg-card">
        <div className="container flex items-center justify-between h-14">
          <Link to="/" className="flex items-center gap-2 font-semibold">
            <Clock className="h-5 w-5 text-primary" />
            Scheduler
          </Link>
          <nav className="flex gap-1">
            <NavLink to="/schedules" className={navLink}>Schedules</NavLink>
          </nav>
        </div>
      </header>
      <main className="container flex-1 py-8">
        <Outlet />
      </main>
      <footer className="border-t py-4 text-center text-xs text-muted-foreground">
        Scheduler System
      </footer>
    </div>
  );
}
