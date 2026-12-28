import { cleanup, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, describe, expect, it, vi } from "vitest";

import { fakeApi, json, problem, renderWithQuery } from "@/test/fake-api";
import { active, cancelled, page, plan, student } from "../test-data";
import { MembershipSection } from "./membership-section";

/** F9, passo 3: a mesma área mostra o formulário ou a matrícula, conforme o que a API diz. */

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

/** Um backend de mentira que lembra das matrículas entre uma chamada e outra. */
function open(initial: (typeof active | typeof cancelled)[], who = student) {
  let memberships = initial;
  const calls = fakeApi((url, method) => {
    if (url.startsWith("/api/plans")) return page([plan]);
    if (method === "GET") return page(memberships);
    if (url === "/api/memberships") {
      memberships = [active, ...memberships];
      return json(201, active);
    }
    memberships = [{ ...cancelled, id: "m2", planName: "Trimestral" }];
    return new Response(null, { status: 204 });
  });
  renderWithQuery(<MembershipSection student={who} />);
  return calls;
}

describe("MembershipSection", () => {
  it("com matrícula ativa, mostra os dados dela e não o formulário", async () => {
    const calls = open([active]);

    expect(await screen.findByText("Trimestral")).toBeInTheDocument();
    expect(screen.getByText("10/01/2027")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Cancelar matrícula" })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Matricular" })).not.toBeInTheDocument();
    expect(new URL(calls[0].url, "http://localhost").pathname).toBe("/api/students/s1/memberships");
  });

  it("sem matrícula, mostra o formulário e nenhuma tabela", async () => {
    open([]);

    expect(await screen.findByRole("button", { name: "Matricular" })).toBeInTheDocument();
    expect(screen.queryByRole("table")).not.toBeInTheDocument();
  });

  it("só com canceladas, mostra o formulário e as anteriores", async () => {
    open([cancelled]);

    expect(await screen.findByRole("button", { name: "Matricular" })).toBeInTheDocument();
    const table = screen.getByRole("table", { name: "Matrículas anteriores" });
    expect(within(table).getByText("Mensal antigo")).toBeInTheDocument();
    expect(within(table).getByText("15/08/2026")).toBeInTheDocument();
  });

  it("a ativa vale mesmo não sendo a primeira da lista, e não entra nas anteriores", async () => {
    open([cancelled, active]);

    expect(await screen.findByRole("button", { name: "Cancelar matrícula" })).toBeInTheDocument();
    const table = screen.getByRole("table", { name: "Matrículas anteriores" });
    expect(within(table).queryByText("Trimestral")).not.toBeInTheDocument();
  });

  it("matricular troca o formulário pela matrícula", async () => {
    open([]);

    await userEvent.selectOptions(await screen.findByLabelText("Plano"), "p1");
    await userEvent.click(screen.getByRole("button", { name: "Matricular" }));

    expect(await screen.findByRole("button", { name: "Cancelar matrícula" })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Matricular" })).not.toBeInTheDocument();
  });

  it("cancelar volta para o formulário, e a matrícula vai para as anteriores", async () => {
    open([active]);

    await userEvent.click(await screen.findByRole("button", { name: "Cancelar matrícula" }));
    await userEvent.type(screen.getByLabelText("Motivo"), "Mudou de cidade");
    await userEvent.click(screen.getByRole("button", { name: "Confirmar cancelamento" }));

    expect(await screen.findByRole("button", { name: "Matricular" })).toBeInTheDocument();
    const table = screen.getByRole("table", { name: "Matrículas anteriores" });
    expect(within(table).getByText("Trimestral")).toBeInTheDocument();
  });

  it("aluno inativo não pode ser matriculado", async () => {
    open([], { ...student, status: "INACTIVE" });

    expect(await screen.findByText("Reative o aluno para matricular.")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Matricular" })).not.toBeInTheDocument();
  });

  it("aluno pendente (sem senha ainda) pode ser matriculado", async () => {
    open([], { ...student, status: "PENDING" });

    expect(await screen.findByRole("button", { name: "Matricular" })).toBeInTheDocument();
  });

  it("se a busca falha, mostra o erro e não o formulário", async () => {
    fakeApi(() => problem(500, "INTERNAL_ERROR", "Erro interno"));
    renderWithQuery(<MembershipSection student={student} />);

    expect(await screen.findByRole("alert")).toHaveTextContent("Erro interno");
    expect(screen.queryByRole("button", { name: "Matricular" })).not.toBeInTheDocument();
  });
});
