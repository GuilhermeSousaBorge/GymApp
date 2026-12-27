import { UserStatus } from "@/lib/api/types";
import { Badge } from "./ui/badge";


const STATUS: Record<UserStatus, { label: string; className: string }> = {
  ACTIVE: { label: "Ativo", className: "bg-success/10 text-success" },
  PENDING: { label: "Pendente", className: "bg-primary/20 text-foreground" },
  INACTIVE: { label: "Inativo", className: "bg-muted text-muted-foreground" },
};

export default function StatusBadge({status}: {status: UserStatus}){

  
  return(
    <Badge className={`${STATUS[status].className}`}>{STATUS[status].label}</Badge>
  )
}