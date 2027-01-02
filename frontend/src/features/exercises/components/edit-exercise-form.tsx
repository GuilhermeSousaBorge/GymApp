"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useForm } from "react-hook-form";

import { Button } from "@/components/ui/button";
import Message from "@/components/ui/message";
import type { Exercise } from "@/lib/api/types";
import { applyApiError, formMessage } from "@/lib/forms/apply-api-error";
import { updateExercise } from "../api";
import { exerciseSchema, FIELD_BY_CODE, type ExerciseFormData, type ExerciseFormInput } from "../schemas";
import { ExerciseFields } from "./exercise-fields";

export function EditExerciseForm({ exercise }: { exercise: Exercise }) {
  const queryClient = useQueryClient();
  const { register, handleSubmit, setError, formState: { errors } } = useForm<ExerciseFormInput, unknown, ExerciseFormData>({
    resolver: zodResolver(exerciseSchema),
    // values (e não defaultValues): acompanha o exercício quando ele é recarregado
    values: {
      name: exercise.name,
      muscleGroup: exercise.muscleGroup,
      equipment: exercise.equipment ?? "",
      instructions: exercise.instructions ?? "",
      videoUrl: exercise.videoUrl ?? "",
    },
  });

  const mutation = useMutation({
    mutationFn: (data: ExerciseFormData) => updateExercise(exercise.id, data),
    onSuccess: (updated) => {
      queryClient.setQueryData(["exercise", exercise.id], updated);
      queryClient.invalidateQueries({ queryKey: ["exercises"] });
    },
    onError: (error) => applyApiError<ExerciseFormInput>(error, setError, FIELD_BY_CODE),
  });

  const message = formMessage(mutation.error, FIELD_BY_CODE);

  return (
    <form noValidate onSubmit={handleSubmit((data) => mutation.mutate(data))} className="flex max-w-xl flex-col gap-4.5">
      <ExerciseFields register={register} errors={errors} />
      {message && <Message role="alert" variant="error">{message}</Message>}
      {mutation.isSuccess && <Message role="status" variant="success">Dados salvos.</Message>}
      <Button type="submit" disabled={mutation.isPending} className="self-start">
        Salvar
      </Button>
    </form>
  );
}
