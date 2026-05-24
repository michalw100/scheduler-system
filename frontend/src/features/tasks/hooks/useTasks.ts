import { useQuery } from "@tanstack/react-query";
import { taskApi } from "../api/taskApi";

export const tasksQueryKey = ["tasks"] as const;

export function useTasks() {
  return useQuery({
    queryKey: tasksQueryKey,
    queryFn: taskApi.list,
    staleTime: 5 * 60 * 1000,
  });
}
