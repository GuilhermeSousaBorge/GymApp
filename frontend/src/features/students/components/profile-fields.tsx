import { useId } from "react";
import type { FieldErrors, UseFormRegister } from "react-hook-form";

import type { UpdateStudentFormData } from "../schemas";

type Props = {
  register: UseFormRegister<UpdateStudentFormData>;
  errors: FieldErrors<UpdateStudentFormData>;
};

/** Nome + dados opcionais: iguais no cadastro e na edição. */
export function ProfileFields({ register, errors }: Props) {
  // useId: o Next mantém telas anteriores escondidas no DOM, ids fixos se repetiriam
  const id = useId();
  return (
    <>
      <label htmlFor={`${id}-name`}>Nome</label>
      <input id={`${id}-name`} {...register("name")} />
      {errors.name && <p data-field-error="name">{errors.name.message}</p>}

      <label htmlFor={`${id}-birthDate`}>Data de nascimento</label>
      <input id={`${id}-birthDate`} type="date" {...register("birthDate")} />
      {errors.birthDate && <p data-field-error="birthDate">{errors.birthDate.message}</p>}

      <label htmlFor={`${id}-phone`}>Telefone</label>
      <input id={`${id}-phone`} type="tel" {...register("phone")} />
      {errors.phone && <p data-field-error="phone">{errors.phone.message}</p>}

      <label htmlFor={`${id}-healthNotes`}>Observações de saúde</label>
      <textarea id={`${id}-healthNotes`} {...register("healthNotes")} />
      {errors.healthNotes && <p data-field-error="healthNotes">{errors.healthNotes.message}</p>}
    </>
  );
}
