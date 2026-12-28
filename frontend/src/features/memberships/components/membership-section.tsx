"use client";

import type { Student } from "@/lib/api/types";
import { useQuery } from "@tanstack/react-query";
import { listMemberships } from "../api";
import { MembershipInfo } from "./membership-info";
import { CancelMembership } from "./cancel-membership";
import Message from "@/components/ui/message";
import { EnrollForm } from "./enroll-form";
import { MembershipHistory } from "./membership-history";

export function MembershipSection({ student }: { student: Student }) {

  const memberships = useQuery({
    queryKey: ["memberships", student.id],
    queryFn: () => listMemberships(student.id)
  })

  if (memberships.isPending) return <p>Carregando matrícula...</p>;
  if (memberships.isError) return <Message role="alert" variant="error">{memberships.error.message}</Message>;
  
  const active = memberships.data.content.find((m) => m.status === "ACTIVE");
  const previous = memberships.data.content.filter((m) => m.status === "CANCELLED");
  
  
  return (
    <div className="flex flex-col gap-4.5">
      {active && (
        <div className="flex flex-col gap-7">
          <MembershipInfo membership={active}/>
          <CancelMembership membership={active}/>
        </div>
      )}
      {!active && student.status == "INACTIVE" &&(
        <Message variant="empty">Reative o aluno para matricular.</Message>
      )}
    {!active && student.status != "INACTIVE" && (
      <EnrollForm student={student}/>
    )}
    <MembershipHistory memberships={previous}/>
    </div>
  );
}
