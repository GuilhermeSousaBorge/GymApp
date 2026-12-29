"use client";

import type { ChargeSummary } from "@/lib/api/types";

type Props = {
  charge: ChargeSummary;
  /** cancelCharge ou reopenCharge: os dois recebem o id e o motivo */
  action: (id: string, reason: string) => Promise<void>;
  confirmLabel: string;
  onDone: () => void;
};

/* eslint-disable @typescript-eslint/no-unused-vars */
// F10, passo 5: escreva aqui (e apague este comentário e o de cima)
export function ReasonForm({ charge, action, confirmLabel, onDone }: Props) {
  return null;
}
