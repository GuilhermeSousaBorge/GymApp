import { cleanup, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, describe, expect, it, vi } from "vitest";

import { fakeApi, problem, renderWithQuery } from "@/test/fake-api";
import { active } from "../test-data";
import { CancelMembership } from "./cancel-membership";

/** F9, passo 2: cancelar pedindo o motivo. */

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

const open = async (response: () => Response = () => new Response(null, { status: 204 })) => {
  const calls = fakeApi(response);
  renderWithQuery(<CancelMembership membership={active} />);
  await userEvent.click(screen.getByRole("button", { name: "Cancelar matrícula" }));
  return calls;
};

const confirm = () => userEvent.click(screen.getByRole("button", { name: "Confirmar cancelamento" }));

describe("CancelMembership", () => {
  it("o motivo só aparece depois de clicar em Cancelar matrícula", async () => {
    fakeApi(() => new Response(null, { status: 204 }));
    renderWithQuery(<CancelMembership membership={active} />);

    expect(screen.queryByLabelText("Motivo")).not.toBeInTheDocument();
    await userEvent.click(screen.getByRole("button", { name: "Cancelar matrícula" }));
    expect(screen.getByLabelText("Motivo")).toBeInTheDocument();
  });

  it("manda o motivo", async () => {
    const calls = await open();

    await userEvent.type(screen.getByLabelText("Motivo"), "Mudou de cidade");
    await confirm();

    await waitFor(() =>
      expect(calls).toEqual([
        { url: "/api/memberships/m2/cancel", method: "POST", body: { reason: "Mudou de cidade" } },
      ]),
    );
  });

  it("motivo em branco não cancela", async () => {
    const calls = await open();

    await userEvent.type(screen.getByLabelText("Motivo"), "   ");
    await confirm();

    expect(await screen.findByText("Informe o motivo")).toHaveAttribute("data-field-error", "reason");
    expect(calls).toEqual([]);
  });

  it("Voltar fecha sem cancelar", async () => {
    const calls = await open();

    await userEvent.click(screen.getByRole("button", { name: "Voltar" }));

    expect(screen.queryByLabelText("Motivo")).not.toBeInTheDocument();
    expect(calls).toEqual([]);
  });

  it("mostra o erro da API", async () => {
    await open(() => problem(409, "MEMBERSHIP_ALREADY_CANCELLED", "A matrícula já estava cancelada"));

    await userEvent.type(screen.getByLabelText("Motivo"), "Mudou de cidade");
    await confirm();

    expect(await screen.findByRole("alert")).toHaveTextContent("A matrícula já estava cancelada");
  });
});
