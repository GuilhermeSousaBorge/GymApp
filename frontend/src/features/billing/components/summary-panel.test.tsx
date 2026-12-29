import { cleanup, screen, within } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";

import { fakeApi, json, problem, renderWithQuery } from "@/test/fake-api";
import { summary } from "../test-data";
import { SummaryPanel } from "./summary-panel";

/** F10, passo 3: recebido, a receber e atrasado do mês escolhido. */

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

describe("SummaryPanel", () => {
  it("mostra os três valores do mês", async () => {
    const calls = fakeApi(() => json(200, summary));
    renderWithQuery(<SummaryPanel month="2027-01" />);

    const received = await screen.findByRole("group", { name: "Recebido" });
    expect(received).toHaveTextContent(/270,00/);
    expect(received).toHaveTextContent("em janeiro de 2027");
    expect(within(screen.getByRole("group", { name: "A receber" })).getByText(/90,00/)).toBeInTheDocument();
    expect(screen.getByRole("group", { name: "Atrasado" })).toHaveTextContent(/1\.234,56/);
    expect(screen.getByRole("group", { name: "Atrasado" })).toHaveTextContent("de todos os meses");
    expect(calls[0].url).toBe("/api/billing/summary?month=2027-01");
  });

  it("com todos os meses na lista, o resumo é o do mês que a API devolver", async () => {
    const calls = fakeApi(() => json(200, summary));
    renderWithQuery(<SummaryPanel month="todos" />);

    expect(await screen.findByRole("group", { name: "Recebido" })).toHaveTextContent("em janeiro de 2027");
    expect(calls[0].url).toBe("/api/billing/summary");
  });

  it("mostra o erro da API", async () => {
    fakeApi(() => problem(500, "INTERNAL", "Algo deu errado"));
    renderWithQuery(<SummaryPanel month="2027-01" />);

    expect(await screen.findByRole("alert")).toHaveTextContent("Algo deu errado");
  });
});
