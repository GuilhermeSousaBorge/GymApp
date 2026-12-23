"use client"

import { useMutation, useQueryClient } from "@tanstack/react-query";

import type { Student } from "@/lib/api/types";
import { formMessage } from "@/lib/forms/apply-api-error";
import { deactivateStudent } from "../api";

export function DeactivateStudent({ student }: { student: Student }) {
  const queryClient = useQueryClient();
  const mutation = useMutation({
    mutationFn: () => deactivateStudent(student.id),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["students"] }),
  });

  const message = formMessage(mutation.error);

  return (
    <div>
      <button
        type="button"
        disabled={mutation.isPending}
        onClick={() => {
          if (window.confirm(`Desativar ${student.name}? A pessoa perde o acesso ao sistema.`)) mutation.mutate();
        }}
      >
        Desativar aluno
      </button>
      {mutation.isSuccess && <p role="status">Aluno desativado.</p>}
      {message && <p role="alert">{message}</p>}
    </div>
  );
}
