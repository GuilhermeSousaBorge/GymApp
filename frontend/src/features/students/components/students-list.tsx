"use client"

import Link from "next/link";

import { PaginatedTable } from "@/components/data-table/paginated-table";
import { useMe } from "@/features/auth/hooks";
import { listStudents } from "../api";

export function StudentsList() {
  const me = useMe();

  return (
    <div>
      <h1>Alunos</h1>
      {me.data?.role === "ADMIN" && <Link href="/alunos/novo">Novo aluno</Link>}
      <PaginatedTable
        queryKey="students"
        fetchPage={listStudents}
        rowKey={(student) => student.id}
        searchLabel="Buscar por nome ou e-mail"
        columns={[
          { header: "Nome", cell: (student) => <Link href={`/alunos/${student.id}`}>{student.name}</Link> },
          { header: "E-mail", cell: (student) => student.email },
          { header: "CPF", cell: (student) => student.cpf },
        ]}
      />
    </div>
  );
}
