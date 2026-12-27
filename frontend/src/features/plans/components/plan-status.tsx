"use client";

import { useMutation, useQueryClient } from "@tanstack/react-query";

import Message from "@/components/ui/message";
import { ConfirmDialog } from "@/components/confirm-dialog";
import type { Plan } from "@/lib/api/types";
import { activatePlan, deactivatePlan } from "../api";
import { Button } from "@/components/ui/button";
import { formMessage } from "@/lib/forms/apply-api-error";

export function PlanStatus({ plan }: { plan: Plan }) {
  const queryClient = useQueryClient();
  const mutation = useMutation({
    mutationFn: (target: Plan) =>
      target.active ? deactivatePlan(target.id) : activatePlan(target.id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["plans"] });
      queryClient.invalidateQueries({ queryKey: ["plan", plan.id] });
    },
  });

  const message = formMessage(mutation.error);

  return (
    <div className="flex flex-col items-start gap-4.5">
      {plan.active ? (
          <ConfirmDialog
            trigger="Desativar plano"
            confirmLabel="Desativar"
            disabled={mutation.isPending}
            title={`Desativar ${plan.name}?`}
            description="Ele deixa de aceitar novas matrículas."
            onConfirm={() => mutation.mutate(plan)}
          />
      ) : (
          <Button disabled={mutation.isPending} onClick={() => mutation.mutate(plan)}>Ativar plano</Button>
      )}
      {mutation.isSuccess && (
        <Message role="status" variant="success">
          Plano {mutation.variables.active ? "desativado" : "ativado"}.
        </Message>
      )}
      {message && (
        <Message role="alert" variant="error">
          {message}
        </Message>
      )}
    </div>
  );
}
