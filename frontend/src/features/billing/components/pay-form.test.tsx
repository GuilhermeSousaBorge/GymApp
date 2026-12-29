import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { cleanup, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, describe, expect, it, vi } from "vitest";

import type { ChargeSummary } from "@/lib/api/types";
import { fakeApi, problem } from "@/test/fake-api";
import { overdue, pending } from "../test-data";
import { ChargeActions } from "./charge-actions";

/** F10, passo 4: dar baixa. Abre pelo botão da linha, como na tela. */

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

const confirm = () => userEvent.click(screen.getByRole("button", { name: "Confirmar baixa" }));
const choose = (method: string) => userEvent.selectOptions(screen.getByLabelText("Forma de pagamento"), method);

describe("PayForm", () => {
  it("sem data, paidOn não vai no pedido", async () => {
    const { calls } = await open(pending, /^Dar baixa/);

    await choose("Pix");
    await confirm();

    await waitFor(() =>
      expect(calls).toEqual([{ url: "/api/charges/c1/pay", method: "POST", body: { method: "PIX" } }]),
    );
  });

  it("com data, manda a data escolhida (e a atrasada também recebe baixa)", async () => {
    const { calls } = await open(overdue, /^Dar baixa/);

    await choose("Dinheiro");
    await userEvent.type(screen.getByLabelText("Pago em (se vazio, hoje)"), "2027-01-08");
    await confirm();

    await waitFor(() => expect(calls[0]?.body).toEqual({ method: "CASH", paidOn: "2027-01-08" }));
    expect(calls[0].url).toBe("/api/charges/c2/pay");
  });

  it("deu certo: atualiza a lista e o resumo, e fecha", async () => {
    const { invalidated } = await open(pending, /^Dar baixa/);

    await choose("Pix");
    await confirm();

    await waitFor(() => expect(screen.queryByRole("alertdialog")).not.toBeInTheDocument());
    expect(invalidated()).toEqual(["billing-summary", "charges"]);
  });

  it("sem forma de pagamento, avisa no campo e não chama a API", async () => {
    const { calls } = await open(pending, /^Dar baixa/);

    await confirm();

    expect(await screen.findByText("Escolha a forma de pagamento")).toHaveAttribute("data-field-error", "method");
    expect(calls).toEqual([]);
  });

  it("data recusada pelo backend aparece no campo da data", async () => {
    await open(pending, /^Dar baixa/, () => problem(400, "INVALID_PAID_ON", "Data no futuro"));

    await choose("Pix");
    await confirm();

    expect(await screen.findByText("Data no futuro")).toHaveAttribute("data-field-error", "paidOn");
    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
  });

  it("outra pessoa já deu baixa: mostra o erro e continua aberto", async () => {
    const { invalidated } = await open(pending, /^Dar baixa/, () =>
      problem(409, "CHARGE_NOT_OPEN", "A mensalidade não está em aberto"),
    );

    await choose("Pix");
    await confirm();

    expect(await screen.findByRole("alert")).toHaveTextContent("A mensalidade não está em aberto");
    expect(screen.getByRole("alertdialog")).toBeInTheDocument();
    expect(invalidated()).toEqual([]);
  });
});
