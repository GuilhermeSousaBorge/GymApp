import { cleanup, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

import { fakeApi, problem, renderWithQuery } from "@/test/fake-api";
import { ForgotPasswordForm } from "./forgot-password-form";
import { SetPasswordForm } from "./set-password-form";

/** F4: definir a senha pelo link do e-mail e pedir um link novo. */

const navigation = vi.hoisted(() => ({ search: new URLSearchParams() }));
vi.mock("next/navigation", () => ({ useSearchParams: () => navigation.search }));

beforeEach(() => {
  navigation.search = new URLSearchParams("token=abc123");
});

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

async function fill(password: string, confirmation: string) {
  await userEvent.type(screen.getByLabelText("Nova senha"), password);
  await userEvent.type(screen.getByLabelText("Repita a senha"), confirmation);
  await userEvent.click(screen.getByRole("button", { name: "Salvar senha" }));
}

describe("SetPasswordForm", () => {
  it("manda o token da URL com a senha e mostra o link para o login", async () => {
    const calls = fakeApi(() => new Response(null, { status: 204 }));
    renderWithQuery(<SetPasswordForm />);

    await fill("senha-nova-123", "senha-nova-123");

    expect(await screen.findByRole("status")).toHaveTextContent("Senha definida");
    expect(screen.getByRole("link", { name: "Ir para o login" })).toHaveAttribute("href", "/login");
    expect(calls).toEqual([
      { url: "/api/auth/password/set", method: "POST", body: { token: "abc123", password: "senha-nova-123" } },
    ]);
  });

  it("senhas diferentes ou curtas não saem do navegador", async () => {
    const calls = fakeApi(() => new Response(null, { status: 204 }));
    renderWithQuery(<SetPasswordForm />);

    await fill("1234567", "12345678");

    expect(await screen.findByText("A senha precisa de pelo menos 8 caracteres")).toBeInTheDocument();
    expect(screen.getByText("As senhas não são iguais")).toBeInTheDocument();
    expect(calls).toHaveLength(0);
  });

  it("link vencido mostra o erro e oferece pedir outro", async () => {
    fakeApi(() => problem(400, "INVALID_PASSWORD_TOKEN", "Link inválido ou vencido"));
    renderWithQuery(<SetPasswordForm />);

    await fill("senha-nova-123", "senha-nova-123");

    expect(await screen.findByRole("alert")).toHaveTextContent("Link inválido ou vencido");
    expect(screen.getByRole("link", { name: "Pedir um link novo" })).toHaveAttribute("href", "/esqueci-senha");
  });

  it("sem token na URL nem mostra o formulário", () => {
    navigation.search = new URLSearchParams();
    renderWithQuery(<SetPasswordForm />);

    expect(screen.getByRole("alert")).toHaveTextContent("Link incompleto");
    expect(screen.queryByLabelText("Nova senha")).not.toBeInTheDocument();
  });
});

describe("ForgotPasswordForm", () => {
  it("envia o e-mail e mostra uma mensagem neutra", async () => {
    const calls = fakeApi(() => new Response(null, { status: 202 }));
    // o backend responde 202 sem corpo
    renderWithQuery(<ForgotPasswordForm />);

    await userEvent.type(screen.getByLabelText("E-mail"), "ana@gymapp.com");
    await userEvent.click(screen.getByRole("button", { name: "Enviar link" }));

    await waitFor(() => expect(screen.getByRole("status")).toHaveTextContent("Se este e-mail tiver cadastro"));
    expect(calls[0]).toEqual({ url: "/api/auth/password/forgot", method: "POST", body: { email: "ana@gymapp.com" } });
  });
});
