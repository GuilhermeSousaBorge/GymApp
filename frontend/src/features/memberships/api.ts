import { api } from "@/lib/api/client";
import { queryString } from "@/lib/api/query-string";
import type { CreateMembershipInput, Membership, PageResponse } from "@/lib/api/types";

/** Da mais nova para a mais antiga. 100 é o teto da API; ninguém chega a tantas matrículas. */
export const listMemberships = (studentId: string) =>
  api<PageResponse<Membership>>(`/api/students/${studentId}/memberships${queryString({ size: 100 })}`);

/** A ativa de quem está logado. Sem nenhuma, a API responde 404 MEMBERSHIP_NOT_FOUND. */
export const getMyMembership = () => api<Membership>("/api/me/membership");

export const enroll = (input: CreateMembershipInput) =>
  api<Membership>("/api/memberships", { method: "POST", body: input });

export const cancelMembership = (id: string, reason: string) =>
  api<void>(`/api/memberships/${id}/cancel`, { method: "POST", body: { reason } });
