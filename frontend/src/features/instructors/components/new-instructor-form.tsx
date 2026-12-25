"use client"

import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useRouter } from "next/navigation";
import { useForm } from "react-hook-form";

import { applyApiError, formMessage } from "@/lib/forms/apply-api-error";
import { createInstructor } from "../api";
import { CreateInstructorFormData, createInstructorSchema } from "../schemas";
import Message from "@/components/ui/message";
import { Field } from "@/components/ui/field";
import { Button } from "@/components/ui/button";

const FIELD_BY_CODE = { EMAIL_ALREADY_IN_USE: "email", INVALID_EMAIL: "email" } as const;

export function NewInstructorForm() {
  const router = useRouter();
  const queryClient = useQueryClient();
  const { register, handleSubmit, setError, reset, formState: { errors } } =
    useForm<CreateInstructorFormData>({
      resolver: zodResolver(createInstructorSchema),
      defaultValues: { name: "", email: "" },
    });

  const mutation = useMutation({
    mutationFn: createInstructor,
    onSuccess: () => {
      reset();
      queryClient.invalidateQueries({ queryKey: ["instructors"] });
      router.push("/instrutores");
    },
    onError: (error) => applyApiError<CreateInstructorFormData>(error, setError, FIELD_BY_CODE),
  });

  const message = formMessage(mutation.error, FIELD_BY_CODE);

  return (
    <form noValidate onSubmit={handleSubmit((data) => mutation.mutate(data))} className="flex max-w-xl flex-col gap-4.5">
      <Field 
        label="Nome"
        autoComplete="off"
        error={errors.name?.message}
        {...register("name")}
      />

      <Field 
        label="E-mail"
        type="email"
        autoComplete="email"
        error={errors.email?.message}
        {...register("email")}
      />

      {message && <Message role="alert" variant="error">{message}</Message>}
      <Button type="submit" disabled={mutation.isPending} className="self-start">Cadastrar instrutor</Button>
    </form>
  );
}
