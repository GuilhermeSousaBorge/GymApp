import { cleanup, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, describe, expect, it, vi } from "vitest";

import { fakeApi, json, problem, renderWithQuery } from "@/test/fake-api";
import { active, page, plan, student } from "../test-data";
import { EnrollForm } from "./enroll-form";

/** F9, passo 1: matricular o aluno num plano ativo. */

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

const open = (post: () => Response = () => json(201, active)) => {
  const calls = fakeApi((url, method) => (method === "POST" ? post() : page([plan])));
  renderWithQuery(<EnrollForm student={student} />);
  return calls;
};

const submit = () => userEvent.click(screen.getByRole("button", { name: "Matricular" }));

describe("EnrollForm", () => {
  it("busca só os planos ativos", async () => {
    const calls = open();

    expect(await screen.findByRole("option", { name: /Trimestral/ })).toBeInTheDocument();
    const url = new URL(calls[0].url, "http://localhost");
    expect(url.pathname).toBe("/api/plans");
    expect(url.searchParams.get("active")).toBe("true");
    expect(url.searchParams.get("size")).toBe("100");
  });

  it("sem data, startsOn não vai no pedido", async () => {
    const calls = open();

    await userEvent.selectOptions(await screen.findByLabelText("Plano"), "p1");
    await submit();

    await waitFor(() =>
      expect(calls.find((c) => c.method === "POST")).toEqual({
        url: "/api/memberships",
        method: "POST",
        body: { studentId: "s1", planId: "p1" },
      }),
    );
  });

  it("com data, manda a data escolhida", async () => {
    const calls = open();

    await userEvent.selectOptions(await screen.findByLabelText("Plano"), "p1");
    await userEvent.type(screen.getByLabelText("Início (se vazio, hoje)"), "2027-01-10");
    await submit();

    await waitFor(() =>
      expect(calls.find((c) => c.method === "POST")?.body).toEqual({
        studentId: "s1",
        planId: "p1",
        startsOn: "2027-01-10",
      }),
    );
  });

  it("sem plano, avisa no campo e não chama a API", async () => {
    const calls = open();

    await screen.findByLabelText("Plano");
    await submit();

    expect(await screen.findByText("Escolha um plano")).toHaveAttribute("data-field-error", "planId");
    expect(calls.some((c) => c.method === "POST")).toBe(false);
  });

  it("data recusada pelo backend aparece no campo da data", async () => {
    open(() => problem(400, "INVALID_START_DATE", "Data de início inválida"));

    await userEvent.selectOptions(await screen.findByLabelText("Plano"), "p1");
    await submit();

    expect(await screen.findByText("Data de início inválida")).toHaveAttribute("data-field-error", "startsOn");
    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
  });

  it("aluno já matriculado é erro do formulário, não de um campo", async () => {
    open(() => problem(409, "ALREADY_ENROLLED", "Aluno já possui uma matrícula ativa"));

    await userEvent.selectOptions(await screen.findByLabelText("Plano"), "p1");
    await submit();

    expect(await screen.findByRole("alert")).toHaveTextContent("Aluno já possui uma matrícula ativa");
  });

  it("sem plano ativo cadastrado, avisa em vez de mostrar o formulário", async () => {
    fakeApi(() => page([]));
    renderWithQuery(<EnrollForm student={student} />);

    expect(await screen.findByText("Nenhum plano ativo. Cadastre um plano antes de matricular.")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Matricular" })).not.toBeInTheDocument();
  });
});
