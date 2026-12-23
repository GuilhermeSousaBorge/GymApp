"use client"

import { useId } from "react";
import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation } from "@tanstack/react-query";
import Link from "next/link";
import { useForm } from "react-hook-form";

import { applyApiError, formMessage } from "@/lib/forms/apply-api-error";
import { forgotPassword } from "../api";
import { ForgotPasswordFormData, forgotPasswordSchema } from "../schemas";

export const ForgotPasswordForm = () => {
    // useId: o Next mantém telas anteriores escondidas no DOM, ids fixos se repetiriam
    const id = useId();
    const { register, handleSubmit, setError, formState: { errors } } =
        useForm<ForgotPasswordFormData>({ resolver: zodResolver(forgotPasswordSchema) });

    const mutation = useMutation({
        mutationFn: forgotPassword,
        onError: (error) => applyApiError<ForgotPasswordFormData>(error, setError),
    });

    if (mutation.isSuccess) {
        // mensagem neutra de propósito: não revela quais e-mails têm cadastro
        return (
            <div>
                <p role="status">Se este e-mail tiver cadastro, você vai receber um link para criar uma senha nova.</p>
                <Link href="/login">Voltar para o login</Link>
            </div>
        );
    }

    const message = formMessage(mutation.error);

    return (
        <form onSubmit={handleSubmit((data) => mutation.mutate(data))} noValidate>
            <label htmlFor={`${id}-email`}>E-mail</label>
            <input type="email" id={`${id}-email`} autoComplete="email" {...register("email")} />
            {errors.email && <p data-field-error="email">{errors.email.message}</p>}
            {message && <p role="alert">{message}</p>}
            <button type="submit" disabled={mutation.isPending}>Enviar link</button>
            <Link href="/login">Voltar para o login</Link>
        </form>
    );
};
