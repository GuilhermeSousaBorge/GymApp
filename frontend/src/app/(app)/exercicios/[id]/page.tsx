import { Suspense } from "react";

import { StaffOnly } from "@/components/staff-only";
import { ExerciseDetail } from "@/features/exercises/components/exercise-detail";

export default function ExercisePage() {
  return (
    <StaffOnly>
      <Suspense fallback={<p>Carregando...</p>}>
        <ExerciseDetail />
      </Suspense>
    </StaffOnly>
  );
}
