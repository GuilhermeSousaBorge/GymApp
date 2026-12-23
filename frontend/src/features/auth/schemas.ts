import { z } from "zod"

export const loginSchema = z.object({
    email: z.string().trim().pipe(z.email("Email inválido")),
    password: z.string().min(1, "informe a senha"),
})

export type LoginFormData = z.infer<typeof loginSchema>

// Mesmos limites do backend (SetPasswordRequest): o BCrypt ignora além de 72.
export const setPasswordSchema = z
    .object({
        password: z.string().min(8, "A senha precisa de pelo menos 8 caracteres").max(72, "A senha pode ter no máximo 72 caracteres"),
        confirmation: z.string(),
    })
    .refine((data) => data.password === data.confirmation, {
        message: "As senhas não são iguais",
        path: ["confirmation"],
    });

export type SetPasswordFormData = z.infer<typeof setPasswordSchema>;

export const forgotPasswordSchema = z.object({
    email: z.string().trim().pipe(z.email("Email inválido")),
});

export type ForgotPasswordFormData = z.infer<typeof forgotPasswordSchema>;
