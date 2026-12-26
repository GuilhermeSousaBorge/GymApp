import { cleanup, screen, within } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";

import { fakeApi, json, renderWithQuery } from "@/test/fake-api";
import { PlansList } from "./plans-list";

/** F8: lista de planos. Quem protege a página é o AdminOnly. */

vi.mock("next/navigation", () => ({
  useRouter: () => ({ push: () => {}, replace: () => {} }),
  usePathname: () => "/planos",
  useSearchParams: () => new URLSearchParams(),
}));

const plan = { id: "p1", name: "Trimestral", priceCents: 27000, periodMonths: 3, active: true };

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

describe("PlansList", () => {
  it("mostra preço em reais, período por extenso e status", async () => {
    const calls = fakeApi(() =>
      json(200, {
        content: [plan, { id: "p2", name: "Promo antiga", priceCents: 9990, periodMonths: 1, active: false }],
        page: 0,
        size: 20,
        totalElements: 2,
        totalPages: 1,
      }),
    );
    renderWithQuery(<PlansList />);

    const first = (await screen.findByRole("link", { name: "Trimestral" })).closest("tr")!;
    expect(first).toHaveTextContent(/R\$\s270,00/);
    expect(within(first).getByText("3 meses")).toBeInTheDocument();
    expect(within(first).getByText("Ativo")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Trimestral" })).toHaveAttribute("href", "/planos/p1");

    const second = screen.getByRole("link", { name: "Promo antiga" }).closest("tr")!;
    expect(second).toHaveTextContent(/R\$\s99,90/);
    expect(within(second).getByText("1 mês")).toBeInTheDocument();
    expect(within(second).getByText("Inativo")).toBeInTheDocument();

    expect(screen.getByRole("link", { name: "Novo plano" })).toHaveAttribute("href", "/planos/novo");
    expect(calls[0].url).toBe("/api/plans?page=0");
  });
});
