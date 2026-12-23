"use client"

import { useId } from "react";
import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation } from "@tanstack/react-query";
import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { useForm } from "react-hook-form";

import { applyApiError, formMessage } from "@/lib/forms/apply-api-error";
import { setPassword } from "../api";
import { SetPasswordFormData, setPasswordSchema } from "../schemas";

export const SetPasswordForm = () => {
    // useId: o Next mantém telas anteriores escondidas no DOM, ids fixos se repetiriam
    const id = useId();
    const token = useSearchParams().get("token");
    const { register, handleSubmit, setError, formState: { errors } } =
        useForm<SetPasswordFormData>({ resolver: zodResolver(setPasswordSchema) });

    const mutation = useMutation({
        mutationFn: setPassword,
        onError: (error) => applyApiError<SetPasswordFormData>(error, setError),
    });

    if (!token) {
        return (
            <div>
                <p role="alert">Link incompleto. Abra o link que chegou no seu e-mail.</p>
                <Link href="/esqueci-senha">Pedir um link novo</Link>
            </div>
        );
    }

    if (mutation.isSuccess) {
        return (
            <div>
                <p role="status">Senha definida com sucesso.</p>
                <Link href="/login">Ir para o login</Link>
            </div>
        );
    }

    const message = formMessage(mutation.error);

    return (
        <form onSubmit={handleSubmit(({ password }) => mutation.mutate({ token, password }))} noValidate>
            <label htmlFor={`${id}-password`}>Nova senha</label>
            <input type="password" id={`${id}-password`} autoComplete="new-password" {...register("password")} />
            {errors.password && <p data-field-error="password">{errors.password.message}</p>}
            <label htmlFor={`${id}-confirmation`}>Repita a senha</label>
            <input type="password" id={`${id}-confirmation`} autoComplete="new-password" {...register("confirmation")} />
            {errors.confirmation && <p data-field-error="confirmation">{errors.confirmation.message}</p>}
            {message && (
                <div>
                    <p role="alert">{message}</p>
                    <Link href="/esqueci-senha">Pedir um link novo</Link>
                </div>
            )}
            <button type="submit" disabled={mutation.isPending}>Salvar senha</button>
        </form>
    );
};
