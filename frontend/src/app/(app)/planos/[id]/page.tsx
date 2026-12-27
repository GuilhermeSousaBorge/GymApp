"use client"

import { AdminOnly } from "@/components/admin-only"
import { PlanDetail } from "@/features/plans/components/plan-detail"
import { Suspense } from "react"

export default function PlanDetails(){
  return(
    <AdminOnly>
      <Suspense fallback={<p>Carregando...</p>}>
        <PlanDetail />
      </Suspense>
    </AdminOnly>
  )
}