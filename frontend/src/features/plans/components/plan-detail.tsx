"use client"

import { useQuery } from "@tanstack/react-query";
import { useParams } from "next/navigation";
import { getPlan } from "../api";
import Message from "@/components/ui/message";
import Link from "next/link";
import PageHeader from "@/components/layout/page-header";
import { ReactNode } from "react";
import { Button } from "@/components/ui/button";
import { EditPlanForm } from "./edit-plan-form";
import { PlanStatus } from "./plan-status";


export const PlanDetail = () => {

  const { id } = useParams<{id: string}>();
  const plan = useQuery({
    queryKey: ["plan", id],
    queryFn: () => getPlan(id),
    retry: false
  });



  if(plan.isPending) return <p>Carregando...</p>
  if(plan.isError) return <Message role="alert" variant="error">{plan.error.message}</Message>

  const data = plan.data;
  
  return(
    <div className="flex flex-col gap-7">
      <Link href="/planos">Voltar para lista</Link>
      <PageHeader title={data.name} />
      <Section title="Editar dados" description="Mudar o preço não altera quem já está matriculado.">
        <EditPlanForm plan={data} />
      </Section>
      <Section title="Status" description="Plano inativo não aceita novas matrículas.">
        <PlanStatus plan={data} />
      </Section> 
    </div>
  )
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
    <section className="grid gap-5 border-t pt-7 md:grid-cols-[14rem_1fr] md:gap-10">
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