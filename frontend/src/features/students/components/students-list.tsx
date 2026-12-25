"use client"

import Link from "next/link";

import { PaginatedTable } from "@/components/data-table/paginated-table";
import { useMe } from "@/features/auth/hooks";
import { listStudents } from "../api";
import PageHeader from "@/components/layout/page-header";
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
          { header: "Nome", cell: (student) => <Link href={`/alunos/${student.id}`} className="font-medium underline underline-offset-4">{student.name}</Link> },
          { header: "E-mail", cell: (student) => student.email, className: "hidden sm:table-cell" },
          { header: "CPF", cell: (student) => student.cpf, className: "hidden md:table-cell" },
        ]}
      />
    </div>
  );
}
