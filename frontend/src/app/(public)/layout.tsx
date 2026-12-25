import type { ReactNode } from "react";

import { WeightPlate } from "@/components/layout/weight-plate";

export default function PublicLayout({ children }: { children: ReactNode }) {
  return (
    <main className="flex min-h-screen flex-col md:flex-row">
      <section className="relative min-h-92 overflow-hidden bg-primary p-8 md:w-1/2 md:p-14">
        <WeightPlate className="absolute top-68 left-[14%] w-[108%]" />
        <div className="relative flex flex-col gap-3.5">
          <p className="font-heading font-bold text-6xl">Bem-vindo ao GYMAPP</p>
          <p className="max-w-[30ch] text-lg">Seu espaço para treinar e se tornar mais forte!</p>
        </div>
      </section>
      <section className="flex items-center justify-center px-6 py-10 md:w-1/2">
        <div className="flex w-full max-w-90 flex-col gap-6">{children}</div>
      </section>
    </main>
  );
}
