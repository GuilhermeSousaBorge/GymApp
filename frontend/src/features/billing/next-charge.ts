import type { MyCharge } from "@/lib/api/types";


export function nextCharge(charges: MyCharge[]): MyCharge | undefined {
  const open = charges.filter(charge => charge.status === "PENDING" || charge.status === "OVERDUE")
  return open.sort((a, b) => a.dueDate.localeCompare(b.dueDate))[0];
}
