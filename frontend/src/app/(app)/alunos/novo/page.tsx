import { AdminOnly } from "@/components/admin-only";
import PageHeader from "@/components/layout/page-header";
import { NewStudentForm } from "@/features/students/components/new-student-form";

export default function NewStudentPage() {
  return (
    <AdminOnly>
      <div className="flex flex-col gap-7">
        <PageHeader title="Novo aluno" />
        <NewStudentForm />
      </div>
    </AdminOnly>
  );
}
