import { cn } from "@/lib/utils";

type Status = "ACTIVE" | "PAUSED" | "COMPLETED" | "ERROR";

const styles: Record<Status, string> = {
  ACTIVE: "bg-emerald-100 text-emerald-800 border-emerald-200",
  PAUSED: "bg-amber-100 text-amber-800 border-amber-200",
  COMPLETED: "bg-slate-100 text-slate-700 border-slate-200",
  ERROR: "bg-red-100 text-red-800 border-red-200",
};

export function StatusBadge({ status }: { status: Status }) {
  return (
    <span className={cn("inline-flex items-center rounded-full border px-2 py-0.5 text-xs font-medium", styles[status])}>
      {status}
    </span>
  );
}
