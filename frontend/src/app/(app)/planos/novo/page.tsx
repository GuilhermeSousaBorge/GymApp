import { AdminOnly } from "@/components/admin-only";
import PageHeader from "@/components/layout/page-header";
import { NewPlanForm } from "@/features/plans/components/new-plan-form";


export default function NewPlanPage(){
  return(
    <AdminOnly>
      <div className="flex flex-col gap-7">
        <PageHeader title="Novo plano"/>
        <NewPlanForm />
      </div>
    </AdminOnly>
  )
}