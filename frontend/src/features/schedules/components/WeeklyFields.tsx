import { Controller, type Control } from "react-hook-form";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { cn } from "@/lib/utils";

const DAYS = ["MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN"] as const;

export function WeeklyFields({ control }: { control: Control<any> }) {
  return (
    <div className="space-y-4">
      <Controller
        control={control}
        name="weeklyDays"
        render={({ field, fieldState }) => {
          const selected = new Set((field.value ?? "").split(",").filter(Boolean));
          const toggle = (day: string) => {
            const next = new Set(selected);
            next.has(day) ? next.delete(day) : next.add(day);
            field.onChange(Array.from(next).join(","));
          };
          return (
            <div className="space-y-1">
              <Label>Days of week</Label>
              <div className="flex flex-wrap gap-2">
                {DAYS.map((d) => {
                  const active = selected.has(d);
                  return (
                    <button
                      type="button"
                      key={d}
                      onClick={() => toggle(d)}
                      className={cn(
                        "rounded-md border px-3 py-1.5 text-xs font-medium transition",
                        active
                          ? "bg-primary text-primary-foreground border-primary"
                          : "bg-background hover:bg-accent"
                      )}
                    >
                      {d}
                    </button>
                  );
                })}
              </div>
              {fieldState.error && (
                <p className="text-xs text-destructive">{fieldState.error.message}</p>
              )}
            </div>
          );
        }}
      />
      <Controller
        control={control}
        name="weeklyTime"
        render={({ field, fieldState }) => (
          <div className="space-y-1">
            <Label htmlFor="weeklyTime">Time of day</Label>
            <Input id="weeklyTime" type="time" {...field} value={field.value ?? ""} />
            {fieldState.error && (
              <p className="text-xs text-destructive">{fieldState.error.message}</p>
            )}
          </div>
        )}
      />
    </div>
  );
}
