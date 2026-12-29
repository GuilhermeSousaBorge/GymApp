import { cn } from "cn";
import Link from "next/link";

import { formatMoney } from "@/lib/money";

type Props = {
  label: string;
  hint: string;
  cents: number;
  className?: string;
  /** com ele, o rótulo vira um link */
  href?: string;
};

/** Um número do resumo: "Recebido", "em janeiro de 2027", R$ 270,00. */
export function MoneyCard({ label, hint, cents, className, href }: Props) {
  return (
    <div role="group" aria-label={label} className={cn("flex flex-col gap-1 rounded-lg bg-muted px-6 py-5", className)}>
      {href ? (
        <Link href={href} className="self-start font-medium underline underline-offset-4">
          {label}
        </Link>
      ) : (
        <span className="font-medium">{label}</span>
      )}
      <span className="font-heading text-4xl leading-none font-bold">{formatMoney(cents)}</span>
      <span className="text-sm text-muted-foreground">{hint}</span>
    </div>
  );
}
