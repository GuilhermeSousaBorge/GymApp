"use client"

import { useMutation, useQueryClient } from "@tanstack/react-query";

import type { Student } from "@/lib/api/types";
import { formMessage } from "@/lib/forms/apply-api-error";
import { deactivateStudent, reactivateStudent } from "../api";
import Message from "@/components/ui/message";
import { ConfirmDialog } from "@/components/confirm-dialog";
import { Button } from "@/components/ui/button";

export function DeactivateStudent({ student }: { student: Student }) {
  const queryClient = useQueryClient();
  const mutation = useMutation({
    mutationFn: (target: Student) => target.status == "ACTIVE" ? deactivateStudent(target.id) : reactivateStudent(target.id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["students"] })
      queryClient.invalidateQueries({ queryKey: ["student", student.id] })
    },
  });

  const message = formMessage(mutation.error);

  return (
    <div className="flex flex-col items-start gap-4.5">
      {student.status == "ACTIVE" ?
        <ConfirmDialog
        trigger="Desativar aluno"
        confirmLabel="Desativar"
        disabled={mutation.isPending}
        title={`Desativar ${student.name}?`}
        description="A pessoa perde o acesso ao sistema."
        onConfirm={() => mutation.mutate(student)}
      /> : 
        <Button variant="outline" onClick={() => mutation.mutate(student)}>Reativar aluno</Button>
      }
      {mutation.isSuccess && <Message role="status" variant="success">Aluno {mutation.variables.status === "INACTIVE" ? "reativado" : "desativado"}.</Message>}
      {message && <Message role="alert" variant="error">{message}</Message>}
    </div>
  );
}
