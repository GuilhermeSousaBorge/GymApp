import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { cleanup, render, screen, waitFor, within } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

import { fakeApi, json, renderWithQuery } from "@/test/fake-api";
import { ExercisesList } from "./exercises-list";

const navigation = vi.hoisted(() => ({ search: new URLSearchParams(), router: { push: () => {}, replace: () => {} } }));

vi.mock("next/navigation", () => ({
  useRouter: () => navigation.router,
  usePathname: () => "/exercicios",
  useSearchParams: () => navigation.search,
}));

const supino = { id: "e1", name: "Supino Reto", muscleGroup: "CHEST", equipment: "Barra", active: true };
const prancha = { id: "e2", name: "Prancha", muscleGroup: "CORE", equipment: null, active: false };

const answer = () =>
  json(200, { content: [supino, prancha], page: 0, size: 20, totalElements: 2, totalPages: 1 });

/** os parâmetros da única chamada, sem depender da ordem deles */
const paramsOf = (url: string) => Object.fromEntries(new URL(url, "http://localhost").searchParams);

beforeEach(() => {
  navigation.search = new URLSearchParams();
});

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

describe("ExercisesList", () => {
  it("mostra nome com link, grupo em português, equipamento e status", async () => {
    fakeApi(answer);
    renderWithQuery(<ExercisesList />);

    const link = await screen.findByRole("link", { name: "Supino Reto" });
    expect(link).toHaveAttribute("href", "/exercicios/e1");
    const first = within(link.closest("tr")!);
    expect(first.getByText("Peitoral")).toBeInTheDocument();
    expect(first.getByText("Barra")).toBeInTheDocument();
    expect(first.getByText("Ativo")).toBeInTheDocument();

    const second = within(screen.getByRole("link", { name: "Prancha" }).closest("tr")!);
    expect(second.getByText("Abdômen e core")).toBeInTheDocument();
    expect(second.getByText("-")).toBeInTheDocument();
    expect(second.getByText("Inativo")).toBeInTheDocument();
  });

  it("tem o botão de cadastro, a busca e os filtros", async () => {
    fakeApi(answer);
    renderWithQuery(<ExercisesList />);

    expect(screen.getByRole("link", { name: "Novo exercício" })).toHaveAttribute("href", "/exercicios/novo");
    expect(screen.getByLabelText("Buscar por nome")).toBeInTheDocument();
    expect(screen.getByLabelText("Grupo muscular")).toBeInTheDocument();
    await screen.findByRole("link", { name: "Supino Reto" });
  });

  it("sem filtro, não manda filtro nenhum para a API", async () => {
    const calls = fakeApi(answer);
    renderWithQuery(<ExercisesList />);

    await waitFor(() => expect(calls).toHaveLength(1));
    expect(paramsOf(calls[0].url)).toEqual({ page: "0" });
  });

  it("manda para a API os filtros que estão na URL", async () => {
    navigation.search = new URLSearchParams("muscleGroup=CHEST&active=false&q=sup&page=1");
    const calls = fakeApi(answer);
    renderWithQuery(<ExercisesList />);

    await waitFor(() => expect(calls).toHaveLength(1));
    expect(paramsOf(calls[0].url)).toEqual({ muscleGroup: "CHEST", active: "false", q: "sup", page: "1" });
  });

  it("trocar o filtro busca de novo, em vez de mostrar o que estava no cache", async () => {
    navigation.search = new URLSearchParams("active=true");
    const calls = fakeApi(answer);
    const { rerender } = renderWithQueryClient();
    await waitFor(() => expect(calls).toHaveLength(1));

    navigation.search = new URLSearchParams("active=false");
    rerender();

    await waitFor(() => expect(calls).toHaveLength(2));
    expect(paramsOf(calls[1].url).active).toBe("false");
  });
});

/** o mesmo QueryClient nas duas renderizações: é nele que o cache mora */
function renderWithQueryClient() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false, staleTime: Infinity } } });
  const ui = () => (
    <QueryClientProvider client={client}>
      <ExercisesList />
    </QueryClientProvider>
  );
  const view = render(ui());
  return { rerender: () => view.rerender(ui()) };
}
