import { StudentsList } from "@/features/students/components/students-list";
import { Suspense } from "react";

export default function StudentsPage() {
  return (
    <Suspense fallback={<p>Carregando...</p>}>
      <StudentsList />
    </Suspense>
  );
}
