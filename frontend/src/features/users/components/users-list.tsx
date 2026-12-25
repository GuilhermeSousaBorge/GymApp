"use client"

import { PaginatedTable } from "@/components/data-table/paginated-table";
import type { Role } from "@/features/auth/types";
import { listUsers } from "../api";
import PageHeader from "@/components/layout/page-header";

const ROLE_LABEL: Record<Role, string> = {
  ADMIN: "Administrador",
  INSTRUCTOR: "Instrutor",
  STUDENT: "Aluno",
};

/** Só leitura: a API de usuários não tem busca nem edição. */
export function UsersList() {
  return (
    <div className="flex flex-col gap-7">
      <PageHeader title="Usuários"/>
      <PaginatedTable
        queryKey="users"
        fetchPage={listUsers}
        rowKey={(user) => user.id}
        columns={[
          { header: "Nome", cell: (user) => user.name },
          { header: "E-mail", cell: (user) => user.email },
          { header: "Papel", cell: (user) => ROLE_LABEL[user.role] },
        ]}
      />
    </div>
  );
}
