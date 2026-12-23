import { z } from "zod";

export const createInstructorSchema = z.object({
  name: z.string().trim().min(3, "O nome precisa de pelo menos 3 caracteres").max(120, "O nome pode ter no máximo 120 caracteres"),
  email: z.string().trim().pipe(z.email("Email inválido")),
});

export type CreateInstructorFormData = z.infer<typeof createInstructorSchema>;
