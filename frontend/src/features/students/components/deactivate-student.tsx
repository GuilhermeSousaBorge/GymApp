"use client"

import { useMutation, useQueryClient } from "@tanstack/react-query";

import type { Student } from "@/lib/api/types";
import { formMessage } from "@/lib/forms/apply-api-error";
import { deactivateStudent } from "../api";
import Message from "@/components/ui/message";
import { ConfirmDialog } from "@/components/confirm-dialog";

export function DeactivateStudent({ student }: { student: Student }) {
  const queryClient = useQueryClient();
  const mutation = useMutation({
    mutationFn: () => deactivateStudent(student.id),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["students"] }),
  });

  const message = formMessage(mutation.error);

  return (
    <div className="flex flex-col items-start gap-4.5">
      <ConfirmDialog
        trigger="Desativar aluno"
        confirmLabel="Desativar"
        disabled={mutation.isPending}
        title={`Desativar ${student.name}?`}
        description="A pessoa perde o acesso ao sistema."
        onConfirm={() => mutation.mutate()}

      />
      {mutation.isSuccess && <Message role="status" variant="success">Aluno desativado.</Message>}
      {message && <Message role="alert" variant="error">{message}</Message>}
    </div>
  );
}
