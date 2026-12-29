"use client";

import type { ChargeSummary } from "@/lib/api/types";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { PayFormData, PayFormInput, paySchema } from "../schemas";
import { zodResolver } from "@hookform/resolvers/zod";
import { payCharge } from "../api";
import { applyApiError, formMessage } from "@/lib/forms/apply-api-error";
import { PayFields } from "./pay-fields";
import Message from "@/components/ui/message";
import { DialogButtons } from "./charge-dialog";


const FIELD_BY_CODE = {
  INVALID_PAID_ON: "paidOn",
  INVALID_PAY_METHOD: "method",
} as const;

export function PayForm({ charge, onDone }: { charge: ChargeSummary; onDone: () => void }) {

  const queryClient = useQueryClient();

  const {register, handleSubmit, setError, formState: {errors}} = useForm<PayFormInput, unknown, PayFormData>({
    resolver: zodResolver(paySchema),
    defaultValues: {method: "", paidOn: ""}
  })

  const mutation = useMutation({
    mutationFn: (data: PayFormData) => payCharge(charge.id, { method: data.method, paidOn: data.paidOn || undefined}),
    onSuccess: () => {
      queryClient.invalidateQueries({queryKey: ["charges"]})
      queryClient.invalidateQueries({queryKey: ["billing-summary"]})
      onDone()
    },
    onError: (error) => applyApiError<PayFormData>(error, setError, FIELD_BY_CODE) 
  })

  const message = formMessage(mutation.error, FIELD_BY_CODE);

  return (
    <form 
      noValidate 
      onSubmit={handleSubmit((data) => mutation.mutate({method: data.method, paidOn: data.paidOn}))} 
      className="flex max-w-xl flex-col gap-4.5"
    >
      <PayFields register={register} errors={errors} />
      {message && <Message role="alert" variant="error">{message}</Message>}
      <DialogButtons confirmLabel="Confirmar baixa" pending={mutation.isPending} />
    </form>
  );
}