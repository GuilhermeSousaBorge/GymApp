"use client";

import Link from "next/link";
import { useSearchParams } from "next/navigation";

import { PaginatedTable } from "@/components/data-table/paginated-table";
import PageHeader from "@/components/layout/page-header";
import { formatDate } from "@/lib/date";
import { formatMoney } from "@/lib/money";
import { listCharges } from "../api";
import { ALL_MONTHS, readFilters } from "../filters";
import { METHOD_LABEL } from "../labels";
import { ChargeActions } from "./charge-actions";
import { ChargeFilters } from "./charge-filters";
import { ChargeStatusBadge } from "./charge-status-badge";
import { SummaryPanel } from "./summary-panel";

export function ChargesPage() {
  // a URL é a única dona dos filtros: a tabela, os campos e o resumo leem daqui
  const { month, status } = readFilters(useSearchParams());

  return (
    <div className="flex flex-col gap-7">
      <PageHeader title="Financeiro" />
      <SummaryPanel month={month} />
      <ChargeFilters month={month} status={status} />
      <PaginatedTable
        queryKey="charges"
        filters={{ month, status }}
        fetchPage={({ page, q }) =>
          listCharges({ page, q, status, month: month === ALL_MONTHS ? undefined : month })
        }
        rowKey={(charge) => charge.id}
        searchLabel="Buscar por nome do aluno"
        columns={[
          {
            header: "Aluno",
            cell: (charge) => (
              <>
                <Link href={`/alunos/${charge.studentId}`} className="font-medium whitespace-normal underline underline-offset-4">
                  {charge.studentName}
                </Link>
                {/* no celular a coluna de vencimento some, então a data vem abaixo do nome */}
                <span className="block text-sm text-muted-foreground sm:hidden">{formatDate(charge.dueDate)}</span>
              </>
            ),
          },
          { header: "Vencimento", cell: (charge) => formatDate(charge.dueDate), className: "hidden sm:table-cell" },
          { header: "Valor", cell: (charge) => formatMoney(charge.amountCents) },
          { header: "Status", cell: (charge) => <ChargeStatusBadge status={charge.status} /> },
          {
            header: "Pagamento",
            className: "hidden md:table-cell",
            cell: (charge) =>
              charge.paidOn && charge.method ? `${METHOD_LABEL[charge.method]} em ${formatDate(charge.paidOn)}` : "-",
          },
          { header: "Ações", cell: (charge) => <ChargeActions charge={charge} /> },
        ]}
      />
    </div>
  );
}
