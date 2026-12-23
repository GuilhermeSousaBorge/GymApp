import { StudentDetail } from "@/features/students/components/student-detail";
import { Suspense } from "react";

export default function StudentPage() {
  return (
    <Suspense fallback={<p>Carregando...</p>}>
      <StudentDetail />
    </Suspense>
  );
}
