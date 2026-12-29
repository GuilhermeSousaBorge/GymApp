"use client";

import type { ChargeSummary } from "@/lib/api/types";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { ReasonFormData, reasonSchema } from "../schemas";
import { zodResolver } from "@hookform/resolvers/zod";
import { CancelFormData } from "@/features/memberships/schemas";
import { useForm } from "react-hook-form";
import { formMessage } from "@/lib/forms/apply-api-error";
import Message from "@/components/ui/message";
import { TextareaField } from "@/components/ui/field";
import { DialogButtons } from "./charge-dialog";

type Props = {
  charge: ChargeSummary;
  /** cancelCharge ou reopenCharge: os dois recebem o id e o motivo */
  action: (id: string, reason: string) => Promise<void>;
  confirmLabel: string;
  onDone: () => void;
};

export function ReasonForm({ charge, action, confirmLabel, onDone }: Props) {

  const queryClient = useQueryClient();
  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<CancelFormData>({
    resolver: zodResolver(reasonSchema),
    defaultValues: { reason: "" },
  });

  const mutation = useMutation({
    mutationFn: (data: ReasonFormData) => action(charge.id, data.reason),
    onSuccess: () => {
      queryClient.invalidateQueries({queryKey: ["charges"]})
      queryClient.invalidateQueries({queryKey: ["billing-summary"]})
      onDone()
    }
  })

  const message = formMessage(mutation.error);

  
  return (
    <div>
      {message && (
        <Message role="alert" variant="error">
          {message}
        </Message>
      )}
      <form
        noValidate
        onSubmit={handleSubmit((data) => mutation.mutate({reason: data.reason}))}
        className="flex max-w-xl flex-col gap-4.5"
      >
        <TextareaField
          label="Motivo"
          error={errors.reason?.message}
          {...register("reason")}
        />
        <div className="flex flex-wrap gap-3">
          <DialogButtons confirmLabel={confirmLabel} pending={mutation.isPending} />
        </div>
      </form>
    </div>
  );
}
