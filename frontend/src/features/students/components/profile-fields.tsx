import type { FieldErrors, UseFormRegister } from "react-hook-form";

import type { UpdateStudentFormData } from "../schemas";
import { Field, TextareaField } from "@/components/ui/field";

type Props = {
  register: UseFormRegister<UpdateStudentFormData>;
  errors: FieldErrors<UpdateStudentFormData>;
};

/** Nome + dados opcionais: iguais no cadastro e na edição. */
export function ProfileFields({ register, errors }: Props) {

  return (
    <>
      <Field
        label="Nome"
        autoComplete="off"
        error={errors.name?.message}
        {...register("name")}
      />

      <div className="grid gap-4.5 sm:grid-cols-2">
        <Field
          label="Data de nascimento"
          type="date"
          autoComplete="off"
          error={errors.birthDate?.message}
          {...register("birthDate")}
        />

        <Field
          label="Telefone"
          type="tel"
          autoComplete="off"
          error={errors.phone?.message}
          {...register("phone")}
        />
      </div>

      <TextareaField
        label="Observações de saúde"
        rows={3}
        error={errors.healthNotes?.message}
        {...register("healthNotes")}
      />
    </>
  );
}
