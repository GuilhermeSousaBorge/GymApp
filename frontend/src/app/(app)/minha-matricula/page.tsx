import { Suspense } from "react";

import PageHeader from "@/components/layout/page-header";
import { StudentOnly } from "@/components/student-only";
import { MyCharges } from "@/features/billing/components/my-charges";
import { NextChargeNotice } from "@/features/billing/components/next-charge-notice";
import { MyMembership } from "@/features/memberships/components/my-membership";

export default function MyMembershipPage() {
  return (
    <StudentOnly>
      <div className="flex flex-col gap-7">
        <PageHeader title="Minha matrícula" />
        <MyMembership />
        <NextChargeNotice />
        <section className="flex flex-col gap-3.5">
          <h2 className="font-heading text-2xl font-bold">Mensalidades</h2>
          <Suspense fallback={<p>Carregando...</p>}>
            <MyCharges />
          </Suspense>
        </section>
      </div>
    </StudentOnly>
  );
}
