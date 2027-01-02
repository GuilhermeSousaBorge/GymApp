import type { FieldErrors, UseFormRegister } from "react-hook-form";

import { Field, SelectField, TextareaField } from "@/components/ui/field";
import { MUSCLE_GROUP_LABEL, MUSCLE_GROUPS } from "../labels";
import type { ExerciseFormInput } from "../schemas";

type Props = {
  register: UseFormRegister<ExerciseFormInput>;
  errors: FieldErrors<ExerciseFormInput>;
};

/** Os mesmos campos no cadastro e na edição. */
export function ExerciseFields({ register, errors }: Props) {
  return (
    <>
      <Field label="Nome" autoComplete="off" error={errors.name?.message} {...register("name")} />
      <SelectField label="Grupo muscular" error={errors.muscleGroup?.message} {...register("muscleGroup")}>
        <option value="">Escolha</option>
        {MUSCLE_GROUPS.map((group) => (
          <option key={group} value={group}>
            {MUSCLE_GROUP_LABEL[group]}
          </option>
        ))}
      </SelectField>
      <Field
        label="Equipamento (opcional)"
        autoComplete="off"
        error={errors.equipment?.message}
        {...register("equipment")}
      />
      <TextareaField
        label="Instruções (opcional)"
        error={errors.instructions?.message}
        {...register("instructions")}
      />
      <Field
        label="Link do vídeo (opcional)"
        type="url"
        placeholder="https://"
        autoComplete="off"
        error={errors.videoUrl?.message}
        {...register("videoUrl")}
      />
    </>
  );
}
