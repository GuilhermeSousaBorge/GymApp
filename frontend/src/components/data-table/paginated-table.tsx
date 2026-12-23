"use client"

import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { usePathname, useRouter, useSearchParams } from "next/navigation";
import { useState, type ReactNode } from "react";

import type { PageResponse } from "@/lib/api/types";

export type Column<T> = {
  header: string;
  cell: (row: T) => ReactNode;
};

type Props<T> = {
  /** nome da lista no cache; invalidar [queryKey] recarrega todas as páginas */
  queryKey: string;
  fetchPage: (params: { page: number; q: string }) => Promise<PageResponse<T>>;
  columns: Column<T>[];
  rowKey: (row: T) => string;
  /** texto do campo de busca; sem ele, a lista não tem busca */
  searchLabel?: string;
};

/**
 * Tabela para qualquer endpoint que devolve PageResponse.
 * A página e a busca ficam na URL (?page=&q=), então o link pode ser
 * compartilhado e o botão voltar do navegador funciona.
 */
export function PaginatedTable<T>({ queryKey, fetchPage, columns, rowKey, searchLabel }: Props<T>) {
  const router = useRouter();
  const pathname = usePathname();
  const searchParams = useSearchParams();

  const q = searchParams.get("q") ?? "";
  // page começa em 0, igual à API; lixo na URL vira 0
  const page = Math.max(0, Math.trunc(Number(searchParams.get("page")) || 0));

  const [draft, setDraft] = useState(q);
  const [lastQ, setLastQ] = useState(q);
  // se a URL mudou por fora (voltar/avançar), o campo acompanha
  if (q !== lastQ) {
    setLastQ(q);
    setDraft(q);
  }

  const query = useQuery({
    queryKey: [queryKey, { page, q }],
    queryFn: () => fetchPage({ page, q }),
    // mantém a página anterior na tela enquanto a próxima carrega (não pisca)
    placeholderData: keepPreviousData,
  });

  function goTo(nextPage: number, nextQ: string) {
    const params = new URLSearchParams();
    if (nextQ) params.set("q", nextQ);
    if (nextPage > 0) params.set("page", String(nextPage));
    const text = params.toString();
    router.replace(text ? `${pathname}?${text}` : pathname);
  }

  return (
    <div>
      {searchLabel && (
        <form
          role="search"
          onSubmit={(event) => {
            event.preventDefault();
            goTo(0, draft.trim());
          }}
        >
          <label htmlFor={`${queryKey}-q`}>{searchLabel}</label>
          <input id={`${queryKey}-q`} type="search" value={draft} onChange={(e) => setDraft(e.target.value)} />
          <button type="submit">Buscar</button>
        </form>
      )}

      {query.isPending && <p>Carregando...</p>}
      {query.isError && <p role="alert">{query.error.message}</p>}
      {query.data && query.data.content.length === 0 && <p>Nada encontrado.</p>}

      {query.data && query.data.content.length > 0 && (
        <>
          <table>
            <thead>
              <tr>
                {columns.map((column) => (
                  <th key={column.header} scope="col">{column.header}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {query.data.content.map((row) => (
                <tr key={rowKey(row)}>
                  {columns.map((column) => (
                    <td key={column.header}>{column.cell(row)}</td>
                  ))}
                </tr>
              ))}
            </tbody>
          </table>
          <nav aria-label="Paginação">
            <button type="button" disabled={page === 0} onClick={() => goTo(page - 1, q)}>Anterior</button>
            <span>
              Página {page + 1} de {query.data.totalPages} ({query.data.totalElements} no total)
            </span>
            <button type="button" disabled={page + 1 >= query.data.totalPages} onClick={() => goTo(page + 1, q)}>
              Próxima
            </button>
          </nav>
        </>
      )}
    </div>
  );
}
