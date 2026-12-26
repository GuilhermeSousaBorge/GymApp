import { cleanup, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

import { fakeApi, json, problem, renderWithQuery } from "@/test/fake-api";
import { NewPlanForm } from "./new-plan-form";

/** F8: cadastro de plano. */

const navigation = vi.hoisted(() => {
  const push = vi.fn();
  return { push, router: { push, replace: () => {} } };
});

vi.mock("next/navigation", () => ({ useRouter: () => navigation.router }));

const plan = { id: "p1", name: "Trimestral", priceCents: 27000, periodMonths: 3, active: true };

beforeEach(() => navigation.push.mockReset());

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

describe("NewPlanForm", () => {
  it("manda centavos e meses como número, e volta para a lista", async () => {
    const calls = fakeApi(() => json(201, plan));
    renderWithQuery(<NewPlanForm />);

    await userEvent.type(screen.getByLabelText("Nome"), "Trimestral");
    await userEvent.type(screen.getByLabelText("Preço"), "270,00");
    await userEvent.selectOptions(screen.getByLabelText("Período"), "3 meses");
    await userEvent.click(screen.getByRole("button", { name: "Cadastrar plano" }));

    await waitFor(() => expect(navigation.push).toHaveBeenCalledWith("/planos"));
    expect(calls[0]).toEqual({
      url: "/api/plans",
      method: "POST",
      body: { name: "Trimestral", priceCents: 27000, periodMonths: 3 },
    });
  });

  it("nome vazio e preço que não dá para entender não chegam na API", async () => {
    const calls = fakeApi(() => json(201, plan));
    renderWithQuery(<NewPlanForm />);

    await userEvent.type(screen.getByLabelText("Preço"), "270.50");
    await userEvent.click(screen.getByRole("button", { name: "Cadastrar plano" }));

    await waitFor(() => expect(document.querySelector("[data-field-error=priceCents]")).toBeInTheDocument());
    expect(document.querySelector("[data-field-error=name]")).toBeInTheDocument();
    expect(calls).toHaveLength(0);
  });

  it("preço zero é recusado no campo", async () => {
    const calls = fakeApi(() => json(201, plan));
    renderWithQuery(<NewPlanForm />);

    await userEvent.type(screen.getByLabelText("Nome"), "Grátis");
    await userEvent.type(screen.getByLabelText("Preço"), "0,00");
    await userEvent.click(screen.getByRole("button", { name: "Cadastrar plano" }));

    await waitFor(() => expect(document.querySelector("[data-field-error=priceCents]")).toBeInTheDocument());
    expect(calls).toHaveLength(0);
  });

  it("erro de regra do backend aparece no campo certo", async () => {
    fakeApi(() => problem(400, "INVALID_PLAN_NAME", "O nome deve ter entre 1 e 80 caracteres"));
    renderWithQuery(<NewPlanForm />);

    await userEvent.type(screen.getByLabelText("Nome"), "Trimestral");
    await userEvent.type(screen.getByLabelText("Preço"), "270");
    await userEvent.click(screen.getByRole("button", { name: "Cadastrar plano" }));

    expect(await screen.findByText("O nome deve ter entre 1 e 80 caracteres")).toHaveAttribute("data-field-error", "name");
    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
  });
});
