"use client";

import { LoginFormData, loginSchema } from "../schemas";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { useRouter, useSearchParams } from "next/navigation";
import { useMutation } from "@tanstack/react-query";
import { login } from "../api";
import { ApiError } from "@/lib/api/errors";
import { useEffect, useState } from "react";
import Link from "next/link";
import { refreshSession } from "@/lib/api/client";
import { Field } from './../../../components/ui/field';
import { Button } from "@/components/ui/button";
import Message from "@/components/ui/message";

function safeNext(value: string | null): string {
  // precisa começar com "/" (caminho do próprio site)...
  // ...mas "//site.com" e "/\site.com" o navegador entende como OUTRO site
  if (
    !value ||
    !value.startsWith("/") ||
    value.startsWith("//") ||
    value.startsWith("/\\")
  ) {
    return "/";
  }
  return value;
}

export const LoginForm = () => {
  const {
    register,
    handleSubmit,
    formState: { errors },
    setError,
  } = useForm<LoginFormData>({ resolver: zodResolver(loginSchema) });
  const router = useRouter();

  const searchParams = useSearchParams();
  const next = safeNext(searchParams.get("next"));

  const [checking, setChecking] = useState(true);

  useEffect(() => {
    refreshSession().then((ok) => {
      if (ok) {
        router.replace(next);
        return null;
      }
      setChecking(false);
    });
  }, [next, router]);

  const mutation = useMutation({
    mutationFn: login,
    onSuccess: () => router.replace(next),
    onError: (error) => {
      if (!(error instanceof ApiError)) return;
      for (const fieldError of error.errors) {
        setError(fieldError.field as keyof LoginFormData, {
          message: fieldError.message,
        });
      }
    },
  });
  if (checking) return null;
  return (
    <>
      <form onSubmit={handleSubmit((data) => mutation.mutate(data))} noValidate className="flex flex-col gap-4.5">

        <Field
            label="E-mail"
            type="email"
            autoComplete="email"
            error={errors.email?.message}
            {...register("email")}
        />

        <Field
          label="Senha"
          type="password"
          autoComplete="current-password"
          error={errors.password?.message}
          {...register("password")}
        />

        {mutation.error && <Message role="alert" variant="error">{mutation.error.message}</Message>}
        <Button type="submit" disabled={mutation.isPending} >
          Entrar
        </Button>
        <Link href="/esqueci-senha" className="self-center p-2.5 text-sm underline underline-offset-4">
          Esqueci minha senha
        </Link>
      </form>
    </>
  );
};
