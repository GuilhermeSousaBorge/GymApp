"use client";

import { useQuery } from "@tanstack/react-query";
import { getSummary } from "../api";
import Message from "@/components/ui/message";
import { MoneyCard } from "./money-card";
import { formatMonth } from "@/lib/date";
import { ALL_MONTHS } from "../filters";

export function SummaryPanel({ month }: { month: string }) {
  const summary = useQuery({
    queryKey: ["billing-summary", month],
    queryFn: () => getSummary(month === ALL_MONTHS ? undefined : month),
  });

  if (summary.isPending) return <p>Carregando...</p>;
  if (summary.isError)
    return (
      <Message role="alert" variant="error">
        {summary.error.message}
      </Message>
    );

  return (
    <div className="grid gap-5 sm:grid-cols-3">
      <MoneyCard
        cents={summary.data.receivedCents}
        hint={`em ${formatMonth(summary.data.month)}`}
        label="Recebido"
        className="bg-primary"
      />
      <MoneyCard
        cents={summary.data.pendingCents}
        hint={`em ${formatMonth(summary.data.month)}`}
        href={`/financeiro?month=${summary.data.month}&status=PENDING`}
        label="A receber"
      />
      <MoneyCard
        cents={summary.data.overdueCents}
        hint={"de todos os meses"}
        label="Atrasado"
        href={`/financeiro?month=${ALL_MONTHS}&status=OVERDUE`}
      />
    </div>
  );
}
