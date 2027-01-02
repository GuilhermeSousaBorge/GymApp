import type { MuscleGroup } from "@/lib/api/types";

/** Na ordem em que aparecem nos seletores. */
export const MUSCLE_GROUP_LABEL: Record<MuscleGroup, string> = {
  CHEST: "Peitoral",
  BACK: "Costas",
  SHOULDERS: "Ombros",
  BICEPS: "Bíceps",
  TRICEPS: "Tríceps",
  QUADRICEPS: "Quadríceps",
  HAMSTRINGS: "Posterior de coxa",
  GLUTES: "Glúteos",
  CALVES: "Panturrilha",
  CORE: "Abdômen e core",
  CARDIO: "Cardio",
};

export const MUSCLE_GROUPS = Object.keys(MUSCLE_GROUP_LABEL) as MuscleGroup[];
