import type { MuscleGroup } from "@/lib/api/types";
import { MUSCLE_GROUP_LABEL } from "./labels";

export type ExerciseFilterValues = {
  muscleGroup?: MuscleGroup;
  active?: boolean;
};


/** Lê os filtros da URL (?muscleGroup=&active=). Lixo na URL é ignorado. */
export function readFilters(params: { get(name: string): string | null }): ExerciseFilterValues {

  const muscleGroup = params.get("muscleGroup") ?? ""
  const active = params.get("active") ?? ""
  return{
    muscleGroup: Object.hasOwn(MUSCLE_GROUP_LABEL, muscleGroup) ? (muscleGroup as MuscleGroup) : undefined,
    active: active === "true" || active === "false" ? active === "true" : undefined
  }
}
