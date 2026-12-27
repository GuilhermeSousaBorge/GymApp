"use client";

import { useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { useParams } from "next/navigation";

import { useMe } from "@/features/auth/hooks";
import { MembershipSection } from "@/features/memberships/components/membership-section";
import { formatDate } from "@/lib/date";
import { getStudent } from "../api";
import { DeactivateStudent } from "./deactivate-student";
import { EditStudentForm } from "./edit-student-form";
import { InstructorSelect } from "./instructor-select";
import { ReactNode } from "react";
import PageHeader from "@/components/layout/page-header";
import Message from "@/components/ui/message";
import StatusBadge from "@/components/status-badge";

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
  if (student.isError) return <Message role="alert" variant="error">{student.error.message}</Message>;

  const data = student.data;
  const isAdmin = me.data?.role === "ADMIN";

  return (
    <div className="flex flex-col gap-7">
      <Link href="/alunos" className="text-sm underline underline-offset-4">
        Voltar para a lista
      </Link>
      <PageHeader title={data.name} />
      <dl className="flex flex-wrap gap-x-8 gap-y-2">
        <Info label="E-mail">{data.email}</Info>
        <Info label="CPF">{data.cpf}</Info>
        <Info label="Status">
          <StatusBadge status={data.status}/>
        </Info>
        {!isAdmin && (
          <>
            <Info label="Data de nascimento">
              {data.birthDate ? formatDate(data.birthDate) : "-"}
            </Info>
            <Info label="Telefone">{data.phone ?? "-"}</Info>
            <Info label="Observações de saúde">{data.healthNotes ?? "-"}</Info>
          </>
        )}
      </dl>

      {isAdmin && (
        // key: trocar de aluno recria os formulários, sem mensagem do anterior
        <div key={data.id} className="flex flex-col gap-7">
          <Section title="Editar dados" description="Só o nome é obrigatório.">
            <EditStudentForm student={data} />
          </Section>
          <Section title="Matrícula" description="O plano do aluno e as matrículas anteriores.">
            <MembershipSection student={data} />
          </Section>
          <Section title="Instrutor" description="A troca é salva na hora.">
            <InstructorSelect student={data} />
          </Section>
          <Section
            title="Acesso"
            description="A pessoa perde o acesso ao sistema."
          >
            <DeactivateStudent student={data} />
          </Section>
        </div>
      )}
    </div>
  );
}

function Section({
  title,
  description,
  children,
}: {
  title: string;
  description: string;
  children: ReactNode;
}) {
  return (
    <section className="grid grid-cols-1 gap-5 border-t pt-7 md:grid-cols-[14rem_minmax(0,1fr)] md:gap-10">
      <div className="flex flex-col gap-1.5">
        <h2 className="font-heading text-2xl font-bold">{title}</h2>
        <p className="text-sm text-muted-foreground">{description}</p>
      </div>
      {children}
    </section>
  );
}

function Info({ label, children }: { label: string; children: ReactNode }) {
  return (
    <div className="flex gap-2">
      <dt className="text-muted-foreground">{label}</dt>
      <dd>{children}</dd>
    </div>
  );
}
