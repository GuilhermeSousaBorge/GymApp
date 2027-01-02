import { api } from "@/lib/api/client";
import { queryString } from "@/lib/api/query-string";
import type { Exercise, ExerciseInput, MuscleGroup, PageResponse } from "@/lib/api/types";

type ListParams = {
  page: number;
  q: string;
  muscleGroup?: MuscleGroup;
  active?: boolean;
};

/** Os filtros são opcionais: o que vier undefined não entra na URL. */
export const listExercises = (params: ListParams) =>
  api<PageResponse<Exercise>>(`/api/exercises${queryString(params)}`);

export const getExercise = (id: string) => api<Exercise>(`/api/exercises/${id}`);

export const createExercise = (input: ExerciseInput) =>
  api<Exercise>("/api/exercises", { method: "POST", body: input });

export const updateExercise = (id: string, input: ExerciseInput) =>
  api<Exercise>(`/api/exercises/${id}`, { method: "PUT", body: input });

export const activateExercise = (id: string) => api<void>(`/api/exercises/${id}/activate`, { method: "POST" });

export const deactivateExercise = (id: string) => api<void>(`/api/exercises/${id}/deactivate`, { method: "POST" });
