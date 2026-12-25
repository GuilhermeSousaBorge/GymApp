import { LoginForm } from "@/features/auth/components/login-form";
import { Suspense } from "react";

export default function LoginPage() {
  return (
    <>
      <h1 className="font-heading text-4xl font-bold">Entrar</h1>
      <Suspense>
        <LoginForm />
      </Suspense>
    </>
  );
}
