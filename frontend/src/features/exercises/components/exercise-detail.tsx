"use client";

import { useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { useParams } from "next/navigation";
import type { ReactNode } from "react";

import PageHeader from "@/components/layout/page-header";
import Message from "@/components/ui/message";
import { getExercise } from "../api";
import { EditExerciseForm } from "./edit-exercise-form";
import { ExerciseStatus } from "./exercise-status";

export function ExerciseDetail() {
  const { id } = useParams<{ id: string }>();
  const exercise = useQuery({
    queryKey: ["exercise", id],
    queryFn: () => getExercise(id),
    retry: false,
  });

  if (exercise.isPending) return <p>Carregando...</p>;
  if (exercise.isError) return <Message role="alert" variant="error">{exercise.error.message}</Message>;

  const data = exercise.data;

  return (
    <div className="flex flex-col gap-7">
      <Link href="/exercicios" className="text-sm underline underline-offset-4">
        Voltar para a lista
      </Link>
      <PageHeader title={data.name} />
      {/* key: trocar de exercício recria os formulários, sem mensagem do anterior */}
      <div key={data.id} className="flex flex-col gap-7">
        <Section title="Editar dados" description="A mudança vale também para as fichas que usam o exercício.">
          <EditExerciseForm exercise={data} />
        </Section>
        <Section title="Status" description="Exercício inativo não entra em fichas novas.">
          <ExerciseStatus exercise={data} />
        </Section>
      </div>
    </div>
  );
}

function Section({ title, description, children }: { title: string; description: string; children: ReactNode }) {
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
