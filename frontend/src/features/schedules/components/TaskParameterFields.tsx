import type { ChangeEventHandler, Ref } from "react";
import { Controller, type Control } from "react-hook-form";
import { Input } from "@/components/ui/input";
import { Textarea } from "@/components/ui/textarea";
import { Label } from "@/components/ui/label";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import type { TaskDefinition, TaskParameter } from "@/features/tasks/types";

interface FieldLike {
  value: string;
  onChange: (...event: unknown[]) => void;
  onBlur: () => void;
  name: string;
  ref: Ref<HTMLInputElement | HTMLTextAreaElement>;
}

interface Props {
  control: Control<any>;
  task?: TaskDefinition;
}

export function TaskParameterFields({ control, task }: Props) {
  if (!task) {
    return (
      <p className="text-sm text-muted-foreground">
        Select a task to configure its parameters.
      </p>
    );
  }
  if (task.parameters.length === 0) {
    return <p className="text-sm text-muted-foreground">This task has no parameters.</p>;
  }
  return (
    <div className="grid gap-4">
      {task.parameters.map((p) => (
        <ParameterField key={p.name} control={control} param={p} />
      ))}
    </div>
  );
}

function ParameterField({ control, param }: { control: Control<any>; param: TaskParameter }) {
  const fieldName = `parameters.${param.name}`;
  return (
    <Controller
      control={control}
      name={fieldName}
      defaultValue={param.defaultValue ?? ""}
      render={({ field, fieldState }) => (
        <div className="space-y-1">
          <Label htmlFor={fieldName}>
            {param.displayName}
            {param.required && <span className="text-destructive ml-0.5">*</span>}
          </Label>
          {renderControl(param, field as unknown as FieldLike, fieldName)}
          {param.description && !fieldState.error && (
            <p className="text-xs text-muted-foreground">{param.description}</p>
          )}
          {fieldState.error && (
            <p className="text-xs text-destructive">{fieldState.error.message}</p>
          )}
        </div>
      )}
    />
  );
}

function renderControl(p: TaskParameter, field: FieldLike, id: string) {
  const value = field.value ?? "";
  const inputChange = field.onChange as unknown as ChangeEventHandler<HTMLInputElement>;
  const textareaChange = field.onChange as unknown as ChangeEventHandler<HTMLTextAreaElement>;
  switch (p.type) {
    case "TEXT":
      return (
        <Textarea
          id={id}
          name={field.name}
          ref={field.ref as Ref<HTMLTextAreaElement>}
          value={value}
          onChange={textareaChange}
          onBlur={field.onBlur}
          rows={4}
        />
      );
    case "INTEGER":
      return (
        <Input
          id={id}
          name={field.name}
          ref={field.ref as Ref<HTMLInputElement>}
          value={value}
          onChange={inputChange}
          onBlur={field.onBlur}
          type="number"
          step={1}
        />
      );
    case "EMAIL":
      return (
        <Input
          id={id}
          name={field.name}
          ref={field.ref as Ref<HTMLInputElement>}
          value={value}
          onChange={inputChange}
          onBlur={field.onBlur}
          type="email"
        />
      );
    case "BOOLEAN":
      return (
        <Select value={value} onValueChange={(v) => field.onChange(v)}>
          <SelectTrigger>
            <SelectValue placeholder="Select..." />
          </SelectTrigger>
          <SelectContent>
            <SelectItem value="true">true</SelectItem>
            <SelectItem value="false">false</SelectItem>
          </SelectContent>
        </Select>
      );
    default:
      return (
        <Input
          id={id}
          name={field.name}
          ref={field.ref as Ref<HTMLInputElement>}
          value={value}
          onChange={inputChange}
          onBlur={field.onBlur}
        />
      );
  }
}
