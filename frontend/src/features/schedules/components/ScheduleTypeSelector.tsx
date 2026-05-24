import { Controller, type Control } from "react-hook-form";
import { Tabs, TabsList, TabsTrigger } from "@/components/ui/tabs";

const TYPES: Array<{ value: "ONE_TIME" | "INTERVAL" | "WEEKLY" | "CRON"; label: string }> = [
  { value: "ONE_TIME", label: "One-time" },
  { value: "INTERVAL", label: "Interval" },
  { value: "WEEKLY", label: "Weekly" },
  { value: "CRON", label: "Cron" },
];

export function ScheduleTypeSelector({ control }: { control: Control<any> }) {
  return (
    <Controller
      control={control}
      name="type"
      render={({ field }) => (
        <Tabs value={field.value} onValueChange={field.onChange}>
          <TabsList className="grid grid-cols-4 w-full">
            {TYPES.map((t) => (
              <TabsTrigger key={t.value} value={t.value}>
                {t.label}
              </TabsTrigger>
            ))}
          </TabsList>
        </Tabs>
      )}
    />
  );
}
