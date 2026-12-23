import type { UpdateStudentFormData } from "./schemas";

/**
 * Campo vazio não vai no JSON: o backend entende ausente como "sem valor"
 * (e no PUT isso apaga o que havia).
 */
export function profileInput(data: Pick<UpdateStudentFormData, "birthDate" | "phone" | "healthNotes">) {
  return {
    birthDate: data.birthDate || undefined,
    phone: data.phone || undefined,
    healthNotes: data.healthNotes || undefined,
  };
}
