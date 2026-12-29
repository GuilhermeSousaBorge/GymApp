"use client";

import { SelectField } from "@/components/ui/field";
import type { ChargeStatus } from "@/lib/api/types";
import { ALL_MONTHS, monthOptions } from "../filters";
import { formatMonth } from "@/lib/date";
import { usePathname, useRouter, useSearchParams } from "next/navigation";
import { STATUS_LABEL } from "../labels";

export function ChargeFilters({
  month,
  status,
}: {
  month: string;
  status?: ChargeStatus;
}) {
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
        label="Mês do vencimento"
        value={month}
        onChange={(event) => change("month", event.target.value)}
      >
        <option key={ALL_MONTHS} value={ALL_MONTHS}>
          Todos os meses
        </option>
        {monthOptions(month).map((month) => (
          <option key={month} value={month}>
            {formatMonth(month)}
          </option>
        ))}
      </SelectField>
      <SelectField
        label="Status"
        value={status ?? ""}
        onChange={(event) => change("status", event.target.value)}
      >
        <option key="" value="">
          Todos
        </option>
        {Object.entries(STATUS_LABEL).map(([value, label]) => (
          <option key={value} value={value}>
            {label}
          </option>
        ))}
      </SelectField>
    </div>
  );
}
