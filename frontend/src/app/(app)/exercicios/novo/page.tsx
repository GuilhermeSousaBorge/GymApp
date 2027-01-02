import PageHeader from "@/components/layout/page-header";
import { StaffOnly } from "@/components/staff-only";
import { NewExerciseForm } from "@/features/exercises/components/new-exercise-form";

export default function NewExercisePage() {
  return (
    <StaffOnly>
      <div className="flex flex-col gap-7">
        <PageHeader title="Novo exercício" />
        <NewExerciseForm />
      </div>
    </StaffOnly>
  );
}
