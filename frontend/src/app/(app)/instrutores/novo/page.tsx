import { AdminOnly } from "@/components/admin-only";
import PageHeader from "@/components/layout/page-header";
import { NewInstructorForm } from "@/features/instructors/components/new-instructor-form";

export default function NewInstructorPage() {
  return (
    <AdminOnly>
      <div className="flex flex-col gap-7">
        <PageHeader title="Novo instrutor" />
        <NewInstructorForm />
      </div>
    </AdminOnly>
  );
}
