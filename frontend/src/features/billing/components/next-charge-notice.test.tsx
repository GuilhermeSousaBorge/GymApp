import { cleanup, screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";

import type { MyCharge } from "@/lib/api/types";
import { fakeApi, json, problem, renderWithQuery } from "@/test/fake-api";
import { overdue, paid, pending } from "../test-data";
import { NextChargeNotice } from "./next-charge-notice";

/** F11, passo 3: o aviso do próximo vencimento. */

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

const open = (content: MyCharge[]) => {
  const calls = fakeApi(() => json(200, { content, page: 0, size: 100, totalElements: content.length, totalPages: 1 }));
  renderWithQuery(<NextChargeNotice />);
  return calls;
};

describe("NextChargeNotice", () => {
  it("mostra o próximo vencimento", async () => {
    const calls = open([pending, paid]);

    expect(await screen.findByText(/^Próximo vencimento: 31\/01\/2027, R\$\s90,00\.$/)).toBeInTheDocument();
    const url = new URL(calls[0].url, "http://localhost");
    expect(url.pathname).toBe("/api/me/charges");
    expect(url.searchParams.get("size")).toBe("100");
  });

  it("com atraso, avisa do atraso", async () => {
    open([pending, overdue]);

    expect(
      await screen.findByText(/^Mensalidade atrasada: venceu em 05\/01\/2027, R\$\s90,00\. Fale com a recepção\.$/),
    ).toBeInTheDocument();
    expect(screen.queryByText(/Próximo vencimento/)).not.toBeInTheDocument();
  });

  it("sem nada em aberto, diz isso", async () => {
    open([paid]);

    expect(await screen.findByText("Nenhuma mensalidade em aberto.")).toBeInTheDocument();
  });

  it("mostra o erro da API", async () => {
    fakeApi(() => problem(500, "INTERNAL_ERROR", "Erro interno"));
    renderWithQuery(<NextChargeNotice />);

    expect(await screen.findByRole("alert")).toHaveTextContent("Erro interno");
  });
});
