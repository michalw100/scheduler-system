import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { scheduleApi } from "../api/scheduleApi";
import type { SaveScheduleRequest, Schedule, ScheduleStatus } from "../types";
import { toast } from "@/hooks/useToast";
import type { ApiError } from "@/lib/axios";

export const SCHEDULES_ROOT_KEY = ["schedules"] as const;
export const SCHEDULES_LIST_KEY = ["schedules", "list"] as const;

export const schedulesQueryKey = (params?: { page?: number; size?: number; taskTypeId?: string; status?: ScheduleStatus }) =>
  [...SCHEDULES_LIST_KEY, params ?? {}] as const;

export const scheduleQueryKey = (id: string) => ["schedules", "detail", id] as const;
export const scheduleRunsQueryKey = (id: string, page: number) => ["schedules", "runs", id, page] as const;

export function useSchedules(params?: { page?: number; size?: number; taskTypeId?: string; status?: ScheduleStatus }) {
  return useQuery({
    queryKey: schedulesQueryKey(params),
    queryFn: () => scheduleApi.list(params),
  });
}

export function useSchedule(id: string | undefined) {
  return useQuery({
    queryKey: scheduleQueryKey(id ?? "none"),
    queryFn: () => scheduleApi.get(id!),
    enabled: !!id,
  });
}

export function useScheduleRuns(id: string | undefined, page = 0) {
  return useQuery({
    queryKey: scheduleRunsQueryKey(id ?? "none", page),
    queryFn: () => scheduleApi.runs(id!, page, 20),
    enabled: !!id,
  });
}

function handleError(error: unknown, fallback: string) {
  const e = error as ApiError;
  const detail = e?.errors?.map((v) => `${v.field}: ${v.message}`).join("\n");
  toast({
    title: e?.message ?? fallback,
    description: detail,
    variant: "destructive",
  });
}

export function useCreateSchedule() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: SaveScheduleRequest) => scheduleApi.create(body),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: SCHEDULES_ROOT_KEY });
      toast({ title: "Schedule created" });
    },
    onError: (e) => handleError(e, "Failed to create schedule"),
  });
}

export function useUpdateSchedule(id: string) {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (body: SaveScheduleRequest) => scheduleApi.update(id, body),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: SCHEDULES_ROOT_KEY });
      toast({ title: "Schedule updated" });
    },
    onError: (e) => handleError(e, "Failed to update schedule"),
  });
}

export function useDeleteSchedule() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (id: string) => scheduleApi.remove(id),
    onMutate: async (id) => {
      await qc.cancelQueries({ queryKey: SCHEDULES_LIST_KEY });
      const previous = qc.getQueriesData<{ content: Schedule[] }>({ queryKey: SCHEDULES_LIST_KEY });
      qc.setQueriesData<{ content: Schedule[] } | undefined>(
        { queryKey: SCHEDULES_LIST_KEY },
        (old) => (old ? { ...old, content: old.content.filter((s) => s.id !== id) } : old)
      );
      return { previous };
    },
    onError: (e, _id, ctx) => {
      ctx?.previous.forEach(([key, data]) => qc.setQueryData(key, data));
      handleError(e, "Failed to delete schedule");
    },
    onSuccess: () => toast({ title: "Schedule deleted" }),
    onSettled: () => qc.invalidateQueries({ queryKey: SCHEDULES_ROOT_KEY }),
  });
}

export function useScheduleAction() {
  const qc = useQueryClient();
  const refresh = () => qc.invalidateQueries({ queryKey: SCHEDULES_ROOT_KEY });

  const pause = useMutation({
    mutationFn: (id: string) => scheduleApi.pause(id),
    onSuccess: () => { refresh(); toast({ title: "Schedule paused" }); },
    onError: (e) => handleError(e, "Failed to pause"),
  });
  const resume = useMutation({
    mutationFn: (id: string) => scheduleApi.resume(id),
    onSuccess: () => { refresh(); toast({ title: "Schedule resumed" }); },
    onError: (e) => handleError(e, "Failed to resume"),
  });
  const trigger = useMutation({
    mutationFn: (id: string) => scheduleApi.trigger(id),
    onSuccess: () => { refresh(); toast({ title: "Triggered" }); },
    onError: (e) => handleError(e, "Failed to trigger"),
  });

  return { pause, resume, trigger };
}
