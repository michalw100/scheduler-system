import { Controller, type Control } from "react-hook-form";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";

export function OneTimeFields({ control }: { control: Control<any> }) {
  return (
    <Controller
      control={control}
      name="oneTimeAt"
      render={({ field, fieldState }) => (
        <div className="space-y-1">
          <Label htmlFor="oneTimeAt">Run at</Label>
          <Input
            id="oneTimeAt"
            type="datetime-local"
            {...field}
            value={field.value ?? ""}
          />
          <p className="text-xs text-muted-foreground">Local time; converted to UTC on submit.</p>
          {fieldState.error && (
            <p className="text-xs text-destructive">{fieldState.error.message}</p>
          )}
        </div>
      )}
    />
  );
}
