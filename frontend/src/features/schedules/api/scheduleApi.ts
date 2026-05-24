import { apiClient } from "@/lib/axios";
import type { PagedResponse, SaveScheduleRequest, Schedule, ScheduleRun, ScheduleStatus } from "../types";

interface ListParams {
  page?: number;
  size?: number;
  taskTypeId?: string;
  status?: ScheduleStatus;
}

export const scheduleApi = {
  list: async (params: ListParams = {}): Promise<PagedResponse<Schedule>> => {
    const res = await apiClient.get<PagedResponse<Schedule>>("/schedules", { params });
    return res.data;
  },
  get: async (id: string): Promise<Schedule> => {
    const res = await apiClient.get<Schedule>(`/schedules/${id}`);
    return res.data;
  },
  create: async (body: SaveScheduleRequest): Promise<Schedule> => {
    const res = await apiClient.post<Schedule>("/schedules", body);
    return res.data;
  },
  update: async (id: string, body: SaveScheduleRequest): Promise<Schedule> => {
    const res = await apiClient.put<Schedule>(`/schedules/${id}`, body);
    return res.data;
  },
  remove: async (id: string): Promise<void> => {
    await apiClient.delete(`/schedules/${id}`);
  },
  pause: async (id: string): Promise<Schedule> => {
    const res = await apiClient.post<Schedule>(`/schedules/${id}/pause`);
    return res.data;
  },
  resume: async (id: string): Promise<Schedule> => {
    const res = await apiClient.post<Schedule>(`/schedules/${id}/resume`);
    return res.data;
  },
  trigger: async (id: string): Promise<void> => {
    await apiClient.post(`/schedules/${id}/trigger`);
  },
  runs: async (id: string, page = 0, size = 20): Promise<PagedResponse<ScheduleRun>> => {
    const res = await apiClient.get<PagedResponse<ScheduleRun>>(`/schedules/${id}/runs`, {
      params: { page, size },
    });
    return res.data;
  },
};
