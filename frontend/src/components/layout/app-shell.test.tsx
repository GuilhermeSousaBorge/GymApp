import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { cleanup, render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
 
import { AppShell } from "./app-shell";
 
/**
 * Moldura da área logada (client component), usada pelo app/(app)/layout.tsx.
 *
 * - enquanto o useMe carrega: mostra "Carregando..." e ainda NÃO mostra a página
 * - carregou: mostra o nome do usuário, o menu do papel dele (menuFor) e a página
 * - o useMe falhou (sessão acabou de vez): vai para /login
 * - botão "Sair": usa o useLogout
 * - o item da página atual tem aria-current="page" (e só ele); subpáginas contam
 * - no celular, o botão "Menu" abre o mesmo menu, que fecha ao escolher um item
 */
 
const navigation = vi.hoisted(() => {
  const replace = vi.fn();
  return { replace, pathname: "/", router: { replace, push: () => {}, refresh: () => {} } };
});
 
vi.mock("next/navigation", () => ({
  useRouter: () => navigation.router,
  usePathname: () => navigation.pathname,
}));
 
type Call = { url: string; init: RequestInit };
let calls: Call[];
let meResponse: () => Response | Promise<Response>;
 
beforeEach(() => {
  calls = [];
  navigation.replace.mockReset();
  navigation.pathname = "/";
  document.cookie = "XSRF-TOKEN=token-123; path=/";
  meResponse = () => json(200, user("ADMIN"));
  vi.stubGlobal(
    "fetch",
    vi.fn(async (input: RequestInfo | URL, init: RequestInit = {}) => {
      const url = String(input);
      calls.push({ url, init });
      if (url === "/api/me") return meResponse();
      if (url === "/api/auth/refresh") return problem(401, "INVALID_REFRESH_TOKEN", "Sessão expirada");
      return new Response(null, { status: 204 });
    }),
  );
});
 
afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});
 
describe("AppShell", () => {
  it("enquanto carrega, mostra Carregando... e ainda não mostra a página", async () => {
    meResponse = () => new Promise(() => {}); // nunca responde
    renderShell();
 
    expect(await screen.findByText(/carregando/i)).toBeInTheDocument();
    expect(screen.queryByText("conteúdo da página")).not.toBeInTheDocument();
  });
 
  it("carregou: mostra o nome do usuário e a página", async () => {
    renderShell();
 
    expect(await screen.findByText("Ana")).toBeInTheDocument();
    expect(screen.getByText("conteúdo da página")).toBeInTheDocument();
  });
 
  it("ADMIN: menu com Início, Alunos e Usuários apontando para as rotas certas", async () => {
    renderShell();
 
    const nav = await screen.findByRole("navigation");
    expect(nav).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Início" })).toHaveAttribute("href", "/");
    expect(screen.getByRole("link", { name: "Alunos" })).toHaveAttribute("href", "/alunos");
    expect(screen.getByRole("link", { name: "Usuários" })).toHaveAttribute("href", "/usuarios");
  });
 
  it("STUDENT: não vê Alunos nem Usuários", async () => {
    meResponse = () => json(200, user("STUDENT"));
    renderShell();
 
    expect(await screen.findByRole("link", { name: "Início" })).toBeInTheDocument();
    expect(screen.queryByRole("link", { name: "Alunos" })).not.toBeInTheDocument();
    expect(screen.queryByRole("link", { name: "Usuários" })).not.toBeInTheDocument();
  });
 
  it("sem sessão (useMe falhou), vai para /login", async () => {
    meResponse = () => problem(401, "UNAUTHORIZED", "Não autenticado");
    renderShell();
 
    await waitFor(() => expect(navigation.replace).toHaveBeenCalledWith("/login"));
    expect(screen.queryByText("conteúdo da página")).not.toBeInTheDocument();
  });
 
  it('o botão "Sair" faz logout e vai para /login', async () => {
    renderShell();
    const user = userEvent.setup();
 
    await user.click(await screen.findByRole("button", { name: "Sair" }));
 
    await waitFor(() => expect(navigation.replace).toHaveBeenCalledWith("/login"));
    expect(calls.some((c) => c.url === "/api/auth/logout" && c.init.method === "POST")).toBe(true);
  });
});
 
// ------------------------------------------------------------------ item atual
 
describe("item atual do menu", () => {
  it.each([
    ["/", "Início"],
    ["/alunos", "Alunos"],
    ["/alunos/novo", "Alunos"],
    ["/usuarios", "Usuários"],
  ])("em %s, só %s fica marcado", async (pathname, label) => {
    navigation.pathname = pathname;
    renderShell();
 
    await screen.findByRole("navigation");
    const current = screen.getAllByRole("link").filter((link) => link.getAttribute("aria-current") === "page");
    expect(current.map((link) => link.textContent)).toEqual([label]);
  });
 
  it("rota que só começa parecida não marca o item", async () => {
    navigation.pathname = "/alunos-antigos";
    renderShell();
 
    expect(await screen.findByRole("link", { name: "Alunos" })).not.toHaveAttribute("aria-current", "page");
  });
});
 
// ------------------------------------------------------------------ celular
 
describe("menu no celular", () => {
  it('o botão "Menu" abre o menu e escolher um item fecha', async () => {
    renderShell();
    const user = userEvent.setup();
 
    await user.click(await screen.findByRole("button", { name: "Menu" }));
    const dialog = await screen.findByRole("dialog", { name: "Menu" });
    await user.click(within(dialog).getByRole("link", { name: "Alunos" }));
 
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
  });
});
 
// ------------------------------------------------------------------ apoio
 
function renderShell() {
  const client = new QueryClient({
    defaultOptions: { queries: { retry: false }, mutations: { retry: false } },
  });
  return render(
    <QueryClientProvider client={client}>
      <AppShell>
        <p>conteúdo da página</p>
      </AppShell>
    </QueryClientProvider>,
  );
}
 
function user(role: "ADMIN" | "INSTRUCTOR" | "STUDENT") {
  return { id: "1", name: "Ana", email: "ana@gymapp.com", role };
}
 
function json(status: number, body: unknown) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { "Content-Type": "application/json" },
  });
}
 
function problem(status: number, code: string, detail: string) {
  return new Response(JSON.stringify({ status, code, detail, title: detail }), {
    status,
    headers: { "Content-Type": "application/problem+json" },
  });
}
 