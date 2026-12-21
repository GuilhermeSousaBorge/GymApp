import { LoginForm } from "@/features/auth/components/login-form";
import { Suspense } from "react";

export default function LoginPage() {

  return (
    <main>
        <h1>Entrar no GYMAPP</h1>
        <Suspense>
            <LoginForm />
        </Suspense>
    </main>
  )
}