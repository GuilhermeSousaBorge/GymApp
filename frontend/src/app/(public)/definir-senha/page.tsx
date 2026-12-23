import { SetPasswordForm } from "@/features/auth/components/set-password-form";
import { Suspense } from "react";

export default function SetPasswordPage() {
  return (
    <main>
      <h1>Definir senha</h1>
      {/* useSearchParams precisa de Suspense */}
      <Suspense>
        <SetPasswordForm />
      </Suspense>
    </main>
  );
}
