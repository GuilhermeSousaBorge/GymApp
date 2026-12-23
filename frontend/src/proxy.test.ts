import { NextRequest } from "next/server";
import { getRedirectUrl, unstable_doesMiddlewareMatch } from "next/experimental/testing/server";
import { describe, expect, it } from "vitest";

import { config, proxy } from "./proxy";

/**
 * proxy.ts roda ANTES da página (Next 16). Só decide para onde a pessoa vai:
 * - sem cookie access_token numa rota privada → /login?next=<onde ela queria ir>
 * - com access_token tentando abrir /login → /
 *
 * Não valida o JWT (quem valida é o backend). Ver o cookie aqui é só para não
 * renderizar uma página que com certeza daria 401.
 */

const BASE = "http://localhost:3000";

function request(path: string, cookies: Record<string, string> = {}) {
  const req = new NextRequest(`${BASE}${path}`);
  for (const [name, value] of Object.entries(cookies)) req.cookies.set(name, value);
  return req;
}

const LOGGED_IN = { access_token: "qualquer-jwt" };

describe("rotas privadas", () => {
  it("sem sessão manda para /login guardando o destino em ?next", async () => {
    const response = await proxy(request("/alunos"));

    expect(getRedirectUrl(response)).toBe(`${BASE}/login?next=%2Falunos`);
  });

  it("o ?next guarda também a query string", async () => {
    const response = await proxy(request("/alunos?page=2&q=ana"));

    const next = new URL(getRedirectUrl(response)!).searchParams.get("next");
    expect(next).toBe("/alunos?page=2&q=ana");
  });

  it("a home também é privada", async () => {
    const response = await proxy(request("/"));

    expect(getRedirectUrl(response)).toBe(`${BASE}/login?next=%2F`);
  });

  it("com o cookie access_token a página abre", async () => {
    const response = await proxy(request("/alunos", LOGGED_IN));

    expect(getRedirectUrl(response)).toBeNull();
  });
});

describe("rotas públicas", () => {
  it.each(["/login", "/definir-senha?token=abc", "/esqueci-senha"])(
    "%s abre sem sessão",
    async (path) => {
      const response = await proxy(request(path));

      expect(getRedirectUrl(response)).toBeNull();
    },
  );

  it("quem já está logado e abre /login vai para a home", async () => {
    const response = await proxy(request("/login", LOGGED_IN));

    expect(getRedirectUrl(response)).toBe(`${BASE}/`);
  });
});

describe("links de e-mail", () => {
  it.each(["/definir-senha?token=abc", "/esqueci-senha"])(
    "%s abre mesmo com sessão no navegador",
    async (path) => {
      const response = await proxy(request(path, LOGGED_IN));

      expect(getRedirectUrl(response)).toBeNull();
    },
  );
});

describe("matcher", () => {
  it("roda nas páginas", () => {
    expect(unstable_doesMiddlewareMatch({ config, url: "/alunos" })).toBe(true);
    expect(unstable_doesMiddlewareMatch({ config, url: "/login" })).toBe(true);
    expect(unstable_doesMiddlewareMatch({ config, url: "/" })).toBe(true);
  });

  it("não roda na API nem nos arquivos estáticos", () => {
    // /api é do backend: quem decide 401 lá é o Spring
    expect(unstable_doesMiddlewareMatch({ config, url: "/api/me" })).toBe(false);
    expect(unstable_doesMiddlewareMatch({ config, url: "/_next/static/chunks/main.js" })).toBe(false);
    expect(unstable_doesMiddlewareMatch({ config, url: "/_next/image?url=x" })).toBe(false);
    expect(unstable_doesMiddlewareMatch({ config, url: "/favicon.ico" })).toBe(false);
  });
});
