import { createBrowserRouter, Navigate } from "react-router-dom";
import { AppLayout } from "@/layouts/AppLayout";
import { SchedulesListPage } from "@/features/schedules/pages/SchedulesListPage";
import { ScheduleCreatePage } from "@/features/schedules/pages/ScheduleCreatePage";
import { ScheduleEditPage } from "@/features/schedules/pages/ScheduleEditPage";
import { ScheduleRunsPage } from "@/features/schedules/pages/ScheduleRunsPage";

export const router = createBrowserRouter([
  {
    path: "/",
    element: <AppLayout />,
    children: [
      { index: true, element: <Navigate to="/schedules" replace /> },
      { path: "schedules", element: <SchedulesListPage /> },
      { path: "schedules/new", element: <ScheduleCreatePage /> },
      { path: "schedules/:id/edit", element: <ScheduleEditPage /> },
      { path: "schedules/:id/runs", element: <ScheduleRunsPage /> },
    ],
  },
]);
