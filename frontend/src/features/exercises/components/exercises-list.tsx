"use client";

import { PaginatedTable } from "@/components/data-table/paginated-table";
import PageHeader from "@/components/layout/page-header";
import { readFilters } from "../filters";
import { useSearchParams } from "next/navigation";
import { ExerciseFilters } from "./exercise-filters";
import { listExercises } from "../api";
import Link from "next/link";
import { MUSCLE_GROUP_LABEL } from "../labels";
import { buttonVariants } from "@/components/ui/button";
import StatusBadge from "@/components/status-badge";

export function ExercisesList() {

  const {muscleGroup, active} = readFilters(useSearchParams())
  
  return (
    <div className="flex flex-col gap-7">
      <PageHeader title="Exercícios">
        <Link href="/exercicios/novo" className={buttonVariants()}>Novo exercício</Link>
      </PageHeader>
      <ExerciseFilters muscleGroup={muscleGroup} active={active}/>
      <PaginatedTable
        queryKey="exercises"
        filters={{ muscleGroup, active: active === undefined ? undefined : String(active) }}
        fetchPage={({ page, q }) =>
          listExercises({ page, q, active: active, muscleGroup: muscleGroup})
        }
        rowKey={(exercise) => exercise.id}
        searchLabel="Buscar por nome"
        columns={[
          {
            header: "Nome",
            cell: (exercise) => (
              <>
                <Link href={`/exercicios/${exercise.id}`} className="font-medium whitespace-normal underline underline-offset-4">
                  {exercise.name}
                </Link>
              </>
            ),
          },
          { header: "Grupo muscular", cell: (exercise) => MUSCLE_GROUP_LABEL[exercise.muscleGroup], className: "hidden sm:table-cell" },
          { header: "Equipamento", cell: (exercise) => exercise.equipment ? exercise.equipment : "-"},
          { header: "Status", cell: (exercise) => <StatusBadge status={exercise.active ? "ACTIVE" : "INACTIVE"} /> }
        ]}
      />
    </div>
  );
}
