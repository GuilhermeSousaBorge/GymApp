"use client";

import type { Student } from "@/lib/api/types";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useForm } from "react-hook-form";
import { EnrollFormData, enrollSchema } from "../schemas";
import { enroll } from "../api";
import { listPlans } from "@/features/plans/api";
import { applyApiError, formMessage } from "@/lib/forms/apply-api-error";
import Message from "@/components/ui/message";
import { EnrollFields } from "./enroll-fields";
import { zodResolver } from "@hookform/resolvers/zod";
import { Button } from "@/components/ui/button";

const FIELD_BY_CODE = {
  PLAN_INACTIVE: "planId",
  PLAN_NOT_FOUND: "planId",
  INVALID_START_DATE: "startsOn",
} as const;


export function EnrollForm({ student }: { student: Student }) {

  const queryClient = useQueryClient();
  const {register, handleSubmit, setError, formState: {errors}} = useForm<EnrollFormData>({
    resolver: zodResolver(enrollSchema),
    defaultValues: {planId: "", startsOn: ""}
  });

  const plans = useQuery({
    queryKey: ["plans", {page: 0, q: "", size: 100, active: true}],
    queryFn: () => listPlans({page: 0, q: "", size: 100, active: true})
  })
  
  const mutation = useMutation({
    mutationFn: enroll,
    onSuccess: () => {
      queryClient.invalidateQueries({queryKey: ["memberships", student.id]})
    },
    onError: (error) => applyApiError<EnrollFormData>(error, setError, FIELD_BY_CODE) 
  })

  if (plans.isPending) return <p>Carregando planos...</p>;
  if (plans.isError) return <Message role="alert" variant="error">{plans.error.message}</Message>;
  if (plans.data.content.length == 0) return <Message variant="empty">Nenhum plano ativo. Cadastre um plano antes de matricular.</Message>

  const message = formMessage(mutation.error, FIELD_BY_CODE);
  
  
  return (
    <div>
      {message && <Message role="alert" variant="error">{message}</Message>}
      <form 
        noValidate 
        onSubmit={handleSubmit((data) => mutation.mutate({planId: data.planId, studentId: student.id, startsOn: data.startsOn || undefined}))}
        className="flex max-w-xl flex-col gap-4.5"
      >
        <EnrollFields errors={errors} plans={plans.data.content} register={register}/>
        <Button type="submit" disabled={mutation.isPending} className="self-start">Matricular</Button>
      </form>
    </div>
  );
}
