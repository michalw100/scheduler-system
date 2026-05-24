import { Controller, type Control } from "react-hook-form";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import type { TaskDefinition } from "@/features/tasks/types";

interface Props {
  control: Control<any>;
  tasks: TaskDefinition[];
  disabled?: boolean;
}

export function TaskSelector({ control, tasks, disabled }: Props) {
  return (
    <Controller
      control={control}
      name="taskTypeId"
      render={({ field, fieldState }) => (
        <div className="space-y-1">
          <Select value={field.value} onValueChange={field.onChange} disabled={disabled}>
            <SelectTrigger>
              <SelectValue placeholder="Select a task..." />
            </SelectTrigger>
            <SelectContent>
              {tasks.map((t) => (
                <SelectItem key={t.id} value={t.id}>
                  {t.displayName}
                </SelectItem>
              ))}
            </SelectContent>
          </Select>
          {fieldState.error && (
            <p className="text-xs text-destructive">{fieldState.error.message}</p>
          )}
        </div>
      )}
    />
  );
}
