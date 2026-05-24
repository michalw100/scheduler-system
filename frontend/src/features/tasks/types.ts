export type TaskParameterType = "STRING" | "TEXT" | "INTEGER" | "BOOLEAN" | "EMAIL";

export interface TaskParameter {
  name: string;
  displayName: string;
  type: TaskParameterType;
  required: boolean;
  description?: string;
  defaultValue?: string;
}

export interface TaskDefinition {
  id: string;
  displayName: string;
  description?: string;
  parameters: TaskParameter[];
}
