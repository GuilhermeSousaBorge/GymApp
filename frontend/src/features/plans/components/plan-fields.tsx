import { Field, SelectField } from "@/components/ui/field";
import { FieldErrors, UseFormRegister } from "react-hook-form";
import { PlanFormInput } from "../schema";
import { periodLabel } from "../period";

type Props = {
  register: UseFormRegister<PlanFormInput>;
  errors: FieldErrors<PlanFormInput>;
};

export const PlanFields = ({ register, errors }: Props) => {
  return (
    <>
      <Field
        label="Nome"
        autoComplete="off"
        error={errors.name?.message}
        {...register("name")}
      />
      <Field
        label="Preço"
        autoComplete="off"
        inputMode="decimal"
        placeholder="270,00"
        error={errors.priceCents?.message}
        {...register("priceCents")}
      />
      <SelectField
        label="Período"
        error={errors.periodMonths?.message}
        {...register("periodMonths")}
      >
        {[1, 3, 12].map((months) => (
          <option key={months} value={months}>
            {periodLabel(months)}
          </option>
        ))}
      </SelectField>
    </>
  );
};
