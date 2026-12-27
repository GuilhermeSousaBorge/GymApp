"use client"

import { PaginatedTable } from "@/components/data-table/paginated-table";
import PageHeader from "@/components/layout/page-header";
import { listPlans } from "../api";
import Link from "next/link";
import { buttonVariants } from "@/components/ui/button";
import { periodLabel } from "../period";
import StatusBadge from "@/components/status-badge";
import { formatMoney } from "@/lib/money";


export function PlansList(){

  return(
    <div className="flex flex-col gap-7">
      <PageHeader title="Planos">
        <Link href="/planos/novo" className={buttonVariants()}>Novo plano</Link>
      </PageHeader>
      <PaginatedTable
        queryKey="plans"
        fetchPage={listPlans}
        rowKey={(plan) => plan.id}
        columns={[
          {header: "Nome", cell: (plan) => (
            <Link href={`/planos/${plan.id}`}>{plan.name}</Link>
          )},
          {header: "Preço", cell: (plan) => formatMoney(plan.priceCents)},
          {header: "Período", cell: (plan) => periodLabel(plan.periodMonths)},
          {header: "Status", cell: (plan) => (
            <StatusBadge status={plan.active ? "ACTIVE" : "INACTIVE"}/>
          )},
        ]}
        />
    </div>
  )
}