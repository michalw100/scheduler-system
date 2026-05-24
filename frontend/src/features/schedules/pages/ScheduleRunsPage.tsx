import { useState } from "react";
import { Link, useParams } from "react-router-dom";
import { format } from "date-fns";
import { ChevronLeft } from "lucide-react";
import { PageHeader } from "@/components/common/PageHeader";
import { LoadingSpinner } from "@/components/common/LoadingSpinner";
import { ErrorState } from "@/components/common/ErrorState";
import { EmptyState } from "@/components/common/EmptyState";
import { DataTable, type Column } from "@/components/common/DataTable";
import { Button } from "@/components/ui/button";
import { useSchedule, useScheduleRuns } from "../hooks/useSchedules";
import type { ScheduleRun } from "../types";
import { cn } from "@/lib/utils";

const fmt = (iso?: string | null) => (iso ? format(new Date(iso), "yyyy-MM-dd HH:mm:ss") : "—");

export function ScheduleRunsPage() {
  const { id } = useParams<{ id: string }>();
  const [page, setPage] = useState(0);
  const { data: schedule } = useSchedule(id);
  const { data, isLoading, error, refetch } = useScheduleRuns(id, page);

  const columns: Column<ScheduleRun>[] = [
    {
      key: "outcome",
      header: "Outcome",
      cell: (r) => (
        <span
          className={cn(
            "inline-block rounded-full px-2 py-0.5 text-xs font-medium border",
            r.outcome === "SUCCESS"
              ? "bg-emerald-100 text-emerald-800 border-emerald-200"
              : "bg-red-100 text-red-800 border-red-200"
          )}
        >
          {r.outcome}
        </span>
      ),
    },
    { key: "fired", header: "Fired at", cell: (r) => <span className="text-xs">{fmt(r.firedAt)}</span> },
    { key: "finished", header: "Finished at", cell: (r) => <span className="text-xs">{fmt(r.finishedAt)}</span> },
    {
      key: "message",
      header: "Message",
      cell: (r) => (
        <span className="text-xs text-muted-foreground line-clamp-2">{r.message ?? "—"}</span>
      ),
    },
  ];

  return (
    <div>
      <PageHeader
        title={schedule ? `Runs · ${schedule.name}` : "Run history"}
        description="Recent task executions."
        actions={
          <Button asChild variant="outline">
            <Link to="/schedules">
              <ChevronLeft className="h-4 w-4 mr-1" />
              Back
            </Link>
          </Button>
        }
      />

      {isLoading ? (
        <div className="flex items-center gap-2 text-muted-foreground">
          <LoadingSpinner /> Loading…
        </div>
      ) : error ? (
        <ErrorState onRetry={() => refetch()} />
      ) : !data || data.content.length === 0 ? (
        <EmptyState title="No runs yet" description="This schedule has not executed yet." />
      ) : (
        <>
          <DataTable columns={columns} rows={data.content} rowKey={(r) => r.id} />
          {data.totalPages > 1 && (
            <div className="mt-4 flex justify-end gap-2 text-sm">
              <Button variant="outline" size="sm" disabled={page === 0} onClick={() => setPage((p) => p - 1)}>
                Previous
              </Button>
              <span className="px-2 py-1.5 text-muted-foreground">
                Page {data.page + 1} of {data.totalPages}
              </span>
              <Button
                variant="outline"
                size="sm"
                disabled={page + 1 >= data.totalPages}
                onClick={() => setPage((p) => p + 1)}
              >
                Next
              </Button>
            </div>
          )}
        </>
      )}
    </div>
  );
}
