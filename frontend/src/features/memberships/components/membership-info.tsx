import type { ReactNode } from "react";

import { periodLabel } from "@/features/plans/period";
import type { Membership } from "@/lib/api/types";
import { formatDate } from "@/lib/date";
import { formatMoney } from "@/lib/money";

/** Os dados da matrícula ativa. O preço é o do dia da matrícula, não o atual do plano. */
export function MembershipInfo({ membership }: { membership: Membership }) {
  return (
    <dl className="flex flex-wrap gap-x-8 gap-y-2">
      <Item label="Plano">{membership.planName}</Item>
      <Item label="Valor">{formatMoney(membership.priceCents)}</Item>
      <Item label="Período">{periodLabel(membership.periodMonths)}</Item>
      <Item label="Início">{formatDate(membership.startsOn)}</Item>
    </dl>
  );
}

function Item({ label, children }: { label: string; children: ReactNode }) {
  return (
    <div className="flex gap-2">
      <dt className="text-muted-foreground">{label}</dt>
      <dd>{children}</dd>
    </div>
  );
}
