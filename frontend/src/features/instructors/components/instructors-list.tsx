"use client"

import { useMutation, useQueryClient } from "@tanstack/react-query";
import Link from "next/link";

import { PaginatedTable } from "@/components/data-table/paginated-table";
import { formMessage } from "@/lib/forms/apply-api-error";
import { deactivateInstructor, listInstructors } from "../api";

export function InstructorsList() {
  const queryClient = useQueryClient();
  const mutation = useMutation({
    mutationFn: ({ id }: { id: string; name: string }) => deactivateInstructor(id),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["instructors"] }),
  });

  const message = formMessage(mutation.error);

  return (
    <div>
      <h1>Instrutores</h1>
      <Link href="/instrutores/novo">Novo instrutor</Link>
      {/* a API ainda não devolve o status, então a linha não muda depois de desativar */}
      {mutation.isSuccess && <p role="status">{mutation.variables.name} foi desativado(a).</p>}
      {message && <p role="alert">{message}</p>}
      <PaginatedTable
        queryKey="instructors"
        fetchPage={listInstructors}
        rowKey={(instructor) => instructor.id}
        searchLabel="Buscar por nome ou e-mail"
        columns={[
          { header: "Nome", cell: (instructor) => instructor.name },
          { header: "E-mail", cell: (instructor) => instructor.email },
          {
            header: "Ações",
            cell: (instructor) => (
              <button
                type="button"
                disabled={mutation.isPending}
                onClick={() => {
                  if (window.confirm(`Desativar ${instructor.name}? A pessoa perde o acesso ao sistema.`)) {
                    mutation.mutate(instructor);
                  }
                }}
              >
                Desativar
              </button>
            ),
          },
        ]}
      />
    </div>
  );
}
