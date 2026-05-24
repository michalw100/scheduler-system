import { useSyncExternalStore } from "react";

type Variant = "default" | "destructive";

export interface ToastMessage {
  id: string;
  title?: string;
  description?: string;
  variant?: Variant;
  duration?: number;
  open?: boolean;
  onOpenChange?: (open: boolean) => void;
}

let toasts: ToastMessage[] = [];
const listeners = new Set<() => void>();

function emit() {
  listeners.forEach((l) => l());
}

function generateId() {
  return Math.random().toString(36).slice(2, 10);
}

export function toast(message: Omit<ToastMessage, "id" | "open" | "onOpenChange">) {
  const id = generateId();
  const duration = message.duration ?? 4000;
  const item: ToastMessage = {
    id,
    open: true,
    onOpenChange: (open) => {
      if (!open) dismiss(id);
    },
    ...message,
  };
  toasts = [item, ...toasts].slice(0, 5);
  emit();
  if (duration > 0) {
    setTimeout(() => dismiss(id), duration);
  }
  return id;
}

export function dismiss(id: string) {
  toasts = toasts.filter((t) => t.id !== id);
  emit();
}

function subscribe(listener: () => void) {
  listeners.add(listener);
  return () => listeners.delete(listener);
}

function getSnapshot() {
  return toasts;
}

export function useToast() {
  const items = useSyncExternalStore(subscribe, getSnapshot, getSnapshot);
  return { toasts: items, toast, dismiss };
}
