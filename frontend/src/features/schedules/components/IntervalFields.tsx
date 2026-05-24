import { Controller, type Control } from "react-hook-form";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";

export function IntervalFields({ control }: { control: Control<any> }) {
  return (
    <Controller
      control={control}
      name="intervalSeconds"
      render={({ field, fieldState }) => (
        <div className="space-y-1">
          <Label htmlFor="intervalSeconds">Interval (seconds)</Label>
          <Input
            id="intervalSeconds"
            type="number"
            min={1}
            placeholder="e.g. 60"
            {...field}
            value={field.value ?? ""}
          />
          <p className="text-xs text-muted-foreground">Repeats forever at the given interval.</p>
          {fieldState.error && (
            <p className="text-xs text-destructive">{fieldState.error.message}</p>
          )}
        </div>
      )}
    />
  );
}
