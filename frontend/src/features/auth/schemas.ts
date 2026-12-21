import { z } from "zod"

export const loginSchema = z.object({
    email: z.string().trim().pipe(z.email("Email inválido")),
    password: z.string().min(1, "informe a senha"),
})

export type LoginFormData = z.infer<typeof loginSchema>