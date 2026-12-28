import { api } from "@/lib/api/client"
import { queryString } from "@/lib/api/query-string";
import type { PageResponse, Plan, PlanInput } from "@/lib/api/types"


export const listPlans = ({page, q, size, active}: { page: number; q: string; size?: number; active?: boolean}) => 
  api<PageResponse<Plan>>(`/api/plans${queryString({q, page, size, active})}`, {method: "GET", })

export const getPlan = (id: string) => api<Plan>(`/api/plans/${id}`,{ method: "GET"})

export const createPlan = (input: PlanInput)  => api<Plan>("/api/plans", {method: "POST", body: input})

export const updatePlan = (id: string, input: PlanInput) => api<Plan>(`/api/plans/${id}`, {method: "PUT", body: input})

export const activatePlan = (id: string) => api<void>(`/api/plans/${id}/activate`, {method: "POST"})

export const deactivatePlan = (id: string) => api<void>(`/api/plans/${id}/deactivate`, {method: "POST"})