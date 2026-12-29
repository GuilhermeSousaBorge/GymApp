import type { FieldErrors, UseFormRegister } from "react-hook-form";

import { Field, SelectField } from "@/components/ui/field";
import { METHOD_LABEL } from "../labels";
import type { PayFormInput } from "../schemas";

type Props = {
  register: UseFormRegister<PayFormInput>;
  errors: FieldErrors<PayFormInput>;
};

export function PayFields({ register, errors }: Props) {
  return (
    <>
      <SelectField label="Forma de pagamento" error={errors.method?.message} {...register("method")}>
        <option value="">Selecione</option>
        {Object.entries(METHOD_LABEL).map(([value, label]) => (
          <option key={value} value={value}>
            {label}
          </option>
        ))}
      </SelectField>
      <Field label="Pago em (se vazio, hoje)" type="date" error={errors.paidOn?.message} {...register("paidOn")} />
    </>
  );
}
