import axios from "axios";

export const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL ?? "/api",
  timeout: 15_000,
  headers: { "Content-Type": "application/json" },
});

export interface ApiError {
  status: number;
  code: string;
  message: string;
  timestamp: string;
  errors?: Array<{ field: string; message: string }>;
}

apiClient.interceptors.response.use(
  (res) => res,
  (error) => {
    if (error.response?.data) {
      return Promise.reject(error.response.data as ApiError);
    }
    return Promise.reject({
      status: 0,
      code: "NETWORK_ERROR",
      message: error.message || "Network error",
      timestamp: new Date().toISOString(),
    } as ApiError);
  }
);
