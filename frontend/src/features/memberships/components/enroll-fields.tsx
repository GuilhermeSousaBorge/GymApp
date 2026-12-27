import type { FieldErrors, UseFormRegister } from "react-hook-form";

import { Field, SelectField } from "@/components/ui/field";
import { periodLabel } from "@/features/plans/period";
import type { Plan } from "@/lib/api/types";
import { formatMoney } from "@/lib/money";
import type { EnrollFormData } from "../schemas";

type Props = {
  plans: Plan[];
  register: UseFormRegister<EnrollFormData>;
  errors: FieldErrors<EnrollFormData>;
};

export function EnrollFields({ plans, register, errors }: Props) {
  return (
    <>
      <SelectField label="Plano" error={errors.planId?.message} {...register("planId")}>
        <option value="">Selecione</option>
        {plans.map((plan) => (
          <option key={plan.id} value={plan.id}>
            {plan.name} ({formatMoney(plan.priceCents)}, {periodLabel(plan.periodMonths)})
          </option>
        ))}
      </SelectField>
      <Field label="Início (se vazio, hoje)" type="date" error={errors.startsOn?.message} {...register("startsOn")} />
    </>
  );
}
