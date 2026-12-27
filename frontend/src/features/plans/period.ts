
const periodMonths: Record<number, string> = {
  1: "1 mês",
  3: "3 meses",
  12: "12 meses"
}

export const periodLabel = (months: number) : string => {
  return periodMonths[months];
}