"use client"

import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useRouter } from "next/navigation";
import { useForm } from "react-hook-form";
import { createPlanSchema, PlanFormData, PlanFormInput } from "../schema";
import { zodResolver } from "@hookform/resolvers/zod";
import { createPlan } from "../api";
import { applyApiError, formMessage } from "@/lib/forms/apply-api-error";
import Message from "@/components/ui/message";
import { Button } from "@/components/ui/button";
import { PlanFields } from "./plan-fields";

export const FIELD_BY_CODE = {
  INVALID_PLAN_NAME: "name", 
  INVALID_PLAN_PRICE: "priceCents", 
  INVALID_MONEY: "priceCents", 
  INVALID_PLAN_PERIOD: "periodMonths"
} as const

const EMPTY = {name: "", priceCents: "", periodMonths: "1"}


export function NewPlanForm(){

  const router = useRouter()
  const queryClient = useQueryClient();
  const {register, handleSubmit, setError, reset, formState: {errors}} = useForm<PlanFormInput, unknown, PlanFormData>({
    resolver: zodResolver(createPlanSchema),
    defaultValues: EMPTY,
  });
  const mutation = useMutation({
    mutationFn: createPlan,
    onSuccess: () => {
      reset(EMPTY);
      queryClient.invalidateQueries({queryKey: ["plans"]})
      router.push("/planos")
    },
    onError: (error) => applyApiError<PlanFormData>(error, setError, FIELD_BY_CODE) 
  })

  const message = formMessage(mutation.error, FIELD_BY_CODE);

  return(
    <form 
      noValidate 
      onSubmit={handleSubmit((data) => mutation.mutate({name: data.name, priceCents: data.priceCents, periodMonths: data.periodMonths}))} 
      className="flex max-w-xl flex-col gap-4.5"
    >
      <PlanFields register={register} errors={errors} />
      {message && <Message role="alert" variant="error">{message}</Message>}
      <Button type="submit" disabled={mutation.isPending} className="self-start">Cadastrar plano</Button>
    </form>
  )
}