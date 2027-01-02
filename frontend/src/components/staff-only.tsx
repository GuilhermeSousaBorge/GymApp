"use client";

import type { ReactNode } from "react";

import { useMe } from "@/features/auth/hooks";

/** O mesmo que o AdminOnly, para as telas da equipe (ADMIN e INSTRUCTOR). Quem protege os dados de verdade é o backend (403). */
export function StaffOnly({ children }: { children: ReactNode }) {
  const me = useMe();
  if (me.isPending) return <p>Carregando...</p>;
  if (me.data?.role !== "ADMIN" && me.data?.role !== "INSTRUCTOR") {
    return <p role="alert">Você não tem permissão para ver esta página.</p>;
  }
  return <>{children}</>;
}
