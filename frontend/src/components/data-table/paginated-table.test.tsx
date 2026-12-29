import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { cleanup, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

import { renderWithQuery } from "@/test/fake-api";
import { PaginatedTable } from "./paginated-table";

/** F5: tabela genérica com página e busca guardadas na URL. */

const navigation = vi.hoisted(() => ({
  replace: vi.fn(),
  search: new URLSearchParams(),
}));

vi.mock("next/navigation", () => ({
  useRouter: () => ({ replace: navigation.replace }),
  usePathname: () => "/alunos",
  useSearchParams: () => navigation.search,
}));

/** os parâmetros da última URL pedida, sem depender da ordem deles */
const lastUrl = () =>
  Object.fromEntries(new URL(navigation.replace.mock.lastCall?.[0], "http://localhost").searchParams);

type Row = { id: string; name: string };

const page = (content: Row[], totalPages = 3) => ({
  content,
  page: 0,
  size: 20,
  totalElements: 41,
  totalPages,
});

function renderTable(fetchPage = vi.fn(async () => page([{ id: "1", name: "Ana" }]))) {
  renderWithQuery(
    <PaginatedTable<Row>
      queryKey="rows"
      fetchPage={fetchPage}
      rowKey={(row) => row.id}
      searchLabel="Buscar"
      columns={[{ header: "Nome", cell: (row) => row.name }]}
    />,
  );
  return fetchPage;
}

beforeEach(() => {
  navigation.replace.mockReset();
  navigation.search = new URLSearchParams();
});

afterEach(cleanup);

describe("PaginatedTable", () => {
  it("busca a página e o termo que estão na URL", async () => {
    navigation.search = new URLSearchParams("page=1&q=an");
    const fetchPage = renderTable();

    expect(await screen.findByRole("cell", { name: "Ana" })).toBeInTheDocument();
    expect(fetchPage).toHaveBeenCalledWith({ page: 1, q: "an" });
    expect(screen.getByLabelText("Buscar")).toHaveValue("an");
    expect(screen.getByText(/Página 2 de 3/)).toBeInTheDocument();
  });

  it("Próxima muda a URL; Anterior fica desligado na primeira página", async () => {
    renderTable();
    await screen.findByRole("cell", { name: "Ana" });

    expect(screen.getByRole("button", { name: "Anterior" })).toBeDisabled();
    await userEvent.click(screen.getByRole("button", { name: "Próxima" }));
    expect(navigation.replace).toHaveBeenCalledWith("/alunos?page=1");
  });

  it("buscar volta para a primeira página", async () => {
    navigation.search = new URLSearchParams("page=2");
    renderTable();

    await userEvent.type(screen.getByLabelText("Buscar"), "bia");
    await userEvent.click(screen.getByRole("button", { name: "Buscar" }));

    expect(navigation.replace).toHaveBeenCalledWith("/alunos?q=bia");
  });

  // ---- F10, passo 1: filtros da tela

  it("trocar de página e buscar mantêm os outros filtros da URL", async () => {
    navigation.search = new URLSearchParams("month=2027-01&status=PAID&page=1");
    renderTable();
    await screen.findByRole("cell", { name: "Ana" });

    await userEvent.click(screen.getByRole("button", { name: "Próxima" }));
    expect(lastUrl()).toEqual({ month: "2027-01", status: "PAID", page: "2" });

    await userEvent.click(screen.getByRole("button", { name: "Anterior" }));
    expect(lastUrl()).toEqual({ month: "2027-01", status: "PAID" });

    await userEvent.type(screen.getByLabelText("Buscar"), "bia");
    await userEvent.click(screen.getByRole("button", { name: "Buscar" }));
    expect(lastUrl()).toEqual({ month: "2027-01", status: "PAID", q: "bia" });
  });

  it("limpar a busca tira o q da URL", async () => {
    navigation.search = new URLSearchParams("month=2027-01&q=bia");
    renderTable();

    await userEvent.clear(screen.getByLabelText("Buscar"));
    await userEvent.click(screen.getByRole("button", { name: "Buscar" }));

    expect(lastUrl()).toEqual({ month: "2027-01" });
  });

  it("mudar um filtro busca de novo, e cada filtro tem o seu cache", async () => {
    const client = new QueryClient();
    const table = (status: string) => (
      <QueryClientProvider client={client}>
        <PaginatedTable<Row>
          queryKey="rows"
          filters={{ status }}
          fetchPage={async () => page([{ id: status, name: `linha ${status}` }])}
          rowKey={(row) => row.id}
          columns={[{ header: "Nome", cell: (row) => row.name }]}
        />
      </QueryClientProvider>
    );

    const { rerender } = render(table("PAID"));
    expect(await screen.findByRole("cell", { name: "linha PAID" })).toBeInTheDocument();

    rerender(table("OVERDUE"));
    expect(await screen.findByRole("cell", { name: "linha OVERDUE" })).toBeInTheDocument();
  });

  it("lista vazia avisa", async () => {
    renderTable(vi.fn(async () => page([], 0)));

    expect(await screen.findByText("Nada encontrado.")).toBeInTheDocument();
  });
});
