import { api } from "@/lib/api/client";
import { queryString } from "@/lib/api/query-string";
import type { BillingSummary, ChargeStatus, ChargeSummary, PageResponse, PayChargeInput } from "@/lib/api/types";

type ListParams = { page: number; q: string; month?: string; status?: ChargeStatus };

export const listCharges = ({ page, q, month, status }: ListParams) =>
  api<PageResponse<ChargeSummary>>(`/api/charges${queryString({ page, q, month, status })}`);

/** Sem mês, a API usa o de hoje. */
export const getSummary = (month?: string) => api<BillingSummary>(`/api/billing/summary${queryString({ month })}`);

export const payCharge = (id: string, input: PayChargeInput) =>
  api<void>(`/api/charges/${id}/pay`, { method: "POST", body: input });

export const cancelCharge = (id: string, reason: string) =>
  api<void>(`/api/charges/${id}/cancel`, { method: "POST", body: { reason } });

export const reopenCharge = (id: string, reason: string) =>
  api<void>(`/api/charges/${id}/reopen`, { method: "POST", body: { reason } });
