import { AdminOnly } from "@/components/admin-only";
import { InstructorsList } from "@/features/instructors/components/instructors-list";
import { Suspense } from "react";

export default function InstructorsPage() {
  return (
    <AdminOnly>
      <Suspense fallback={<p>Carregando...</p>}>
        <InstructorsList />
      </Suspense>
    </AdminOnly>
  );
}
