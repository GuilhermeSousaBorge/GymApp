/** "2027-01-10" vira "10/01/2027". Sem new Date(): ele leria em UTC e mostraria o dia anterior. */
export const formatDate = (iso: string) => iso.split("-").reverse().join("/");

const MONTHS = [
  "janeiro", "fevereiro", "março", "abril", "maio", "junho",
  "julho", "agosto", "setembro", "outubro", "novembro", "dezembro",
];

/** "2027-01" vira "janeiro de 2027". */
export const formatMonth = (month: string) => `${MONTHS[Number(month.slice(5)) - 1]} de ${month.slice(0, 4)}`;

/** O mês de hoje, como "2027-01". */
export const currentMonth = () => addMonths("", 0);

/** addMonths("2027-01", -1) é "2026-12". Sem mês, conta a partir de hoje. */
export function addMonths(month: string, amount: number): string {
  const today = new Date();
  const [year, index] = month
    ? [Number(month.slice(0, 4)), Number(month.slice(5)) - 1]
    : [today.getFullYear(), today.getMonth()];
  const total = year * 12 + index + amount;
  return `${Math.floor(total / 12)}-${String((total % 12) + 1).padStart(2, "0")}`;
}
