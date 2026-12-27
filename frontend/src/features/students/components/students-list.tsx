"use client"

import Link from "next/link";

import { PaginatedTable } from "@/components/data-table/paginated-table";
import { useMe } from "@/features/auth/hooks";
import { listStudents } from "../api";
import PageHeader from "@/components/layout/page-header";
import StatusBadge from "@/components/status-badge";
import { buttonVariants } from "@/components/ui/button";

export function StudentsList() {
  const me = useMe();

  return (
    <div className="flex flex-col gap-7">
      <PageHeader title="Alunos">
        {me.data?.role === "ADMIN" && <Link href="/alunos/novo" className={buttonVariants()}>Novo aluno</Link>}
      </PageHeader>
      <PaginatedTable
        queryKey="students"
        fetchPage={listStudents}
        rowKey={(student) => student.id}
        searchLabel="Buscar por nome ou e-mail"
        columns={[
          { header: "Nome", cell: (student) => (
            <>
              <Link href={`/alunos/${student.id}`} className="font-medium underline underline-offset-4">{student.name}</Link>
              {/* no celular a coluna de e-mail some, então ele vem abaixo do nome */}
              <span className="block text-sm text-muted-foreground sm:hidden">{student.email}</span>
            </>
          ) },
          { header: "E-mail", cell: (student) => student.email, className: "hidden sm:table-cell" },
          { header: "CPF", cell: (student) => student.cpf, className: "hidden tabular-nums md:table-cell" },
          { header: "Status", cell: (student) => <StatusBadge status={student.status} /> },
        ]}
      />
    </div>
  );
}
