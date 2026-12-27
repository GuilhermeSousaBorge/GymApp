import { api } from "@/lib/api/client";
import { queryString } from "@/lib/api/query-string";
import type { CreateStudentInput, PageResponse, Student, StudentSummary, UpdateStudentInput } from "@/lib/api/types";

export const listStudents = ({ page, q, size }: { page: number; q: string; size?: number }) =>
  api<PageResponse<StudentSummary>>(`/api/students${queryString({ q, page, size })}`);

export const getStudent = (id: string) => api<Student>(`/api/students/${id}`);

export const createStudent = (input: CreateStudentInput) =>
  api<Student>("/api/students", { method: "POST", body: input });

export const updateStudent = (id: string, input: UpdateStudentInput) =>
  api<Student>(`/api/students/${id}`, { method: "PUT", body: input });

/** instructorId null desliga o aluno do instrutor. */
export const assignInstructor = (id: string, instructorId: string | null) =>
  api<Student>(`/api/students/${id}/instructor`, { method: "PUT", body: { instructorId } });

export const deactivateStudent = (id: string) =>
  api<void>(`/api/students/${id}/deactivate`, { method: "POST" });

export const reactivateStudent = (id: string) => api<void>(`/api/students/${id}/reactivate`, { method: "POST" });
