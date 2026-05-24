export type ScheduleType = "ONE_TIME" | "INTERVAL" | "WEEKLY" | "CRON";
export type ScheduleStatus = "ACTIVE" | "PAUSED" | "COMPLETED" | "ERROR";
export type RunOutcome = "SUCCESS" | "FAILED";

export interface Schedule {
  id: string;
  name: string;
  description?: string;
  taskTypeId: string;
  type: ScheduleType;
  oneTimeAt?: string | null;
  intervalSeconds?: number | null;
  weeklyDays?: string | null;
  weeklyTime?: string | null;
  cronExpression?: string | null;
  timezone: string;
  startAt?: string | null;
  endAt?: string | null;
  enabled: boolean;
  status: ScheduleStatus;
  parameters: Record<string, string>;
  nextFireTime?: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface SaveScheduleRequest {
  name: string;
  description?: string;
  taskTypeId: string;
  type: ScheduleType;
  oneTimeAt?: string | null;
  intervalSeconds?: number | null;
  weeklyDays?: string | null;
  weeklyTime?: string | null;
  cronExpression?: string | null;
  timezone?: string;
  startAt?: string | null;
  endAt?: string | null;
  enabled?: boolean;
  parameters?: Record<string, string>;
}

export interface ScheduleRun {
  id: string;
  scheduleId: string;
  firedAt: string;
  finishedAt?: string | null;
  outcome: RunOutcome;
  message?: string;
}

export interface PagedResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}
