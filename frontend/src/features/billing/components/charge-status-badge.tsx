import { Badge } from "@/components/ui/badge";
import type { ChargeStatus } from "@/lib/api/types";
import { STATUS_LABEL } from "../labels";

const STYLE: Record<ChargeStatus, string> = {
  PENDING: "bg-primary/20 text-foreground",
  OVERDUE: "bg-destructive/10 text-destructive",
  PAID: "bg-success/10 text-success",
  CANCELLED: "bg-muted text-muted-foreground",
};

export function ChargeStatusBadge({ status }: { status: ChargeStatus }) {
  return <Badge className={STYLE[status]}>{STATUS_LABEL[status]}</Badge>;
}
