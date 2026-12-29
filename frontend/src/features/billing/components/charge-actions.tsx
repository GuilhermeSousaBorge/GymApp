"use client";

import type { ChargeSummary } from "@/lib/api/types";
import { cancelCharge, reopenCharge } from "../api";
import { ChargeDialog } from "./charge-dialog";
import { PayForm } from "./pay-form";
import { ReasonForm } from "./reason-form";

/** O que dá para fazer com a mensalidade depende só do status dela, igual ao backend. */
export function ChargeActions({ charge }: { charge: ChargeSummary }) {
  if (charge.status === "CANCELLED") return null;

  if (charge.status === "PAID")
    return (
      <ChargeDialog charge={charge} title="Desfazer baixa">
        {(close) => <ReasonForm charge={charge} action={reopenCharge} confirmLabel="Confirmar" onDone={close} />}
      </ChargeDialog>
    );

  return (
    <div className="flex flex-col items-start gap-2 sm:flex-row">
      <ChargeDialog charge={charge} title="Dar baixa">
        {(close) => <PayForm charge={charge} onDone={close} />}
      </ChargeDialog>
      <ChargeDialog charge={charge} title="Cancelar mensalidade">
        {(close) => <ReasonForm charge={charge} action={cancelCharge} confirmLabel="Confirmar" onDone={close} />}
      </ChargeDialog>
    </div>
  );
}
