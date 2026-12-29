import { Suspense } from "react";

import { AdminOnly } from "@/components/admin-only";
import { ChargesPage } from "@/features/billing/components/charges-page";

export default function FinancePage() {
  return (
    <AdminOnly>
      <Suspense fallback={<p>Carregando...</p>}>
        <ChargesPage />
      </Suspense>
    </AdminOnly>
  );
}
