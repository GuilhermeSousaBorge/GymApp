import { z } from "zod";

export const enrollSchema = z.object({
  planId: z.string().min(1, "Escolha um plano"),
  // vazio chega como "": quem manda decide não enviar (o backend entende como hoje)
  startsOn: z.string(),
});

export const cancelSchema = z.object({
  reason: z.string().trim().min(1, "Informe o motivo").max(500, "O motivo pode ter no máximo 500 caracteres"),
});

export type EnrollFormData = z.infer<typeof enrollSchema>;
export type CancelFormData = z.infer<typeof cancelSchema>;
