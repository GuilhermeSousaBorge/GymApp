"use client"

import { useId } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import { listInstructors } from "@/features/instructors/api";
import type { Student } from "@/lib/api/types";
import { formMessage } from "@/lib/forms/apply-api-error";
import { assignInstructor } from "../api";

export function InstructorSelect({ student }: { student: Student }) {
  // useId: o Next mantém telas anteriores escondidas no DOM, ids fixos se repetiriam
  const id = useId();
  const queryClient = useQueryClient();

  // 100 é o teto da API; uma academia só não deve passar disso
  const instructors = useQuery({
    queryKey: ["instructors", { page: 0, q: "", size: 100 }],
    queryFn: () => listInstructors({ page: 0, q: "", size: 100 }),
  });

  const mutation = useMutation({
    mutationFn: (instructorId: string | null) => assignInstructor(student.id, instructorId),
    onSuccess: (updated) => {
      queryClient.setQueryData(["student", student.id], updated);
      queryClient.invalidateQueries({ queryKey: ["students"] });
    },
  });

  if (instructors.isPending) return <p>Carregando instrutores...</p>;
  if (instructors.isError) return <p role="alert">{instructors.error.message}</p>;

  const message = formMessage(mutation.error);

  return (
    <div>
      <label htmlFor={`${id}-instructor`}>Instrutor responsável</label>
      <select
        id={`${id}-instructor`}
        value={student.instructorId ?? ""}
        disabled={mutation.isPending}
        onChange={(event) => mutation.mutate(event.target.value || null)}
      >
        <option value="">Sem instrutor</option>
        {instructors.data.content.map((instructor) => (
          <option key={instructor.id} value={instructor.id}>{instructor.name}</option>
        ))}
      </select>
      {message && <p role="alert">{message}</p>}
    </div>
  );
}
