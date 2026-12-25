"use client"

import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation } from "@tanstack/react-query";
import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { useForm } from "react-hook-form";

import { applyApiError, formMessage } from "@/lib/forms/apply-api-error";
import { setPassword } from "../api";
import { SetPasswordFormData, setPasswordSchema } from "../schemas";
import { Field } from "@/components/ui/field";
import { Button } from "@/components/ui/button";
import Message from "@/components/ui/message";

export const SetPasswordForm = () => {
    const token = useSearchParams().get("token");
    const { register, handleSubmit, setError, formState: { errors } } =
        useForm<SetPasswordFormData>({ resolver: zodResolver(setPasswordSchema) });

    const mutation = useMutation({
        mutationFn: setPassword,
        onError: (error) => applyApiError<SetPasswordFormData>(error, setError),
    });

    if (!token) {
        return (
            <div className="flex flex-col gap-4.5">
                <Message role="alert" variant="error">Link incompleto. Abra o link que chegou no seu e-mail.</Message>
                <Link href="/esqueci-senha" className="self-center p-2.5 text-sm underline underline-offset-4">Pedir um link novo</Link>
            </div>
        );
    }

    if (mutation.isSuccess) {
        return (
            <div className="flex flex-col gap-4.5">
                <Message role="status" variant="success">Senha definida com sucesso.</Message>
                <Link href="/login" className="self-center p-2.5 text-sm underline underline-offset-4">Ir para o login</Link>
            </div>
        );
    }

    const message = formMessage(mutation.error);

    return (
        <form onSubmit={handleSubmit(({ password }) => mutation.mutate({ token, password }))} noValidate className="flex flex-col gap-4.5">
            <Field 
                label="Nova senha"
                type="password"
                autoComplete="new-password"
                error={errors.password?.message}
                {...register("password")}
            />
            <Field 
                label="Repita a senha"
                type="password"
                autoComplete="new-password"
                error={errors.confirmation?.message}
                {...register("confirmation")}
            />
            {message && (
                <Message role="alert" variant="error">
                    {message}
                    <Link href="/esqueci-senha" className="block font-medium underline underline-offset-4">Pedir um link novo</Link>
                </Message>
            )}
            <Button type="submit" disabled={mutation.isPending}>Salvar senha</Button>
        </form>
    );
};
