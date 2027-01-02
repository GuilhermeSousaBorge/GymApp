import { z } from "zod";

import { MUSCLE_GROUPS } from "./labels";

export const exerciseSchema = z.object({
  name: z.string().trim().min(1, "Informe o nome").max(120, "O nome pode ter no máximo 120 caracteres"),
  // o seletor começa vazio (""), então o campo entra como texto e sai como MuscleGroup
  muscleGroup: z.string().pipe(z.enum(MUSCLE_GROUPS, "Escolha o grupo muscular")),
  equipment: z.string().trim().max(80, "O equipamento pode ter no máximo 80 caracteres"),
  instructions: z.string().trim().max(1000, "As instruções podem ter no máximo 1000 caracteres"),
  videoUrl: z
    .string()
    .trim()
    .max(500, "O link pode ter no máximo 500 caracteres")
    .refine((url) => url === "" || url.startsWith("https://"), "O link precisa começar com https://"),
});

export type ExerciseFormInput = z.input<typeof exerciseSchema>;
export type ExerciseFormData = z.output<typeof exerciseSchema>;

/** Em que campo aparece cada erro de regra do backend. */
export const FIELD_BY_CODE = {
  INVALID_EXERCISE_NAME: "name",
  EXERCISE_ALREADY_EXISTS: "name",
  INVALID_MUSCLE_GROUP: "muscleGroup",
  INVALID_VIDEO_URL: "videoUrl",
} as const;
