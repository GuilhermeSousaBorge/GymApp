"use client"

import { useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { useParams } from "next/navigation";

import { useMe } from "@/features/auth/hooks";
import { getStudent } from "../api";
import { DeactivateStudent } from "./deactivate-student";
import { EditStudentForm } from "./edit-student-form";
import { InstructorSelect } from "./instructor-select";

/** ADMIN edita; INSTRUCTOR só lê (e o backend só entrega os alunos dele). */
export function StudentDetail() {
  const { id } = useParams<{ id: string }>();
  const me = useMe();
  const student = useQuery({
    queryKey: ["student", id],
    queryFn: () => getStudent(id),
    retry: false,
  });

  if (student.isPending) return <p>Carregando...</p>;
  if (student.isError) return <p role="alert">{student.error.message}</p>;

  const data = student.data;
  const isAdmin = me.data?.role === "ADMIN";

  return (
    <div>
      <Link href="/alunos">Voltar para a lista</Link>
      <h1>{data.name}</h1>
      <dl>
        <dt>E-mail</dt>
        <dd>{data.email}</dd>
        <dt>CPF</dt>
        <dd>{data.cpf}</dd>
        {!isAdmin && (
          <>
            <dt>Data de nascimento</dt>
            <dd>{data.birthDate ? data.birthDate.split("-").reverse().join("/") : "-"}</dd>
            <dt>Telefone</dt>
            <dd>{data.phone ?? "-"}</dd>
            <dt>Observações de saúde</dt>
            <dd>{data.healthNotes ?? "-"}</dd>
          </>
        )}
      </dl>

      {isAdmin && (
        // key: trocar de aluno recria os formulários, sem mensagem do anterior
        <div key={data.id}>
          <h2>Editar dados</h2>
          <EditStudentForm student={data} />
          <h2>Instrutor</h2>
          <InstructorSelect student={data} />
          <h2>Acesso</h2>
          <DeactivateStudent student={data} />
        </div>
      )}
    </div>
  );
}
