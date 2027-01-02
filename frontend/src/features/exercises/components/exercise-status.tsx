"use client";

import { useMutation, useQueryClient } from "@tanstack/react-query";

import { ConfirmDialog } from "@/components/confirm-dialog";
import { Button } from "@/components/ui/button";
import Message from "@/components/ui/message";
import type { Exercise } from "@/lib/api/types";
import { formMessage } from "@/lib/forms/apply-api-error";
import { activateExercise, deactivateExercise } from "../api";

export function ExerciseStatus({ exercise }: { exercise: Exercise }) {
  const queryClient = useQueryClient();
  const mutation = useMutation({
    // recebe o exercício do momento do clique: depois de recarregar, exercise.active já é o contrário
    mutationFn: (target: Exercise) => (target.active ? deactivateExercise(target.id) : activateExercise(target.id)),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["exercises"] });
      queryClient.invalidateQueries({ queryKey: ["exercise", exercise.id] });
    },
  });

  const message = formMessage(mutation.error);

  return (
    <div className="flex flex-col items-start gap-4.5">
      {exercise.active ? (
        <ConfirmDialog
          trigger="Desativar exercício"
          confirmLabel="Desativar"
          disabled={mutation.isPending}
          title={`Desativar ${exercise.name}?`}
          description="Ele deixa de aparecer ao montar uma ficha. As fichas que já usam continuam iguais."
          onConfirm={() => mutation.mutate(exercise)}
        />
      ) : (
        <Button disabled={mutation.isPending} onClick={() => mutation.mutate(exercise)}>
          Ativar exercício
        </Button>
      )}
      {mutation.isSuccess && (
        <Message role="status" variant="success">
          Exercício {mutation.variables.active ? "desativado" : "ativado"}.
        </Message>
      )}
      {message && <Message role="alert" variant="error">{message}</Message>}
    </div>
  );
}
