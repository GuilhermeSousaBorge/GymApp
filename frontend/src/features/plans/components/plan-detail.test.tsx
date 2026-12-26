import { cleanup, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, describe, expect, it, vi } from "vitest";

import { fakeApi, json, problem, renderWithQuery } from "@/test/fake-api";
import { PlanDetail } from "./plan-detail";

/** F8: editar, ativar e desativar um plano. */

vi.mock("next/navigation", () => ({ useParams: () => ({ id: "p1" }) }));

const plan = { id: "p1", name: "Trimestral", priceCents: 27000, periodMonths: 3, active: true };

const noContent = () => new Response(null, { status: 204 });

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

describe("PlanDetail", () => {
  it("abre com os dados do plano e salva a edição", async () => {
    const calls = fakeApi(() => json(200, plan));
    renderWithQuery(<PlanDetail />);

    const price = await screen.findByLabelText("Preço");
    expect(price).toHaveValue("270,00");
    expect(screen.getByLabelText("Nome")).toHaveValue("Trimestral");
    expect(screen.getByLabelText("Período")).toHaveDisplayValue("3 meses");

    await userEvent.clear(price);
    await userEvent.type(price, "285,90");
    await userEvent.click(screen.getByRole("button", { name: "Salvar" }));

    expect(await screen.findByRole("status")).toHaveTextContent("Dados salvos");
    expect(calls.find((c) => c.method === "PUT")).toEqual({
      url: "/api/plans/p1",
      method: "PUT",
      body: { name: "Trimestral", priceCents: 28590, periodMonths: 3 },
    });
  });

  it("desativa depois de confirmar, e o botão vira Ativar plano", async () => {
    let active = true;
    const calls = fakeApi((_url, method) => {
      if (method !== "POST") return json(200, { ...plan, active });
      active = false;
      return noContent();
    });
    renderWithQuery(<PlanDetail />);

    await userEvent.click(await screen.findByRole("button", { name: "Desativar plano" }));
    expect(calls.some((c) => c.method === "POST")).toBe(false);
    const dialog = await screen.findByRole("alertdialog", { name: "Desativar Trimestral?" });
    await userEvent.click(within(dialog).getByRole("button", { name: "Desativar" }));

    expect(await screen.findByRole("button", { name: "Ativar plano" })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Desativar plano" })).not.toBeInTheDocument();
    expect(calls.some((c) => c.url === "/api/plans/p1/deactivate" && c.method === "POST")).toBe(true);
  });

  it("ativa sem pedir confirmação", async () => {
    let active = false;
    const calls = fakeApi((_url, method) => {
      if (method !== "POST") return json(200, { ...plan, active });
      active = true;
      return noContent();
    });
    renderWithQuery(<PlanDetail />);

    await userEvent.click(await screen.findByRole("button", { name: "Ativar plano" }));

    expect(await screen.findByRole("button", { name: "Desativar plano" })).toBeInTheDocument();
    expect(calls.some((c) => c.url === "/api/plans/p1/activate" && c.method === "POST")).toBe(true);
  });

  it("plano que não existe mostra o erro", async () => {
    fakeApi(() => problem(404, "PLAN_NOT_FOUND", "Plano não encontrado"));
    renderWithQuery(<PlanDetail />);

    expect(await screen.findByRole("alert")).toHaveTextContent("Plano não encontrado");
  });
});
