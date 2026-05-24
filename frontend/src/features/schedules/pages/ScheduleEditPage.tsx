import { useNavigate, useParams } from "react-router-dom";
import { PageHeader } from "@/components/common/PageHeader";
import { ScheduleForm } from "../components/ScheduleForm";
import { useSchedule, useUpdateSchedule } from "../hooks/useSchedules";
import { LoadingSpinner } from "@/components/common/LoadingSpinner";
import { ErrorState } from "@/components/common/ErrorState";

export function ScheduleEditPage() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const { data, isLoading, error, refetch } = useSchedule(id);
  const mutation = useUpdateSchedule(id!);

  if (isLoading) {
    return <div className="flex items-center gap-2 text-muted-foreground"><LoadingSpinner /> Loading…</div>;
  }
  if (error || !data) {
    return <ErrorState description={(error as { message?: string })?.message} onRetry={() => refetch()} />;
  }

  return (
    <div>
      <PageHeader title={`Edit · ${data.name}`} description="Update schedule configuration." />
      <ScheduleForm
        initial={data}
        submitLabel="Save changes"
        submitting={mutation.isPending}
        onSubmit={async (body) => {
          await mutation.mutateAsync(body);
          navigate("/schedules");
        }}
      />
    </div>
  );
}
