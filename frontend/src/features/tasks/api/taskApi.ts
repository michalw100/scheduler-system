import { apiClient } from "@/lib/axios";
import type { TaskDefinition } from "../types";

export const taskApi = {
  list: async (): Promise<TaskDefinition[]> => {
    const res = await apiClient.get<TaskDefinition[]>("/tasks");
    return res.data;
  },
};
