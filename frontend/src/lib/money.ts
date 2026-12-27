

const formatter = new Intl.NumberFormat("pt-BR", {style: "currency", currency: "BRL"});

export const formatMoney = (cents: number) : string => {
  return formatter.format(cents/100);
}

export const parseMoney = (money: string) : number | null => {
  const normalized = money.trim();

  const match = normalized.match(
    /^(?:R\$\s*)?(\d{1,3}(?:\.\d{3})+|\d+)(?:,(\d{1,2}))?$/
  );

  if (!match) return null;

  const reais = match[1].replace(/\./g, "");
  const centavos = (match[2] ?? "").padEnd(2, "0");

  const value = Number(reais + centavos);

  return Number.isSafeInteger(value) ? value : null;
}

export const moneyInput = (cents: number) : string => {
  return (cents / 100).toFixed(2).replace(".", ",");
}