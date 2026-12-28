import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import type { Membership } from "@/lib/api/types";
import { formatDate } from "@/lib/date";
import { formatMoney } from "@/lib/money";

/** As matrículas já canceladas. Sem nenhuma, não mostra nada. */
export function MembershipHistory({ memberships }: { memberships: Membership[] }) {
  if (memberships.length === 0) return null;

  return (
    <div className="flex flex-col gap-3">
      <h3 className="font-medium">Matrículas anteriores</h3>
      <div className="overflow-hidden rounded-lg border">
        <Table aria-label="Matrículas anteriores">
          <TableHeader className="bg-muted">
            <TableRow>
              <TableHead scope="col">Plano</TableHead>
              <TableHead scope="col">Valor</TableHead>
              <TableHead scope="col">Início</TableHead>
              <TableHead scope="col">Fim</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {memberships.map((membership) => (
              <TableRow key={membership.id}>
                <TableCell>{membership.planName}</TableCell>
                <TableCell>{formatMoney(membership.priceCents)}</TableCell>
                <TableCell>{formatDate(membership.startsOn)}</TableCell>
                <TableCell>{membership.endsOn ? formatDate(membership.endsOn) : "-"}</TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </div>
    </div>
  );
}
