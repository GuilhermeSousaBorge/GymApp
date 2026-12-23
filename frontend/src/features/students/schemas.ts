import { z } from "zod";

import { isValidCpf } from "./cpf";

const name = z.string().trim().min(3, "O nome precisa de pelo menos 3 caracteres").max(120, "O nome pode ter no máximo 120 caracteres");

// os três opcionais chegam do formulário como "" quando vazios
const profile = {
  birthDate: z.string(),
  phone: z.string().trim().max(20, "O telefone pode ter no máximo 20 caracteres"),
  healthNotes: z.string().trim(),
};

export const createStudentSchema = z.object({
  name,
  email: z.string().trim().pipe(z.email("Email inválido")),
  cpf: z.string().refine(isValidCpf, "CPF inválido"),
  ...profile,
});

export const updateStudentSchema = z.object({ name, ...profile });

export type CreateStudentFormData = z.infer<typeof createStudentSchema>;
export type UpdateStudentFormData = z.infer<typeof updateStudentSchema>;
