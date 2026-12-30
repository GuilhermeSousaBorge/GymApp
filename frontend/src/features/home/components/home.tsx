"use client";

import Link from "next/link";

import PageHeader from "@/components/layout/page-header";
import { buttonVariants } from "@/components/ui/button";
import Message from "@/components/ui/message";
import { useMe } from "@/features/auth/hooks";
import { listInstructors } from "@/features/instructors/api";
import { listStudents } from "@/features/students/api";
import { StatCard } from "./stat-card";
import { SummaryPanel } from "@/features/billing/components/summary-panel";
import { currentMonth } from "@/lib/date";

const SHORTCUTS = [
  { label: "Novo aluno", href: "/alunos/novo" },
  { label: "Novo instrutor", href: "/instrutores/novo" },
  { label: "Ver alunos", href: "/alunos" },
];

/** Uma página por papel: cada um só pede o que o backend deixa ele ver. */
export function Home() {
  const me = useMe();

  if (!me.data) return null; // o AppShell já cuida do carregando e do sem sessão

  const { role } = me.data;
  const isAdmin = role === "ADMIN";

  return (
    <div className="flex flex-col gap-7">
      <PageHeader title="Início" />
      {isAdmin && <SummaryPanel month={currentMonth()} />}
      {role === "STUDENT" ? (
        <div className="flex flex-col items-start gap-5">
          <div className="w-full">
            <Message variant="empty">Seus treinos vão aparecer aqui.</Message>
          </div>
          <Link href="/minha-matricula" className={buttonVariants({ variant: "outline" })}>
            Ver minha matrícula
          </Link>
        </div>
      ) : (
        <div className="grid gap-5 sm:grid-cols-2">
          <StatCard
            label={isAdmin ? "Alunos cadastrados" : "Seus alunos"}
            href="/alunos"
            queryKey="students"
            fetchPage={listStudents}
            className="bg-primary"
          />
          {isAdmin && (
            <StatCard
              label="Instrutores cadastrados"
              href="/instrutores"
              queryKey="instructors"
              fetchPage={listInstructors}
            />
          )}
        </div>
      )}

      {isAdmin && (
        <section className="flex flex-col gap-3.5">
          <h2 className="font-heading text-2xl font-bold">O que você quer fazer?</h2>
          <div className="flex flex-wrap gap-3">
            {SHORTCUTS.map((shortcut) => (
              <Link key={shortcut.href} href={shortcut.href} className={buttonVariants({ variant: "outline" })}>
                {shortcut.label}
              </Link>
            ))}
          </div>
        </section>
      )}
    </div>
  );
}
