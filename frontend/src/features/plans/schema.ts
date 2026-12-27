import { parseMoney } from "@/lib/money";
import z from "zod";

export const createPlanSchema = z.object({
  name: z.string().trim().min(1, "Informe o nome").max(80, "O nome pode ter no máximo 80 caracteres"),
  priceCents: z.string().transform((text, ctx) => {
    const cents = parseMoney(text);
    if (cents) return cents;   // null e zero caem fora
    ctx.addIssue({ code: "custom", message: "Informe um preço válido, como 270,00" });
    return z.NEVER;
  }),
  periodMonths: z.string().transform(Number)
})

export type PlanFormInput = z.input<typeof createPlanSchema>;
export type PlanFormData = z.output<typeof createPlanSchema>;