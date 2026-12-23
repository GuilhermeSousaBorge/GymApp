import type { FieldValues, Path, UseFormSetError } from "react-hook-form";

import { ApiError } from "@/lib/api/errors";

/**
 * Leva um erro da API para o campo certo do formulário.
 *
 * - VALIDATION_ERROR traz a lista `errors` (campo + mensagem).
 * - Erros de regra (ex.: CPF_ALREADY_IN_USE) só trazem o `code`; o mapa
 *   `fieldByCode` diz em qual campo cada um deve aparecer.
 *
 * O que não couber em nenhum campo continua na mensagem geral (ver formMessage).
 */
export function applyApiError<T extends FieldValues>(
  error: unknown,
  setError: UseFormSetError<T>,
  fieldByCode: Record<string, Path<T>> = {},
): void {
  if (!(error instanceof ApiError)) return;

  for (const fieldError of error.errors) {
    setError(fieldError.field as Path<T>, { message: fieldError.message });
  }

  const field = fieldByCode[error.code];
  if (field) setError(field, { message: error.message });
}

/** Mensagem geral do formulário, ou null se o erro já está num campo. */
export function formMessage(error: unknown, fieldByCode: Record<string, string> = {}): string | null {
  if (!error) return null;
  if (!(error instanceof ApiError)) return "Não foi possível falar com o servidor";
  if (error.errors.length > 0 || fieldByCode[error.code]) return null;
  return error.message;
}
