import { useEffect, useMemo, useRef } from "react";
import { useForm, useWatch, type Control, type Resolver } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import type { TaskDefinition } from "@/features/tasks/types";
import { useNavigate } from "react-router-dom";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Textarea } from "@/components/ui/textarea";
import { Button } from "@/components/ui/button";
import { LoadingSpinner } from "@/components/common/LoadingSpinner";
import { ErrorState } from "@/components/common/ErrorState";
import { useTasks } from "@/features/tasks/hooks/useTasks";
import { TaskSelector } from "./TaskSelector";
import { TaskParameterFields } from "./TaskParameterFields";
import { ScheduleTypeSelector } from "./ScheduleTypeSelector";
import { OneTimeFields } from "./OneTimeFields";
import { IntervalFields } from "./IntervalFields";
import { WeeklyFields } from "./WeeklyFields";
import { CronField } from "./CronField";
import { buildScheduleSchema, type ScheduleFormValues } from "../schemas/scheduleSchema";
import type { SaveScheduleRequest, Schedule } from "../types";

interface Props {
  initial?: Schedule;
  submitLabel: string;
  onSubmit: (body: SaveScheduleRequest) => Promise<unknown>;
  submitting?: boolean;
}

function toLocalInputValue(iso?: string | null): string {
  if (!iso) return "";
  const d = new Date(iso);
  const pad = (n: number) => String(n).padStart(2, "0");
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
}

function fromLocalInputValue(value: string): string | undefined {
  if (!value) return undefined;
  return new Date(value).toISOString();
}

const defaultValues = (s?: Schedule): ScheduleFormValues => ({
  name: s?.name ?? "",
  description: s?.description ?? "",
  taskTypeId: s?.taskTypeId ?? "",
  type: s?.type ?? "INTERVAL",
  oneTimeAt: toLocalInputValue(s?.oneTimeAt),
  intervalSeconds: s?.intervalSeconds ?? ("" as unknown as number),
  weeklyDays: s?.weeklyDays ?? "",
  weeklyTime: s?.weeklyTime ? s.weeklyTime.substring(0, 5) : "",
  cronExpression: s?.cronExpression ?? "",
  timezone: s?.timezone ?? Intl.DateTimeFormat().resolvedOptions().timeZone ?? "UTC",
  startAt: toLocalInputValue(s?.startAt),
  endAt: toLocalInputValue(s?.endAt),
  enabled: s?.enabled ?? true,
  parameters: s?.parameters ?? {},
});

export function ScheduleForm({ initial, submitLabel, onSubmit, submitting }: Props) {
  const navigate = useNavigate();
  const { data: tasks, isLoading: tasksLoading, error: tasksError, refetch } = useTasks();

  const taskRef = useRef<TaskDefinition | undefined>(undefined);
  const dynamicResolver: Resolver<ScheduleFormValues> = (values, ctx, opts) =>
    zodResolver(buildScheduleSchema(taskRef.current))(values, ctx, opts);

  const form = useForm<ScheduleFormValues>({
    defaultValues: defaultValues(initial),
    resolver: dynamicResolver,
    mode: "onBlur",
  });

  const control = form.control as unknown as Control<any>;
  const taskId = useWatch({ control: form.control, name: "taskTypeId" });
  const type = useWatch({ control: form.control, name: "type" });
  const selectedTask = useMemo(
    () => tasks?.find((t) => t.id === taskId),
    [tasks, taskId]
  );

  useEffect(() => {
    taskRef.current = selectedTask;
    if (selectedTask && !initial) {
      const next: Record<string, string> = {};
      for (const p of selectedTask.parameters) {
        next[p.name] = p.defaultValue ?? "";
      }
      form.setValue("parameters", next, { shouldDirty: false });
    }
  }, [selectedTask, form, initial]);

  useEffect(() => {
    const opts = { shouldDirty: false, shouldValidate: false } as const;
    if (type !== "ONE_TIME") form.setValue("oneTimeAt", "", opts);
    if (type !== "INTERVAL") form.setValue("intervalSeconds", "" as unknown as number, opts);
    if (type !== "WEEKLY") {
      form.setValue("weeklyDays", "", opts);
      form.setValue("weeklyTime", "", opts);
    }
    if (type !== "CRON") form.setValue("cronExpression", "", opts);
  }, [type, form]);

  const handleSubmit = form.handleSubmit(async (values) => {
    const body: SaveScheduleRequest = {
      name: values.name,
      description: values.description || undefined,
      taskTypeId: values.taskTypeId,
      type: values.type,
      oneTimeAt: values.type === "ONE_TIME" ? fromLocalInputValue(values.oneTimeAt ?? "") : null,
      intervalSeconds: values.type === "INTERVAL" ? Number(values.intervalSeconds) : null,
      weeklyDays: values.type === "WEEKLY" ? values.weeklyDays : null,
      weeklyTime: values.type === "WEEKLY" ? values.weeklyTime : null,
      cronExpression: values.type === "CRON" ? values.cronExpression : null,
      timezone: values.timezone || "UTC",
      startAt: values.startAt ? fromLocalInputValue(values.startAt) : null,
      endAt: values.endAt ? fromLocalInputValue(values.endAt) : null,
      enabled: values.enabled,
      parameters: values.parameters as Record<string, string>,
    };
    await onSubmit(body);
  });

  if (tasksLoading) {
    return (
      <div className="flex items-center gap-2 text-muted-foreground">
        <LoadingSpinner /> Loading tasks…
      </div>
    );
  }
  if (tasksError || !tasks) {
    return <ErrorState description="Could not load tasks" onRetry={() => refetch()} />;
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-6">
      <Card>
        <CardHeader>
          <CardTitle>Basic info</CardTitle>
          <CardDescription>Name and task to execute.</CardDescription>
        </CardHeader>
        <CardContent className="space-y-4">
          <div className="space-y-1">
            <Label htmlFor="name">Name</Label>
            <Input id="name" {...form.register("name")} />
            {form.formState.errors.name && (
              <p className="text-xs text-destructive">{form.formState.errors.name.message}</p>
            )}
          </div>
          <div className="space-y-1">
            <Label htmlFor="description">Description</Label>
            <Textarea id="description" rows={2} {...form.register("description")} />
          </div>
          <div className="space-y-1">
            <Label>Task</Label>
            <TaskSelector control={control} tasks={tasks} disabled={!!initial} />
          </div>
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle>Schedule</CardTitle>
          <CardDescription>Choose how often the task should run.</CardDescription>
        </CardHeader>
        <CardContent className="space-y-4">
          <ScheduleTypeSelector control={control} />
          <div>
            {type === "ONE_TIME" && <OneTimeFields control={control} />}
            {type === "INTERVAL" && <IntervalFields control={control} />}
            {type === "WEEKLY" && <WeeklyFields control={control} />}
            {type === "CRON" && <CronField control={control} />}
          </div>
          <div className="grid sm:grid-cols-2 gap-4">
            <div className="space-y-1">
              <Label htmlFor="timezone">Timezone</Label>
              <Input id="timezone" {...form.register("timezone")} />
            </div>
            <div className="space-y-1">
              <Label className="flex items-center gap-2">
                <input type="checkbox" {...form.register("enabled")} className="h-4 w-4" />
                Enabled
              </Label>
            </div>
          </div>
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle>Task parameters</CardTitle>
          <CardDescription>Specific to the selected task.</CardDescription>
        </CardHeader>
        <CardContent>
          <TaskParameterFields control={control} task={selectedTask} />
        </CardContent>
      </Card>

      <div className="flex justify-end gap-2">
        <Button type="button" variant="outline" onClick={() => navigate(-1)}>
          Cancel
        </Button>
        <Button type="submit" disabled={submitting}>
          {submitting && <LoadingSpinner className="mr-2" />}
          {submitLabel}
        </Button>
      </div>
    </form>
  );
}
