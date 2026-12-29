import { z } from "zod";

export const paySchema = z.object({
  // o campo começa em "" (string); o pipe confere se virou uma das formas de verdade
  method: z.string().pipe(z.enum(["PIX", "CARD", "CASH", "BOLETO"], "Escolha a forma de pagamento")),
  // vazio chega como "": quem manda decide não enviar (o backend entende como hoje)
  paidOn: z.string(),
});

export const reasonSchema = z.object({
  reason: z.string().trim().min(1, "Informe o motivo").max(500, "O motivo pode ter no máximo 500 caracteres"),
});

// Input é o que o formulário guarda; Data é o que o zod devolve depois de validar
export type PayFormInput = z.input<typeof paySchema>;
export type PayFormData = z.output<typeof paySchema>;
export type ReasonFormData = z.infer<typeof reasonSchema>;
