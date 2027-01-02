import type { MuscleGroup } from "@/lib/api/types";

export type ExerciseFilterValues = {
  muscleGroup?: MuscleGroup;
  active?: boolean;
};

/** Lê os filtros da URL (?muscleGroup=&active=). Lixo na URL é ignorado. */
export function readFilters(params: { get(name: string): string | null }): ExerciseFilterValues {
  throw new Error(`F13, passo 1 (${params.get("muscleGroup")})`);
}
