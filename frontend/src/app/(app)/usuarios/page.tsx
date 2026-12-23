import { AdminOnly } from "@/components/admin-only";
import { UsersList } from "@/features/users/components/users-list";
import { Suspense } from "react";

export default function UsersPage() {
  return (
    <AdminOnly>
      <Suspense fallback={<p>Carregando...</p>}>
        <UsersList />
      </Suspense>
    </AdminOnly>
  );
}
