import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { cleanup, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

import { LoginForm } from "./login-form";

/**
 * Formulário de login (client component).
 *
 * - valida no navegador com o loginSchema antes de chamar a API
 * - chama POST /api/auth/login pelo api() do F1 e, se der certo, vai para ?next
 * - ?next só vale se for caminho interno ("/alunos"); qualquer outra coisa vira "/"
 *   (senão alguém manda o link /login?next=https://site-falso.com: open redirect)
 * - erro do backend aparece na tela: mensagem geral num role="alert", erros de campo no campo
 * - ao abrir, tenta um refresh silencioso: se ainda há sessão, nem mostra o form
 */

// o router do Next é o mesmo objeto em todo render; o falso também precisa ser,
// senão um useEffect que depende dele roda de novo a cada render
const navigation = vi.hoisted(() => {
  const replace = vi.fn();
  return {
    replace,
    router: { replace, push: () => {}, refresh: () => {} },
    search: new URLSearchParams(),
  };
});

vi.mock("next/navigation", () => ({
  useRouter: () => navigation.router,
  useSearchParams: () => navigation.search,
}));

type Call = { url: string; init: RequestInit };
let calls: Call[];
let refreshResponse: () => Response;
let loginResponse: () => Response | Promise<Response>;

beforeEach(() => {
  calls = [];
  navigation.replace.mockReset();
  navigation.search = new URLSearchParams();
  document.cookie = "XSRF-TOKEN=token-123; path=/";
  refreshResponse = () => problem(401, "INVALID_REFRESH_TOKEN", "Sessão expirada");
  loginResponse = () => json(200, { id: "1", name: "Ana", email: "ana@gymapp.com", role: "ADMIN" });
  vi.stubGlobal(
    "fetch",
    vi.fn(async (input: RequestInfo | URL, init: RequestInit = {}) => {
      const url = String(input);
      calls.push({ url, init });
      if (url === "/api/auth/refresh") return refreshResponse();
      if (url === "/api/auth/login") return loginResponse();
      return new Response(null, { status: 204 });
    }),
  );
});

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

// ------------------------------------------------------------------ login

describe("login", () => {
  it("com dados certos, chama a API e vai para a home", async () => {
    renderForm();

    await fillAndSubmit("ana@gymapp.com", "senha-forte-123");

    await waitFor(() => expect(navigation.replace).toHaveBeenCalledWith("/"));
    const login = calls.find((c) => c.url === "/api/auth/login")!;
    expect(login.init.method).toBe("POST");
    expect(JSON.parse(String(login.init.body))).toEqual({
      email: "ana@gymapp.com",
      password: "senha-forte-123",
    });
  });

  it("volta para a página do ?next", async () => {
    navigation.search = new URLSearchParams({ next: "/alunos?page=2" });
    renderForm();

    await fillAndSubmit("ana@gymapp.com", "senha-forte-123");

    await waitFor(() => expect(navigation.replace).toHaveBeenCalledWith("/alunos?page=2"));
  });

  it.each(["https://site-falso.com", "//site-falso.com", "/\\site-falso.com", "javascript:alert(1)"])(
    "ignora ?next=%s e vai para a home",
    async (next) => {
      navigation.search = new URLSearchParams({ next });
      renderForm();

      await fillAndSubmit("ana@gymapp.com", "senha-forte-123");

      await waitFor(() => expect(navigation.replace).toHaveBeenCalledWith("/"));
    },
  );

  it("o botão fica desabilitado enquanto o login está em andamento", async () => {
    let finish!: (response: Response) => void;
    loginResponse = () => new Promise((resolve) => (finish = resolve));
    renderForm();

    await fillAndSubmit("ana@gymapp.com", "senha-forte-123");

    await waitFor(() => expect(screen.getByRole("button", { name: /entrar/i })).toBeDisabled());
    finish(json(200, { id: "1", name: "Ana", email: "ana@gymapp.com", role: "ADMIN" }));
    await waitFor(() => expect(navigation.replace).toHaveBeenCalled());
  });
});

// ------------------------------------------------------------------ erros

describe("erros", () => {
  it("campos inválidos mostram erro sem chamar a API", async () => {
    renderForm();
    await screen.findByLabelText(/e-mail/i);

    await userEvent.click(screen.getByRole("button", { name: /entrar/i }));

    expect(await screen.findAllByText(/./, { selector: "[data-field-error]" })).toHaveLength(2);
    expect(calls.some((c) => c.url === "/api/auth/login")).toBe(false);
  });

  it("credenciais erradas mostram a mensagem do backend", async () => {
    loginResponse = () => problem(401, "INVALID_CREDENTIALS", "Credenciais inválidas");
    renderForm();

    await fillAndSubmit("ana@gymapp.com", "senha-errada");

    expect(await screen.findByRole("alert")).toHaveTextContent("Credenciais inválidas");
    expect(navigation.replace).not.toHaveBeenCalled();
  });

  it("erro de validação do backend aparece no campo certo", async () => {
    loginResponse = () =>
      problem(400, "VALIDATION_ERROR", "Dados inválidos", [
        { field: "email", message: "e-mail não aceito pelo servidor" },
      ]);
    renderForm();

    await fillAndSubmit("ana@gymapp.com", "senha-forte-123");

    const emailError = await screen.findByText("e-mail não aceito pelo servidor");
    expect(emailError).toHaveAttribute("data-field-error", "email");
  });
});

// ------------------------------------------------------------------ refresh silencioso

describe("refresh silencioso ao abrir", () => {
  it("se o refresh funciona, vai direto para o ?next sem mostrar o form", async () => {
    refreshResponse = () => new Response(null, { status: 204 });
    navigation.search = new URLSearchParams({ next: "/alunos" });
    renderForm();

    await waitFor(() => expect(navigation.replace).toHaveBeenCalledWith("/alunos"));
    expect(calls.some((c) => c.url === "/api/auth/login")).toBe(false);
  });

  it("se o refresh falha, mostra o formulário", async () => {
    renderForm();

    expect(await screen.findByLabelText(/e-mail/i)).toBeInTheDocument();
    expect(calls.filter((c) => c.url === "/api/auth/refresh")).toHaveLength(1);
    expect(navigation.replace).not.toHaveBeenCalled();
  });
});

// ------------------------------------------------------------------ apoio

function renderForm() {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false }, mutations: { retry: false } },
  });
  return render(
    <QueryClientProvider client={client}>
      <LoginForm />
    </QueryClientProvider>,
  );
}

async function fillAndSubmit(email: string, password: string) {
  const user = userEvent.setup();
  await user.type(await screen.findByLabelText(/e-mail/i), email);
  await user.type(screen.getByLabelText(/senha/i), password);
  await user.click(screen.getByRole("button", { name: /entrar/i }));
}

function json(status: number, body: unknown): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { "Content-Type": "application/json" },
  });
}

function problem(
  status: number,
  code: string,
  detail: string,
  errors?: { field: string; message: string }[],
): Response {
  return new Response(JSON.stringify({ status, code, detail, ...(errors ? { errors } : {}) }), {
    status,
    headers: { "Content-Type": "application/problem+json" },
  });
}
