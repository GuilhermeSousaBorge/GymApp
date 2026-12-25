"use client"

import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useRouter } from "next/navigation";
import { useForm, type FieldErrors, type UseFormRegister } from "react-hook-form";

import { applyApiError, formMessage } from "@/lib/forms/apply-api-error";
import { createStudent } from "../api";
import { maskCpf } from "../cpf";
import { profileInput } from "../profile";
import { CreateStudentFormData, createStudentSchema, UpdateStudentFormData } from "../schemas";
import { ProfileFields } from "./profile-fields";
import Message from "@/components/ui/message";
import { Field } from "@/components/ui/field";
import { Button } from "@/components/ui/button";

const FIELD_BY_CODE = {
  CPF_ALREADY_IN_USE: "cpf",
  INVALID_CPF: "cpf",
  EMAIL_ALREADY_IN_USE: "email",
  INVALID_EMAIL: "email",
} as const;

const EMPTY = { name: "", email: "", cpf: "", birthDate: "", phone: "", healthNotes: "" };

export function NewStudentForm() {

  const router = useRouter();
  const queryClient = useQueryClient();
  const { register, handleSubmit, setError, reset, formState: { errors } } =
    useForm<CreateStudentFormData>({ resolver: zodResolver(createStudentSchema), defaultValues: EMPTY });

  const mutation = useMutation({
    mutationFn: createStudent,
    onSuccess: (student) => {
      // o Next pode manter a tela viva ao navegar; limpar evita voltar com dados antigos
      reset(EMPTY);
      queryClient.invalidateQueries({ queryKey: ["students"] });
      router.push(`/alunos/${student.id}`);
    },
    onError: (error) => applyApiError<CreateStudentFormData>(error, setError, FIELD_BY_CODE),
  });

  const message = formMessage(mutation.error, FIELD_BY_CODE);

  return (
    <form
      noValidate
      onSubmit={handleSubmit((data) =>
        mutation.mutate({ name: data.name, email: data.email, cpf: data.cpf, ...profileInput(data) }),
      )}
      className="flex max-w-xl flex-col gap-4.5"
    >
      <Field 
        label="E-mail"
        type="email"
        autoComplete="off"
        error={errors.email?.message}
        {...register("email")}
      />

      <Field 
        label="CPF"
        autoComplete="off"
        inputMode="numeric"
        error={errors.cpf?.message}
        {...register("cpf", {
          onChange: (event) => {
            event.target.value = maskCpf(event.target.value);
          },
        })}
      />

      {/* os campos em comum são um subconjunto do formulário de cadastro */}
      <ProfileFields
        register={register as unknown as UseFormRegister<UpdateStudentFormData>}
        errors={errors as FieldErrors<UpdateStudentFormData>}
      />

      {message && <Message role="alert" variant="error">{message}</Message>}
      <Button type="submit" disabled={mutation.isPending} className="self-start">Cadastrar aluno</Button>
    </form>
  );
}
