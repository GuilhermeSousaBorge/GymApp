import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { cleanup, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, describe, expect, it, vi } from "vitest";

import type { ChargeSummary } from "@/lib/api/types";
import { fakeApi, problem } from "@/test/fake-api";
import { cancelled, paid, pending } from "../test-data";
import { ChargeActions } from "./charge-actions";

/** F10, passo 5: cancelar e desfazer a baixa, com o mesmo formulário. */

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

/** Um cache que anota o que foi invalidado. */
function open(charge: ChargeSummary, button: RegExp, response: () => Response = () => new Response(null, { status: 204 })) {
  const calls = fakeApi(response);
  const client = new QueryClient({ defaultOptions: { mutations: { retry: false } } });
  const invalidate = vi.spyOn(client, "invalidateQueries");
  render(
    <QueryClientProvider client={client}>
      <ChargeActions charge={charge} />
    </QueryClientProvider>,
  );
  const invalidated = () => invalidate.mock.calls.map(([filters]) => filters?.queryKey?.[0]).sort();
  return userEvent.click(screen.getByRole("button", { name: button })).then(() => ({ calls, invalidated }));
}

const confirm = () => userEvent.click(screen.getByRole("button", { name: "Confirmar" }));

describe("ReasonForm", () => {
  it.each([
    { nome: "cancelar", charge: pending, button: /^Cancelar mensalidade/, url: "/api/charges/c1/cancel" },
    { nome: "desfazer a baixa", charge: paid, button: /^Desfazer baixa/, url: "/api/charges/c3/reopen" },
  ])("$nome manda o motivo, atualiza a lista e o resumo, e fecha", async ({ charge, button, url }) => {
    const { calls, invalidated } = await open(charge, button);

    await userEvent.type(screen.getByLabelText("Motivo"), "Lançada por engano");
    await confirm();

    await waitFor(() => expect(screen.queryByRole("alertdialog")).not.toBeInTheDocument());
    expect(calls).toEqual([{ url, method: "POST", body: { reason: "Lançada por engano" } }]);
    expect(invalidated()).toEqual(["billing-summary", "charges"]);
  });

  it("motivo em branco não envia", async () => {
    const { calls } = await open(pending, /^Cancelar mensalidade/);

    await userEvent.type(screen.getByLabelText("Motivo"), "   ");
    await confirm();

    expect(await screen.findByText("Informe o motivo")).toHaveAttribute("data-field-error", "reason");
    expect(calls).toEqual([]);
  });

  it("mostra o erro da API e continua aberto", async () => {
    await open(paid, /^Desfazer baixa/, () => problem(409, "CHARGE_NOT_PAID", "A mensalidade não está paga"));

    await userEvent.type(screen.getByLabelText("Motivo"), "Engano");
    await confirm();

    expect(await screen.findByRole("alert")).toHaveTextContent("A mensalidade não está paga");
    expect(screen.getByRole("alertdialog")).toBeInTheDocument();
  });
});

describe("ChargeActions", () => {
  it("a cancelada não tem ação nenhuma", () => {
    render(<ChargeActions charge={cancelled} />);

    expect(screen.queryByRole("button")).not.toBeInTheDocument();
  });
});
