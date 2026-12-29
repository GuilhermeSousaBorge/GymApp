import type { ChargeSummary } from "@/lib/api/types";

/** Dados falsos usados nos testes do financeiro. */
export const pending: ChargeSummary = {
  id: "c1",
  studentId: "s1",
  studentName: "Maria Oliveira",
  amountCents: 9000,
  dueDate: "2027-01-31",
  status: "PENDING",
  paidOn: null,
  method: null,
};

export const overdue: ChargeSummary = { ...pending, id: "c2", dueDate: "2027-01-05", status: "OVERDUE" };

export const paid: ChargeSummary = { ...pending, id: "c3", status: "PAID", paidOn: "2027-01-30", method: "PIX" };

export const cancelled: ChargeSummary = { ...pending, id: "c4", status: "CANCELLED" };

export const summary = { month: "2027-01", receivedCents: 27000, pendingCents: 9000, overdueCents: 123456 };
