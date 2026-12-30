"use client";

import type { ReactNode } from "react";

import { useMe } from "@/features/auth/hooks";

/** O mesmo que o AdminOnly, para as telas do aluno. Quem protege os dados de verdade é o backend (403). */
export function StudentOnly({ children }: { children: ReactNode }) {
  const me = useMe();
  if (me.isPending) return <p>Carregando...</p>;
  if (me.data?.role !== "STUDENT") return <p role="alert">Você não tem permissão para ver esta página.</p>;
  return <>{children}</>;
}
