"use client";

import { useMutation, useQueryClient } from "@tanstack/react-query";
import Link from "next/link";

import { PaginatedTable } from "@/components/data-table/paginated-table";
import { formMessage } from "@/lib/forms/apply-api-error";
import {
  deactivateInstructor,
  listInstructors,
  reactivateInstructor,
} from "../api";
import PageHeader from "@/components/layout/page-header";
import { Button, buttonVariants } from "@/components/ui/button";
import Message from "@/components/ui/message";
import { ConfirmDialog } from "@/components/confirm-dialog";
import StatusBadge from "@/components/status-badge";
import { User } from "@/lib/api/types";

export function InstructorsList() {
  const queryClient = useQueryClient();
  const mutation = useMutation({
    mutationFn: (instructor: User) =>
      instructor.status == "ACTIVE"
        ? deactivateInstructor(instructor.id)
        : reactivateInstructor(instructor.id),
    onSuccess: () =>
      queryClient.invalidateQueries({ queryKey: ["instructors"] }),
  });

  const message = formMessage(mutation.error);

  return (
    <div className="flex flex-col gap-7">
      <PageHeader title="Instrutores">
        <Link href="/instrutores/novo" className={buttonVariants()}>
          Novo instrutor
        </Link>
      </PageHeader>
      {/* a API ainda não devolve o status, então a linha não muda depois de desativar */}
      {mutation.isSuccess && (
        <Message role="status" variant="success">
          {mutation.variables.name} foi{" "}
          {mutation.variables.status === "INACTIVE"
            ? "reativado(a)"
            : "desativado(a)"}
          .
        </Message>
      )}
      {message && (
        <Message role="alert" variant="error">
          {message}
        </Message>
      )}
      <PaginatedTable
        queryKey="instructors"
        fetchPage={listInstructors}
        rowKey={(instructor) => instructor.id}
        searchLabel="Buscar por nome ou e-mail"
        columns={[
          { header: "Nome", cell: (instructor) => instructor.name },
          { header: "E-mail", cell: (instructor) => instructor.email },
          {
            header: "Status",
            cell: (instructor) => <StatusBadge status={instructor.status} />,
          },
          {
            header: "Ações",
            cell: (instructor) => {
              if (instructor.status == "INACTIVE") {
                return (
                  <Button variant="outline" onClick={() => mutation.mutate(instructor)}>
                    Reativar
                  </Button>
                );
              }
              return (
                <ConfirmDialog
                  trigger="Desativar"
                  confirmLabel="Desativar"
                  disabled={mutation.isPending}
                  title={`Desativar ${instructor.name}?`}
                  description="A pessoa perde o acesso ao sistema."
                  onConfirm={() => mutation.mutate(instructor)}
                />
              );
            },
          },
        ]}
      />
    </div>
  );
}
