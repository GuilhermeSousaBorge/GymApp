import { SetPasswordForm } from "@/features/auth/components/set-password-form";
import { Suspense } from "react";

export default function SetPasswordPage() {
  return (
    <>
      <h1 className="font-heading text-4xl font-bold">Definir senha</h1>
      <Suspense>
        <SetPasswordForm />
      </Suspense>
    </>
  );
}
