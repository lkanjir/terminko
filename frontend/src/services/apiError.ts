import { isAxiosError } from "axios";

export function apiErrorMessage(error: unknown, fallback: string) {
  if (isAxiosError<{ message?: string; fieldErrors?: Record<string, string> }>(error)) {
    const data = error.response?.data;
    return Object.values(data?.fieldErrors ?? {}).join(" ") || data?.message || fallback;
  }
  return fallback;
}
