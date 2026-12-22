import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { act, cleanup, renderHook, waitFor } from "@testing-library/react";
import type { ReactNode } from "react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

import { useLogout, useMe } from "./hooks";

/**
 * Hooks de sessão (features/auth/hooks.ts).
 *
 * useMe()
 * - busca GET /api/me pelo api() do F1 e guarda no cache com a chave ["me"]
 * - não tenta de novo sozinho quando falha (retry: false): o api() já faz o
 *   refresh no 401; tentar de novo só atrasaria a ida para o login
 *
 * useLogout()
 * - chama POST /api/auth/logout (com o header de CSRF, como todo POST)
 * - dando certo OU errado: limpa todo o cache do TanStack Query e vai para /login
 *   (se o logout falhar no servidor, o usuário quer sair do mesmo jeito; e o cache
 *   limpo evita que o próximo login veja dados da pessoa anterior)
 */

const navigation = vi.hoisted(() => {
  const replace = vi.fn();
  return { replace, router: { replace, push: () => {}, refresh: () => {} } };
});

vi.mock("next/navigation", () => ({
  useRouter: () => navigation.router,
}));

const ANA = { id: "1", name: "Ana", email: "ana@gymapp.com", role: "ADMIN" };

type Call = { url: string; init: RequestInit };
let calls: Call[];
let meResponse: () => Response;
let logoutResponse: () => Response;
let client: QueryClient;

beforeEach(() => {
  calls = [];
  navigation.replace.mockReset();
  document.cookie = "XSRF-TOKEN=token-123; path=/";
  meResponse = () => json(200, ANA);
  logoutResponse = () => new Response(null, { status: 204 });
  client = new QueryClient({ defaultOptions: { mutations: { retry: false } } });
  vi.stubGlobal(
    "fetch",
    vi.fn(async (input: RequestInfo | URL, init: RequestInit = {}) => {
      const url = String(input);
      calls.push({ url, init });
      if (url === "/api/me") return meResponse();
      if (url === "/api/auth/logout") return logoutResponse();
      if (url === "/api/auth/refresh") return problem(401, "INVALID_REFRESH_TOKEN", "Sessão expirada");
      return new Response(null, { status: 204 });
    }),
  );
});

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

// ------------------------------------------------------------------ useMe

describe("useMe", () => {
  it("busca /api/me e devolve o usuário logado", async () => {
    const { result } = renderHook(() => useMe(), { wrapper });

    await waitFor(() => expect(result.current.isSuccess).toBe(true));
    expect(result.current.data).toEqual(ANA);
    expect(calls.filter((c) => c.url === "/api/me")).toHaveLength(1);
  });

  it('guarda o resultado no cache com a chave ["me"]', async () => {
    const { result } = renderHook(() => useMe(), { wrapper });

    await waitFor(() => expect(result.current.isSuccess).toBe(true));
    expect(client.getQueryData(["me"])).toEqual(ANA);
  });

  it("sem sessão (401 e refresh falhando), vira erro sem tentar de novo", async () => {
    meResponse = () => problem(401, "UNAUTHORIZED", "Não autenticado");

    const { result } = renderHook(() => useMe(), { wrapper });

    await waitFor(() => expect(result.current.isError).toBe(true));
    // 1 chamada original; o api() tenta o refresh e desiste. Sem retry do Query.
    expect(calls.filter((c) => c.url === "/api/me")).toHaveLength(1);
  });
});

// ------------------------------------------------------------------ useLogout

describe("useLogout", () => {
  it("chama POST /api/auth/logout com o header de CSRF", async () => {
    const { result } = renderHook(() => useLogout(), { wrapper });

    act(() => result.current.mutate());

    await waitFor(() => expect(navigation.replace).toHaveBeenCalled());
    const logout = calls.find((c) => c.url === "/api/auth/logout")!;
    expect(logout.init.method).toBe("POST");
    expect(new Headers(logout.init.headers).get("X-XSRF-TOKEN")).toBe("token-123");
  });

  it("depois de sair, limpa o cache e vai para /login", async () => {
    client.setQueryData(["me"], ANA);
    client.setQueryData(["students"], [{ id: "s1" }]);
    const { result } = renderHook(() => useLogout(), { wrapper });

    act(() => result.current.mutate());

    await waitFor(() => expect(navigation.replace).toHaveBeenCalledWith("/login"));
    expect(client.getQueryData(["me"])).toBeUndefined();
    expect(client.getQueryData(["students"])).toBeUndefined();
  });

  it("mesmo se o servidor falhar, limpa o cache e vai para /login", async () => {
    logoutResponse = () => problem(500, "INTERNAL_ERROR", "Erro inesperado");
    client.setQueryData(["me"], ANA);
    const { result } = renderHook(() => useLogout(), { wrapper });

    act(() => result.current.mutate());

    await waitFor(() => expect(navigation.replace).toHaveBeenCalledWith("/login"));
    expect(client.getQueryData(["me"])).toBeUndefined();
  });
});

// ------------------------------------------------------------------ apoio

function wrapper({ children }: { children: ReactNode }) {
  return <QueryClientProvider client={client}>{children}</QueryClientProvider>;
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
