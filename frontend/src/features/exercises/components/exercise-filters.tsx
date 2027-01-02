"use client";

import { SelectField } from "@/components/ui/field";
import { type ExerciseFilterValues } from "../filters";
import { usePathname, useRouter, useSearchParams } from "next/navigation";
import { MUSCLE_GROUP_LABEL, MUSCLE_GROUPS } from "../labels";

export function ExerciseFilters({ muscleGroup, active }: ExerciseFilterValues) {

  const router = useRouter();
  const pathname = usePathname();
  const searchParams = useSearchParams();

  function change(name: string, value: string) {
    const params = new URLSearchParams(searchParams);
    params.delete("page");
    params.delete(name);
    if (value) params.set(name, value);
    router.replace(`${pathname}?${params}`);
  }
  
  return (
    <div className="grid max-w-xl gap-3 sm:grid-cols-2">
      <SelectField
        label="Grupo muscular"
        value={muscleGroup ?? ""}
        onChange={(event) => change("muscleGroup", event.target.value)}
      >
        <option value="">
          Todos
        </option>
        {MUSCLE_GROUPS.map((muscle) => (
          <option key={muscle} value={muscle}>
            {MUSCLE_GROUP_LABEL[muscle]}
          </option>
        ))}
      </SelectField>
      <SelectField
        label="Status"
        value={active != undefined ? String(active) : ""}
        onChange={(event) => change("active", event.target.value)}
      >
        <option value="">
          Todos
        </option>
        <option key="ativo" value="true">
          Ativos
        </option>
        <option key="inativo" value="false">
          Inativos
        </option>
      </SelectField>
    </div>
  );
}
