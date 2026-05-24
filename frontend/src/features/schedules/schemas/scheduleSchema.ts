import { z } from "zod";
import type { TaskDefinition } from "@/features/tasks/types";

const SCHEDULE_TYPES = ["ONE_TIME", "INTERVAL", "WEEKLY", "CRON"] as const;

const parameterSchemaFor = (def?: TaskDefinition) => {
  if (!def) return z.record(z.string());
  const shape: Record<string, z.ZodTypeAny> = {};
  for (const p of def.parameters) {
    let base: z.ZodString;
    switch (p.type) {
      case "INTEGER":
        base = z.string().regex(/^-?\d+$/, "Must be an integer");
        break;
      case "EMAIL":
        base = z.string().email("Invalid email");
        break;
      case "BOOLEAN":
        shape[p.name] = p.required
          ? z.enum(["true", "false"], { message: "Required" })
          : z.union([z.enum(["true", "false"]), z.literal(""), z.undefined()]);
        continue;
      default:
        base = z.string();
    }
    shape[p.name] = p.required
      ? base.min(1, "Required")
      : z.union([base, z.literal(""), z.undefined()]);
  }
  return z.object(shape).passthrough();
};

export const buildScheduleSchema = (taskDef?: TaskDefinition) =>
  z
    .object({
      name: z.string().min(1, "Required").max(120),
      description: z.string().max(500).optional().or(z.literal("")),
      taskTypeId: z.string().min(1, "Required"),
      type: z.enum(SCHEDULE_TYPES),
      oneTimeAt: z.string().optional().or(z.literal("")),
      intervalSeconds: z.union([z.coerce.number().int().min(1), z.literal("")]).optional(),
      weeklyDays: z.string().optional().or(z.literal("")),
      weeklyTime: z.string().optional().or(z.literal("")),
      cronExpression: z.string().optional().or(z.literal("")),
      timezone: z.string().default("UTC"),
      startAt: z.string().optional().or(z.literal("")),
      endAt: z.string().optional().or(z.literal("")),
      enabled: z.boolean().default(true),
      parameters: parameterSchemaFor(taskDef),
    })
    .superRefine((data, ctx) => {
      switch (data.type) {
        case "ONE_TIME":
          if (!data.oneTimeAt)
            ctx.addIssue({ code: "custom", path: ["oneTimeAt"], message: "Required" });
          break;
        case "INTERVAL":
          if (!data.intervalSeconds || Number(data.intervalSeconds) < 1)
            ctx.addIssue({ code: "custom", path: ["intervalSeconds"], message: "Must be >= 1" });
          break;
        case "WEEKLY":
          if (!data.weeklyDays)
            ctx.addIssue({ code: "custom", path: ["weeklyDays"], message: "At least one day" });
          if (!data.weeklyTime)
            ctx.addIssue({ code: "custom", path: ["weeklyTime"], message: "Required" });
          break;
        case "CRON":
          if (!data.cronExpression)
            ctx.addIssue({ code: "custom", path: ["cronExpression"], message: "Required" });
          break;
      }
    });

export type ScheduleFormValues = z.infer<ReturnType<typeof buildScheduleSchema>>;
