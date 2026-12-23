"use client"

import { useId } from "react";
import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useRouter } from "next/navigation";
import { useForm } from "react-hook-form";

import { applyApiError, formMessage } from "@/lib/forms/apply-api-error";
import { createInstructor } from "../api";
import { CreateInstructorFormData, createInstructorSchema } from "../schemas";

const FIELD_BY_CODE = { EMAIL_ALREADY_IN_USE: "email", INVALID_EMAIL: "email" } as const;

export function NewInstructorForm() {
  // useId: o Next mantém telas anteriores escondidas no DOM, ids fixos se repetiriam
  const id = useId();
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
    <form noValidate onSubmit={handleSubmit((data) => mutation.mutate(data))}>
      <label htmlFor={`${id}-name`}>Nome</label>
      <input id={`${id}-name`} {...register("name")} />
      {errors.name && <p data-field-error="name">{errors.name.message}</p>}
      <label htmlFor={`${id}-email`}>E-mail</label>
      <input id={`${id}-email`} type="email" {...register("email")} />
      {errors.email && <p data-field-error="email">{errors.email.message}</p>}
      {message && <p role="alert">{message}</p>}
      <button type="submit" disabled={mutation.isPending}>Cadastrar instrutor</button>
    </form>
  );
}
