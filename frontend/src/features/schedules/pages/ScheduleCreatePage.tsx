import { useNavigate } from "react-router-dom";
import { PageHeader } from "@/components/common/PageHeader";
import { ScheduleForm } from "../components/ScheduleForm";
import { useCreateSchedule } from "../hooks/useSchedules";

export function ScheduleCreatePage() {
  const navigate = useNavigate();
  const mutation = useCreateSchedule();

  return (
    <div>
      <PageHeader title="New schedule" description="Create a new scheduled task." />
      <ScheduleForm
        submitLabel="Create"
        submitting={mutation.isPending}
        onSubmit={async (body) => {
          const created = await mutation.mutateAsync(body);
          navigate(`/schedules/${created.id}/edit`);
        }}
      />
    </div>
  );
}
