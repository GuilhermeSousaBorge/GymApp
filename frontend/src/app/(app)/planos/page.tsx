import { AdminOnly } from "@/components/admin-only";
import { PlansList } from "@/features/plans/components/plans-list";
import { Suspense } from "react";


export default function PlansPage(){

  return(
    <AdminOnly>
      <Suspense fallback={<p>Carregando...</p>}>
        <PlansList/>
      </Suspense>
    </AdminOnly>
  )
}