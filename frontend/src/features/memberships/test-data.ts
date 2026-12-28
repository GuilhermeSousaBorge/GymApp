import { json } from "@/test/fake-api";

/** Dados falsos usados nos testes de matrícula. */
export const student = {
  id: "s1",
  userId: "u1",
  name: "Ana Souza",
  email: "ana@gymapp.com",
  cpf: "529.982.247-25",
  status: "ACTIVE" as "ACTIVE" | "PENDING" | "INACTIVE",
};

export const active = {
  id: "m2",
  studentId: "s1",
  planId: "p1",
  planName: "Trimestral",
  priceCents: 27000,
  periodMonths: 3,
  status: "ACTIVE" as const,
  startsOn: "2027-01-10",
  endsOn: null,
};

export const cancelled = {
  ...active,
  id: "m1",
  planName: "Mensal antigo",
  priceCents: 9000,
  periodMonths: 1,
  status: "CANCELLED" as const,
  startsOn: "2026-03-01",
  endsOn: "2026-08-15",
};

export const plan = { id: "p1", name: "Trimestral", priceCents: 27000, periodMonths: 3, active: true };

export const page = (content: unknown[]) =>
  json(200, { content, page: 0, size: 100, totalElements: content.length, totalPages: 1 });
