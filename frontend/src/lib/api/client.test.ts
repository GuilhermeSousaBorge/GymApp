import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

import { api } from "./client";
import { ApiError } from "./errors";

/**
 * api(): a única porta do front para o backend.
 *
 * - sempre same-origin (o rewrite do next.config.ts leva /api ao backend)
 * - nunca lê nem guarda token de auth: os cookies HttpOnly vão sozinhos (ADR 004)
 * - em POST/PUT/PATCH/DELETE manda o X-XSRF-TOKEN lido do cookie XSRF-TOKEN (B9)
 * - em 401 tenta POST /api/auth/refresh UMA vez e repete a chamada (B8)
 *
 * O fetch é falso em todos os testes: cada um diz o que o "backend" responde.
 */

type Call = { url: string; init: RequestInit };

let calls: Call[];
let handler: (url: string, init: RequestInit) => Response | Promise<Response>;

beforeEach(() => {
  calls = [];
  clearCookies();
  vi.stubGlobal(
    "fetch",
    vi.fn(async (input: RequestInfo | URL, init: RequestInit = {}) => {
      const url = String(input);
      calls.push({ url, init });
      return handler(url, init);
    }),
  );
});

afterEach(() => {
  vi.unstubAllGlobals();
});

// ------------------------------------------------------------------ básico

describe("chamadas simples", () => {
  it("GET devolve o JSON da resposta", async () => {
    handler = () => json(200, { id: "1", name: "Ana" });

    const me = await api<{ id: string; name: string }>("/api/me");

    expect(me).toEqual({ id: "1", name: "Ana" });
    expect(calls[0].url).toBe("/api/me");
    expect(calls[0].init.method ?? "GET").toBe("GET");
  });

  it("toda chamada vai com credentials same-origin", async () => {
    handler = () => json(200, {});

    await api("/api/me");

    expect(calls[0].init.credentials).toBe("same-origin");
  });

  it("204 devolve undefined", async () => {
    setCookie("XSRF-TOKEN", "abc");
    handler = () => new Response(null, { status: 204 });

    const result = await api("/api/auth/logout", { method: "POST" });

    expect(result).toBeUndefined();
  });

  it("body vira JSON com Content-Type application/json", async () => {
    setCookie("XSRF-TOKEN", "abc");
    handler = () => json(200, {});

    await api("/api/auth/login", { method: "POST", body: { email: "ana@gymapp.com", password: "x" } });

    expect(calls[0].init.body).toBe(JSON.stringify({ email: "ana@gymapp.com", password: "x" }));
    expect(header(calls[0], "Content-Type")).toBe("application/json");
  });

  it("nunca manda header Authorization", async () => {
    setCookie("XSRF-TOKEN", "abc");
    handler = () => json(200, {});

    await api("/api/me");
    await api("/api/auth/login", { method: "POST", body: {} });

    expect(header(calls[0], "Authorization")).toBeNull();
    expect(header(calls[1], "Authorization")).toBeNull();
  });
});

// ------------------------------------------------------------------ erros

describe("erros", () => {
  it("resposta de erro vira ApiError com os dados do ProblemDetail", async () => {
    setCookie("XSRF-TOKEN", "abc");
    handler = () =>
      problem(400, "VALIDATION_ERROR", "Dados inválidos", [{ field: "email", message: "inválido" }]);

    const error = await failure(api("/api/auth/login", { method: "POST", body: {} }));

    expect(error).toBeInstanceOf(ApiError);
    expect(error.status).toBe(400);
    expect(error.code).toBe("VALIDATION_ERROR");
    expect(error.errors).toEqual([{ field: "email", message: "inválido" }]);
  });
});

// ------------------------------------------------------------------ CSRF

describe("CSRF", () => {
  it("POST, PUT, PATCH e DELETE mandam o X-XSRF-TOKEN com o valor do cookie", async () => {
    setCookie("outro", "1");
    setCookie("XSRF-TOKEN", "token-123");
    handler = () => json(200, {});

    for (const method of ["POST", "PUT", "PATCH", "DELETE"] as const) {
      await api("/api/students/1", { method });
    }

    for (const call of calls) {
      expect(header(call, "X-XSRF-TOKEN")).toBe("token-123");
    }
  });

  it("GET não manda X-XSRF-TOKEN", async () => {
    setCookie("XSRF-TOKEN", "token-123");
    handler = () => json(200, {});

    await api("/api/me");

    expect(header(calls[0], "X-XSRF-TOKEN")).toBeNull();
  });

  it("sem o cookie, busca GET /api/auth/csrf antes do POST", async () => {
    // primeira visita: o navegador ainda não tem o XSRF-TOKEN
    handler = (url) => {
      if (url === "/api/auth/csrf") {
        setCookie("XSRF-TOKEN", "novo-token"); // no navegador, o Set-Cookie faz isso
        return new Response(null, { status: 204 });
      }
      return json(200, { email: "ana@gymapp.com" });
    };

    await api("/api/auth/login", { method: "POST", body: {} });

    expect(calls.map((c) => c.url)).toEqual(["/api/auth/csrf", "/api/auth/login"]);
    expect(header(calls[1], "X-XSRF-TOKEN")).toBe("novo-token");
  });
});

// ------------------------------------------------------------------ refresh

describe("refresh automático em 401", () => {
  it("chama o refresh e repete a chamada original", async () => {
    setCookie("XSRF-TOKEN", "abc");
    let meCalls = 0;
    handler = (url) => {
      if (url === "/api/auth/refresh") return new Response(null, { status: 204 });
      meCalls++;
      return meCalls === 1 ? problem(401, "UNAUTHORIZED", "Token vencido") : json(200, { name: "Ana" });
    };

    const me = await api<{ name: string }>("/api/me");

    expect(me).toEqual({ name: "Ana" });
    expect(calls.map((c) => c.url)).toEqual(["/api/me", "/api/auth/refresh", "/api/me"]);
  });

  it("o refresh é um POST com X-XSRF-TOKEN", async () => {
    setCookie("XSRF-TOKEN", "abc");
    let first = true;
    handler = (url) => {
      if (url === "/api/auth/refresh") return new Response(null, { status: 204 });
      if (first) {
        first = false;
        return problem(401, "UNAUTHORIZED", "Token vencido");
      }
      return json(200, {});
    };

    await api("/api/me");

    const refresh = calls.find((c) => c.url === "/api/auth/refresh")!;
    expect(refresh.init.method).toBe("POST");
    expect(header(refresh, "X-XSRF-TOKEN")).toBe("abc");
  });

  it("se o refresh falha, lança o 401 e não tenta de novo", async () => {
    setCookie("XSRF-TOKEN", "abc");
    handler = (url) =>
      url === "/api/auth/refresh"
        ? problem(401, "INVALID_REFRESH_TOKEN", "Sessão expirada")
        : problem(401, "UNAUTHORIZED", "Token vencido");

    const error = await failure(api("/api/me"));

    expect(error).toBeInstanceOf(ApiError);
    expect(error.status).toBe(401);
    expect(calls.map((c) => c.url)).toEqual(["/api/me", "/api/auth/refresh"]);
  });

  it("se a chamada repetida der 401 de novo, não entra em loop", async () => {
    setCookie("XSRF-TOKEN", "abc");
    handler = (url) =>
      url === "/api/auth/refresh"
        ? new Response(null, { status: 204 })
        : problem(401, "UNAUTHORIZED", "Sem acesso");

    const error = await failure(api("/api/me"));

    expect(error.status).toBe(401);
    expect(calls.map((c) => c.url)).toEqual(["/api/me", "/api/auth/refresh", "/api/me"]);
  });

  it("várias chamadas com 401 ao mesmo tempo disparam um refresh só", async () => {
    setCookie("XSRF-TOKEN", "abc");
    let refreshed = false;
    handler = async (url) => {
      if (url === "/api/auth/refresh") {
        await new Promise((resolve) => setTimeout(resolve, 20)); // refresh demora um pouco
        refreshed = true;
        return new Response(null, { status: 204 });
      }
      return refreshed ? json(200, { url }) : problem(401, "UNAUTHORIZED", "Token vencido");
    };

    const results = await Promise.all([api("/api/me"), api("/api/students"), api("/api/instructors")]);

    expect(results).toHaveLength(3);
    expect(calls.filter((c) => c.url === "/api/auth/refresh")).toHaveLength(1);
  });

  it("401 do login não tenta refresh: é senha errada, não sessão vencida", async () => {
    setCookie("XSRF-TOKEN", "abc");
    handler = () => problem(401, "INVALID_CREDENTIALS", "Credenciais inválidas");

    const error = await failure(api("/api/auth/login", { method: "POST", body: {} }));

    expect(error.code).toBe("INVALID_CREDENTIALS");
    expect(calls.map((c) => c.url)).toEqual(["/api/auth/login"]);
  });
});

// ------------------------------------------------------------------ apoio

/** Espera a promessa falhar e devolve o ApiError (falha o teste se ela der certo). */
async function failure(promise: Promise<unknown>): Promise<ApiError> {
  try {
    await promise;
  } catch (error) {
    expect(error).toBeInstanceOf(ApiError);
    return error as ApiError;
  }
  throw new Error("era esperado um erro, mas a chamada deu certo");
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
  return new Response(JSON.stringify({ status, detail, code, ...(errors ? { errors } : {}) }), {
    status,
    headers: { "Content-Type": "application/problem+json" },
  });
}

function header(call: Call, name: string): string | null {
  return new Headers(call.init.headers).get(name);
}

function setCookie(name: string, value: string) {
  document.cookie = `${name}=${value}; path=/`;
}

function clearCookies() {
  for (const cookie of document.cookie.split(";")) {
    const name = cookie.split("=")[0].trim();
    if (name) document.cookie = `${name}=; path=/; expires=Thu, 01 Jan 1970 00:00:00 GMT`;
  }
}
