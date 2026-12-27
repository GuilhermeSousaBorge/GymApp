import { api } from "@/lib/api/client";
import { queryString } from "@/lib/api/query-string";
import type { CreateInstructorInput, PageResponse, User } from "@/lib/api/types";

export const listInstructors = ({ page, q, size }: { page: number; q: string; size?: number }) =>
  api<PageResponse<User>>(`/api/instructors${queryString({ q, page, size })}`);

export const createInstructor = (input: CreateInstructorInput) =>
  api<User>("/api/instructors", { method: "POST", body: input });

export const deactivateInstructor = (id: string) =>
  api<void>(`/api/instructors/${id}/deactivate`, { method: "POST" });

export const reactivateInstructor = (id: string) =>
  api<void>(`/api/instructors/${id}/reactivate`, { method: "POST" });
