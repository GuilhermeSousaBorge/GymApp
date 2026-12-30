"use client";

import { useQuery } from "@tanstack/react-query";
import { listMyCharges } from "../api";
import Message from "@/components/ui/message";
import { nextCharge } from "../next-charge";
import { formatDate } from "@/lib/date";
import { formatMoney } from "@/lib/money";

// F11, passo 3: escreva aqui (e apague este comentário)
export function NextChargeNotice() {

  const myNextCharge = useQuery({
    queryKey: ["my-charges", "next"],
    queryFn: () => listMyCharges({page: 0, size: 100})
  })

  if(myNextCharge.isPending) return <p>Carregando...</p>
  if(myNextCharge.isError) return <Message variant="error" role="alert">{myNextCharge.error.message}</Message>

  const next = nextCharge(myNextCharge.data.content);

  if(next?.status === "OVERDUE") return <Message variant="error" role="alert">{`Mensalidade atrasada: venceu em ${formatDate(next.dueDate)}, ${formatMoney(next.amountCents)}. Fale com a recepção.`}</Message>

  if(next?.status === "PENDING") return <Message variant="success">{`Próximo vencimento: ${formatDate(next.dueDate)}, ${formatMoney(next.amountCents)}.`}</Message>

  return (<Message variant="success">Nenhuma mensalidade em aberto.</Message>);
}
