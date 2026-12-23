"use client"

import type { ReactNode } from "react";

import { useMe } from "@/features/auth/hooks";

/**
 * Esconde telas de ADMIN de quem não é. É só conveniência: quem protege
 * os dados de verdade é o backend (403).
 */
export function AdminOnly({ children }: { children: ReactNode }) {
  const me = useMe();
  if (me.isPending) return <p>Carregando...</p>;
  if (me.data?.role !== "ADMIN") return <p role="alert">Você não tem permissão para ver esta página.</p>;
  return <>{children}</>;
}
