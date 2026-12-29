"use client";

import { type ReactNode, useState } from "react";

import {
  AlertDialog,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogHeader,
  AlertDialogTitle,
  AlertDialogTrigger,
} from "@/components/ui/alert-dialog";
import { Button } from "@/components/ui/button";
import type { ChargeSummary } from "@/lib/api/types";
import { formatDate } from "@/lib/date";
import { formatMoney } from "@/lib/money";

type Props = {
  charge: ChargeSummary;
  /** texto do botão que abre e título do diálogo */
  title: string;
  /** o formulário; chame close quando der certo */
  children: (close: () => void) => ReactNode;
};

/** A moldura dos três diálogos da mensalidade. Fechar desmonta o formulário, então ele sempre abre limpo. */
export function ChargeDialog({ charge, title, children }: Props) {
  const [open, setOpen] = useState(false);

  return (
    <AlertDialog open={open} onOpenChange={setOpen}>
      <AlertDialogTrigger
        render={<Button variant="outline" size="sm" aria-label={`${title}: ${charge.studentName}, ${formatDate(charge.dueDate)}`} />}
      >
        {title}
      </AlertDialogTrigger>
      <AlertDialogContent>
        <AlertDialogHeader>
          <AlertDialogTitle className="text-2xl font-bold">{title}</AlertDialogTitle>
          <AlertDialogDescription>
            {charge.studentName}, {formatMoney(charge.amountCents)}, vencimento em {formatDate(charge.dueDate)}.
          </AlertDialogDescription>
        </AlertDialogHeader>
        {children(() => setOpen(false))}
      </AlertDialogContent>
    </AlertDialog>
  );
}

/** Os botões do pé do formulário: Voltar fecha, o outro envia. */
export function DialogButtons({ confirmLabel, pending }: { confirmLabel: string; pending: boolean }) {
  return (
    <div className="flex flex-wrap justify-end gap-3">
      <AlertDialogCancel type="button">Voltar</AlertDialogCancel>
      <Button type="submit" disabled={pending}>
        {confirmLabel}
      </Button>
    </div>
  );
}
