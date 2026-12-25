"use client"

import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation } from "@tanstack/react-query";
import Link from "next/link";
import { useForm } from "react-hook-form";

import { applyApiError, formMessage } from "@/lib/forms/apply-api-error";
import { forgotPassword } from "../api";
import { ForgotPasswordFormData, forgotPasswordSchema } from "../schemas";
import { Field } from "@/components/ui/field";
import { Button } from "@/components/ui/button";
import Message from "@/components/ui/message";

export const ForgotPasswordForm = () => {

    const { register, handleSubmit, setError, formState: { errors } } =
        useForm<ForgotPasswordFormData>({ resolver: zodResolver(forgotPasswordSchema) });

    const mutation = useMutation({
        mutationFn: forgotPassword,
        onError: (error) => applyApiError<ForgotPasswordFormData>(error, setError),
    });

    if (mutation.isSuccess) {
        // mensagem neutra de propósito: não revela quais e-mails têm cadastro
        return (
            <div className="flex flex-col gap-4.5">
                <Message role="status" variant="success">Se este e-mail tiver cadastro, você vai receber um link para criar uma senha nova.</Message>
                <Link href="/login" className="self-center p-2.5 text-sm underline underline-offset-4">Voltar para o login</Link>
            </div>
        );
    }

    const message = formMessage(mutation.error);

    return (
        <form onSubmit={handleSubmit((data) => mutation.mutate(data))} noValidate className="flex flex-col gap-4.5">
            <Field 
                label="E-mail"
                type="email"
                autoComplete="email"
                error={errors.email?.message}
                {...register("email")}
            />
            {message && <Message role="alert" variant="error">{message}</Message>}
            <Button type="submit" disabled={mutation.isPending}>
                Enviar link
            </Button>
            <Link href="/login" className="self-center p-2.5 text-sm underline underline-offset-4">Voltar para o login</Link>
        </form>
    );
};
