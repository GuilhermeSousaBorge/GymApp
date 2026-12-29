import type { ChargeStatus } from "@/lib/api/types";
import { addMonths, currentMonth } from "@/lib/date";
import { STATUS_LABEL } from "./labels";

/** O que vai na URL para ver todos os meses. Sem nada na URL, vale o mês de hoje. */
export const ALL_MONTHS = "todos";

/** Lê os filtros da URL (?month=&status=). Lixo na URL é ignorado. */
export function readFilters(params: { get(name: string): string | null }) {
  const month = params.get("month") ?? "";
  const status = params.get("status") ?? "";
  return {
    month: month === ALL_MONTHS || /^\d{4}-(0[1-9]|1[0-2])$/.test(month) ? month : currentMonth(),
    status: Object.hasOwn(STATUS_LABEL, status) ? (status as ChargeStatus) : undefined,
  };
}

/** Do mês que vem até um ano atrás. O escolhido entra mesmo se estiver fora dessa faixa. */
export function monthOptions(selected: string): string[] {
  const months = Array.from({ length: 14 }, (_, i) => addMonths(currentMonth(), 1 - i));
  if (selected === ALL_MONTHS || months.includes(selected)) return months;
  return [...months, selected].sort().reverse();
}
