import { useState } from "react";
import { Link } from "react-router-dom";
import { Plus } from "lucide-react";
import { Button } from "@/components/ui/button";
import { PageHeader } from "@/components/common/PageHeader";
import { EmptyState } from "@/components/common/EmptyState";
import { ErrorState } from "@/components/common/ErrorState";
import { ConfirmDialog } from "@/components/common/ConfirmDialog";
import { useDeleteSchedule, useSchedules } from "../hooks/useSchedules";
import { ScheduleTable } from "../components/ScheduleTable";
import type { Schedule } from "../types";

export function SchedulesListPage() {
  const [page, setPage] = useState(0);
  const { data, isLoading, isFetching, error, refetch } = useSchedules({ page, size: 20 });
  const deleteMutation = useDeleteSchedule();
  const [toDelete, setToDelete] = useState<Schedule | null>(null);

  const rows = data?.content ?? [];

  return (
    <div>
      <PageHeader
        title="Schedules"
        description="All configured scheduled jobs."
        actions={
          <Button asChild>
            <Link to="/schedules/new">
              <Plus className="h-4 w-4 mr-1" />
              New schedule
            </Link>
          </Button>
        }
      />

      {error ? (
        <ErrorState description={(error as { message?: string })?.message} onRetry={() => refetch()} />
      ) : !isLoading && rows.length === 0 ? (
        <EmptyState
          title="No schedules yet"
          description="Create your first schedule to start running tasks automatically."
          action={
            <Button asChild>
              <Link to="/schedules/new">Create schedule</Link>
            </Button>
          }
        />
      ) : (
        <ScheduleTable rows={rows} loading={isLoading || isFetching} onDelete={setToDelete} />
      )}

      {data && data.totalPages > 1 && (
        <div className="mt-4 flex justify-end gap-2 text-sm">
          <Button
            variant="outline"
            size="sm"
            disabled={page === 0}
            onClick={() => setPage((p) => Math.max(p - 1, 0))}
          >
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

      <ConfirmDialog
        open={toDelete !== null}
        onOpenChange={(open) => !open && setToDelete(null)}
        title="Delete schedule?"
        description={toDelete ? `"${toDelete.name}" will be removed and unscheduled.` : undefined}
        confirmLabel="Delete"
        destructive
        loading={deleteMutation.isPending}
        onConfirm={() => {
          if (!toDelete) return;
          deleteMutation.mutate(toDelete.id, { onSuccess: () => setToDelete(null) });
        }}
      />
    </div>
  );
}
