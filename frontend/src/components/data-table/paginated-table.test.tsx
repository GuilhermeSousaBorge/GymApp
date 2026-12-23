import { cleanup, screen } from "@testing-library/react";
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

  it("lista vazia avisa", async () => {
    renderTable(vi.fn(async () => page([], 0)));

    expect(await screen.findByText("Nada encontrado.")).toBeInTheDocument();
  });
});
