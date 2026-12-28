"use client";

import { TextareaField } from "@/components/ui/field";
import type { Membership } from "@/lib/api/types";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { CancelFormData, cancelSchema } from "../schemas";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { zodResolver } from "@hookform/resolvers/zod";
import { cancelMembership } from "../api";
import { Button } from "@/components/ui/button";
import { formMessage } from "@/lib/forms/apply-api-error";
import Message from "@/components/ui/message";

export function CancelMembership({ membership }: { membership: Membership }) {

  const [open, setOpen] = useState(false);
  const queryClient = useQueryClient();
  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<CancelFormData>({
    resolver: zodResolver(cancelSchema),
    defaultValues: { reason: "" },
  });

  const mutation = useMutation({
    mutationFn: ({ id, reason }: { id: string; reason: string }) =>
      cancelMembership(id, reason),
    onSuccess: () => {
      queryClient.invalidateQueries({
        queryKey: ["memberships", membership.studentId],
      });
    },
  });

  const message = formMessage(mutation.error);

  if (!open)
    return (
      <Button variant="outline" className="self-start" onClick={() => setOpen(true)}>
        Cancelar matrícula
      </Button>
    );

  return (
    <div>
      {message && (
        <Message role="alert" variant="error">
          {message}
        </Message>
      )}
      <form
        noValidate
        onSubmit={handleSubmit((data) => mutation.mutate({id: membership.id, reason: data.reason}))}
        className="flex max-w-xl flex-col gap-4.5"
      >
        <TextareaField
          label="Motivo"
          error={errors.reason?.message}
          {...register("reason")}
        />
        <div className="flex flex-wrap gap-3">
          <Button type="button" variant="outline" onClick={() => setOpen(false)}>Voltar</Button>
          <Button type="submit" disabled={mutation.isPending} className="bg-destructive text-white hover:bg-destructive/90">Confirmar cancelamento</Button>
        </div>
      </form>
    </div>
  );
}
