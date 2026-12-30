"use client";

import { PaginatedTable } from "@/components/data-table/paginated-table";
import { formatDate } from "@/lib/date";
import { formatMoney } from "@/lib/money";
import { listMyCharges } from "../api";
import { METHOD_LABEL } from "../labels";
import { ChargeStatusBadge } from "./charge-status-badge";

export function MyCharges() {
  return (
    <PaginatedTable
      queryKey="my-charges"
      fetchPage={({ page }) => listMyCharges({ page })}
      rowKey={(charge) => charge.id}
      columns={[
        { header: "Vencimento", cell: (charge) => formatDate(charge.dueDate) },
        { header: "Valor", cell: (charge) => formatMoney(charge.amountCents) },
        { header: "Status", cell: (charge) => <ChargeStatusBadge status={charge.status} /> },
        {
          header: "Pagamento",
          className: "hidden sm:table-cell",
          cell: (charge) =>
            charge.paidOn && charge.method ? `${METHOD_LABEL[charge.method]} em ${formatDate(charge.paidOn)}` : "-",
        },
      ]}
    />
  );
}
