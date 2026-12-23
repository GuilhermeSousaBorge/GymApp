import { AdminOnly } from "@/components/admin-only";
import { NewInstructorForm } from "@/features/instructors/components/new-instructor-form";

export default function NewInstructorPage() {
  return (
    <AdminOnly>
      <h1>Novo instrutor</h1>
      <NewInstructorForm />
    </AdminOnly>
  );
}
