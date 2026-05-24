import { Link, useNavigate } from "react-router-dom";
import { Pause, Play, Zap, Pencil, Trash2, History } from "lucide-react";
import { format } from "date-fns";
import { DataTable, type Column } from "@/components/common/DataTable";
import { StatusBadge } from "@/components/common/StatusBadge";
import { Button } from "@/components/ui/button";
import { useScheduleAction } from "../hooks/useSchedules";
import type { Schedule } from "../types";

interface Props {
  rows: Schedule[];
  loading: boolean;
  onDelete: (s: Schedule) => void;
}

const fmt = (iso?: string | null) => (iso ? format(new Date(iso), "yyyy-MM-dd HH:mm") : "—");

export function ScheduleTable({ rows, loading, onDelete }: Props) {
  const navigate = useNavigate();
  const { pause, resume, trigger } = useScheduleAction();

  const columns: Column<Schedule>[] = [
    {
      key: "name",
      header: "Name",
      cell: (s) => (
        <div>
          <div className="font-medium">{s.name}</div>
          <div className="text-xs text-muted-foreground">{s.taskTypeId}</div>
        </div>
      ),
    },
    { key: "type", header: "Type", cell: (s) => <span className="text-xs">{s.type}</span> },
    { key: "status", header: "Status", cell: (s) => <StatusBadge status={s.status} /> },
    { key: "next", header: "Next run", cell: (s) => <span className="text-xs">{fmt(s.nextFireTime)}</span> },
    { key: "created", header: "Created", cell: (s) => <span className="text-xs">{fmt(s.createdAt)}</span> },
    {
      key: "actions",
      header: "",
      className: "text-right w-[1%] whitespace-nowrap",
      cell: (s) => (
        <div className="flex justify-end gap-1">
          {s.status === "ACTIVE" && (
            <Button size="icon" variant="ghost" title="Pause" onClick={() => pause.mutate(s.id)}>
              <Pause className="h-4 w-4" />
            </Button>
          )}
          {s.status === "PAUSED" && (
            <Button size="icon" variant="ghost" title="Resume" onClick={() => resume.mutate(s.id)}>
              <Play className="h-4 w-4" />
            </Button>
          )}
          {s.status === "ACTIVE" && (
            <Button size="icon" variant="ghost" title="Trigger now" onClick={() => trigger.mutate(s.id)}>
              <Zap className="h-4 w-4" />
            </Button>
          )}
          <Button size="icon" variant="ghost" title="Run history" asChild>
            <Link to={`/schedules/${s.id}/runs`}>
              <History className="h-4 w-4" />
            </Link>
          </Button>
          <Button
            size="icon"
            variant="ghost"
            title="Edit"
            onClick={() => navigate(`/schedules/${s.id}/edit`)}
          >
            <Pencil className="h-4 w-4" />
          </Button>
          <Button
            size="icon"
            variant="ghost"
            title="Delete"
            onClick={() => onDelete(s)}
            className="text-destructive hover:text-destructive"
          >
            <Trash2 className="h-4 w-4" />
          </Button>
        </div>
      ),
    },
  ];

  return <DataTable columns={columns} rows={rows} rowKey={(s) => s.id} loading={loading} />;
}
