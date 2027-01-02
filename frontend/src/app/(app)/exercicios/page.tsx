import { Suspense } from "react";

import { StaffOnly } from "@/components/staff-only";
import { ExercisesList } from "@/features/exercises/components/exercises-list";

export default function ExercisesPage() {
  return (
    <StaffOnly>
      <Suspense fallback={<p>Carregando...</p>}>
        <ExercisesList />
      </Suspense>
    </StaffOnly>
  );
}
