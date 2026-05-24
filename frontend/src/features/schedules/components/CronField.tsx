import { Controller, type Control } from "react-hook-form";
import cronstrue from "cronstrue";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";

export function CronField({ control }: { control: Control<any> }) {
  return (
    <Controller
      control={control}
      name="cronExpression"
      render={({ field, fieldState }) => {
        let humanized: string | null = null;
        let humanError: string | null = null;
        if (field.value) {
          try {
            humanized = cronstrue.toString(field.value);
          } catch (e) {
            humanError = (e as Error).message;
          }
        }
        return (
          <div className="space-y-1">
            <Label htmlFor="cronExpression">Cron expression</Label>
            <Input
              id="cronExpression"
              placeholder="0 0/5 * * * ?"
              {...field}
              value={field.value ?? ""}
            />
            <p className="text-xs text-muted-foreground">
              Quartz cron, 7 fields (seconds minute hour day month dayOfWeek [year])
            </p>
            {humanized && <p className="text-xs text-emerald-600">{humanized}</p>}
            {humanError && <p className="text-xs text-amber-600">{humanError}</p>}
            {fieldState.error && (
              <p className="text-xs text-destructive">{fieldState.error.message}</p>
            )}
          </div>
        );
      }}
    />
  );
}
