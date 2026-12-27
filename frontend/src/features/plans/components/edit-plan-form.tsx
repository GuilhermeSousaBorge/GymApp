import { Plan } from "@/lib/api/types";
import { createPlanSchema, PlanFormData, PlanFormInput } from "../schema";
import { useForm } from "react-hook-form";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { zodResolver } from "@hookform/resolvers/zod";
import { updatePlan } from "../api";
import { applyApiError, formMessage } from "@/lib/forms/apply-api-error";
import { moneyInput } from "@/lib/money";
import { PlanFields } from "./plan-fields";
import Message from "@/components/ui/message";
import { Button } from "@/components/ui/button";
import { FIELD_BY_CODE } from "./new-plan-form";


export const EditPlanForm = ({plan} : {plan: Plan}) => {

  const queryClient = useQueryClient();
  const { register, handleSubmit, setError, formState: { errors } } = useForm<PlanFormInput, unknown, PlanFormData>({
    resolver: zodResolver(createPlanSchema),
    // values (e não defaultValues): acompanha o aluno quando ele é recarregado
    values: {
      name: plan.name,
      priceCents: moneyInput(plan.priceCents),
      periodMonths: String(plan.periodMonths)
    },
  });

  const mutation = useMutation({
    mutationFn: (data: PlanFormData) =>
      updatePlan(plan.id, { name: data.name, priceCents: data.priceCents, periodMonths: data.periodMonths }),
    onSuccess: (updated) => {
      queryClient.setQueryData(["plan", plan.id], updated);
      queryClient.invalidateQueries({ queryKey: ["plans"] });
      queryClient.invalidateQueries({ queryKey: ["plan", plan.id] });
    },
    onError: (error) => applyApiError<PlanFormInput>(error, setError, FIELD_BY_CODE),
  });

  const message = formMessage(mutation.error, FIELD_BY_CODE);

  return(
    <form noValidate onSubmit={handleSubmit((data) => mutation.mutate(data))} className="flex max-w-xl flex-col gap-4.5">
      <PlanFields register={register} errors={errors} />
      {message && <Message role="alert" variant="error">{message}</Message>}
      {mutation.isSuccess && <Message role="status" variant="success">Dados salvos.</Message>}
      <Button type="submit" disabled={mutation.isPending} className="self-start">Salvar</Button>
    </form>
  )
  
}