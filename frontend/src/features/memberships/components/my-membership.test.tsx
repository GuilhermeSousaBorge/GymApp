import { cleanup, screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";

import { fakeApi, json, problem, renderWithQuery } from "@/test/fake-api";
import { active } from "../test-data";
import { MyMembership } from "./my-membership";

/** F11, passo 1: a matrícula de quem está logado. Não ter matrícula é normal, não é erro. */

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

describe("MyMembership", () => {
  it("mostra o plano, o valor e o início", async () => {
    const calls = fakeApi(() => json(200, active));
    renderWithQuery(<MyMembership />);

    expect(await screen.findByText("Trimestral")).toBeInTheDocument();
    expect(screen.getByText(/270,00/)).toBeInTheDocument();
    expect(screen.getByText("10/01/2027")).toBeInTheDocument();
    expect(calls.map((c) => c.url)).toEqual(["/api/me/membership"]);
  });

  it("sem matrícula ativa, mostra um aviso e não um erro", async () => {
    fakeApi(() => problem(404, "MEMBERSHIP_NOT_FOUND", "Você não tem uma matrícula ativa"));
    renderWithQuery(<MyMembership />);

    expect(await screen.findByText("Você não tem matrícula ativa. Fale com a recepção.")).toBeInTheDocument();
    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
  });

  it("outro erro continua sendo erro", async () => {
    fakeApi(() => problem(500, "INTERNAL_ERROR", "Erro interno"));
    renderWithQuery(<MyMembership />);

    expect(await screen.findByRole("alert")).toHaveTextContent("Erro interno");
    expect(screen.queryByText(/não tem matrícula ativa/)).not.toBeInTheDocument();
  });

  it("um 404 que não é da matrícula também é erro", async () => {
    fakeApi(() => problem(404, "UNKNOWN", "Rota não encontrada"));
    renderWithQuery(<MyMembership />);

    expect(await screen.findByRole("alert")).toHaveTextContent("Rota não encontrada");
  });
});
