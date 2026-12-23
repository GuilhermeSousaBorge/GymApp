import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render } from "@testing-library/react";
import type { ReactElement } from "react";
import { vi } from "vitest";

export type Call = { url: string; method: string; body: unknown };

export const json = (status: number, body: unknown) =>
  new Response(JSON.stringify(body), { status, headers: { "Content-Type": "application/json" } });

export const problem = (status: number, code: string, detail: string, errors?: unknown) =>
  json(status, { status, code, detail, errors });

/**
 * Troca o fetch por um falso e devolve a lista de chamadas feitas.
 * `handler` responde cada uma. O cookie de CSRF já vem pronto.
 */
export function fakeApi(handler: (url: string, method: string) => Response) {
  const calls: Call[] = [];
  document.cookie = "XSRF-TOKEN=token-123; path=/";
  vi.stubGlobal(
    "fetch",
    vi.fn(async (input: RequestInfo | URL, init: RequestInit = {}) => {
      const url = String(input);
      const method = init.method ?? "GET";
      calls.push({ url, method, body: init.body ? JSON.parse(String(init.body)) : undefined });
      return handler(url, method);
    }),
  );
  return calls;
}

export function renderWithQuery(ui: ReactElement) {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false }, mutations: { retry: false } } });
  return render(<QueryClientProvider client={client}>{ui}</QueryClientProvider>);
}
