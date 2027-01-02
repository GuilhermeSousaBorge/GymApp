"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useRouter } from "next/navigation";
import { useForm } from "react-hook-form";

import { Button } from "@/components/ui/button";
import Message from "@/components/ui/message";
import { applyApiError, formMessage } from "@/lib/forms/apply-api-error";
import { createExercise } from "../api";
import { exerciseSchema, FIELD_BY_CODE, type ExerciseFormData, type ExerciseFormInput } from "../schemas";
import { ExerciseFields } from "./exercise-fields";

const EMPTY: ExerciseFormInput = { name: "", muscleGroup: "", equipment: "", instructions: "", videoUrl: "" };

export function NewExerciseForm() {
  const router = useRouter();
  const queryClient = useQueryClient();
  const { register, handleSubmit, setError, reset, formState: { errors } } = useForm<ExerciseFormInput, unknown, ExerciseFormData>({
    resolver: zodResolver(exerciseSchema),
    defaultValues: EMPTY,
  });

  const mutation = useMutation({
    mutationFn: createExercise,
    onSuccess: () => {
      reset(EMPTY);
      queryClient.invalidateQueries({ queryKey: ["exercises"] });
      router.push("/exercicios");
    },
    onError: (error) => applyApiError<ExerciseFormInput>(error, setError, FIELD_BY_CODE),
  });

  const message = formMessage(mutation.error, FIELD_BY_CODE);

  return (
    <form noValidate onSubmit={handleSubmit((data) => mutation.mutate(data))} className="flex max-w-xl flex-col gap-4.5">
      <ExerciseFields register={register} errors={errors} />
      {message && <Message role="alert" variant="error">{message}</Message>}
      <Button type="submit" disabled={mutation.isPending} className="self-start">
        Cadastrar exercício
      </Button>
    </form>
  );
}
