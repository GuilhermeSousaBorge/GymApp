import { AdminOnly } from "@/components/admin-only";
import { NewStudentForm } from "@/features/students/components/new-student-form";

export default function NewStudentPage() {
  return (
    <AdminOnly>
      <h1>Novo aluno</h1>
      <NewStudentForm />
    </AdminOnly>
  );
}
