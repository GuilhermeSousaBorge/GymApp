import type { ChargeStatus, PaymentMethod } from "@/lib/api/types";

export const STATUS_LABEL: Record<ChargeStatus, string> = {
  PENDING: "Pendente",
  OVERDUE: "Atrasada",
  PAID: "Paga",
  CANCELLED: "Cancelada",
};

export const METHOD_LABEL: Record<PaymentMethod, string> = {
  PIX: "Pix",
  CARD: "Cartão",
  CASH: "Dinheiro",
  BOLETO: "Boleto",
};
