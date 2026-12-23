"use client"

import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useForm } from "react-hook-form";

import type { Student } from "@/lib/api/types";
import { applyApiError, formMessage } from "@/lib/forms/apply-api-error";
import { updateStudent } from "../api";
import { profileInput } from "../profile";
import { UpdateStudentFormData, updateStudentSchema } from "../schemas";
import { ProfileFields } from "./profile-fields";

export function EditStudentForm({ student }: { student: Student }) {
  const queryClient = useQueryClient();
  const { register, handleSubmit, setError, formState: { errors } } = useForm<UpdateStudentFormData>({
    resolver: zodResolver(updateStudentSchema),
    // values (e não defaultValues): acompanha o aluno quando ele é recarregado
    values: {
      name: student.name,
      birthDate: student.birthDate ?? "",
      phone: student.phone ?? "",
      healthNotes: student.healthNotes ?? "",
    },
  });

  const mutation = useMutation({
    mutationFn: (data: UpdateStudentFormData) =>
      updateStudent(student.id, { name: data.name, ...profileInput(data) }),
    onSuccess: (updated) => {
      queryClient.setQueryData(["student", student.id], updated);
      queryClient.invalidateQueries({ queryKey: ["students"] });
    },
    onError: (error) => applyApiError<UpdateStudentFormData>(error, setError),
  });

  const message = formMessage(mutation.error);

  return (
    <form noValidate onSubmit={handleSubmit((data) => mutation.mutate(data))}>
      <ProfileFields register={register} errors={errors} />
      {message && <p role="alert">{message}</p>}
      {mutation.isSuccess && <p role="status">Dados salvos.</p>}
      <button type="submit" disabled={mutation.isPending}>Salvar</button>
    </form>
  );
}
