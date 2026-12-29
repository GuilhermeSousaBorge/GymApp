"use client";

import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { usePathname, useRouter, useSearchParams } from "next/navigation";
import { useState, type ReactNode } from "react";

import type { PageResponse } from "@/lib/api/types";
import { Field } from "../ui/field";
import { Button } from "../ui/button";
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "../ui/table";
import Message from "../ui/message";

export type Column<T> = {
  header: string;
  className?: string;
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
  /** outros filtros da tela, lidos da URL. F10, passo 1: falta usar (na chave do cache e ao trocar de página) */
  filters?: Record<string, string | undefined>;
};

/**
 * Tabela para qualquer endpoint que devolve PageResponse.
 * A página e a busca ficam na URL (?page=&q=), então o link pode ser
 * compartilhado e o botão voltar do navegador funciona.
 */
export function PaginatedTable<T>({
  queryKey,
  fetchPage,
  columns,
  rowKey,
  searchLabel,
  filters
}: Props<T>) {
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
    queryKey: [queryKey, { page, q , ...filters}],
    queryFn: () => fetchPage({ page, q }),
    // mantém a página anterior na tela enquanto a próxima carrega (não pisca)
    placeholderData: keepPreviousData,
  });

  function goTo(nextPage: number, nextQ: string) {
    const params = new URLSearchParams(searchParams);
    params.delete("q");
    params.delete("page");
    if (nextQ) params.set("q", nextQ);
    if (nextPage > 0) params.set("page", String(nextPage));
    const text = params.toString();
    router.replace(text ? `${pathname}?${text}` : pathname);
  }

  return (
    <div className="flex flex-col gap-7">
      {searchLabel && (
        <form
          role="search"
          className="flex flex-wrap items-end gap-3"
          onSubmit={(event) => {
            event.preventDefault();
            goTo(0, draft.trim());
          }}
        >
          <div className="max-w-105 flex-1 basis-60">
            <Field
              label={searchLabel}
              type="search"
              value={draft}
              onChange={(e) => setDraft(e.target.value)}
            />
          </div>
          <Button type="submit" variant="outline">
            Buscar
          </Button>
        </form>
      )}

      {query.isPending && (
        <p className="text-muted-foreground">Carregando...</p>
      )}
      {query.isError && (
        <Message
          role="alert"
          variant="error"
        >
          {query.error.message}
        </Message>
      )}
      {query.data && query.data.content.length === 0 && (
        <Message variant="empty">
          Nada encontrado.
        </Message>
      )}

      {query.data && query.data.content.length > 0 && (
        <>
          <div className="overflow-hidden rounded-lg border">
            <Table>
              <TableHeader className="bg-muted">
                <TableRow>
                  {columns.map((column) => (
                    <TableHead
                      key={column.header}
                      scope="col"
                      className={column.className}
                    >
                      {column.header}
                    </TableHead>
                  ))}
                </TableRow>
              </TableHeader>
              <TableBody>
                {query.data.content.map((row) => (
                  <TableRow key={rowKey(row)}>
                    {columns.map((column) => (
                      <TableCell
                        key={column.header}
                        className={column.className}
                      >
                        {column.cell(row)}
                      </TableCell>
                    ))}
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </div>
          <nav
            aria-label="Paginação"
            className="flex items-center justify-between gap-2 sm:justify-end"
          >
            <Button
              type="button"
              variant="outline"
              disabled={page === 0}
              onClick={() => goTo(page - 1, q)}
            >
              Anterior
            </Button>
            <span className="text-sm text-muted-foreground sm:order-first sm:mr-auto">
              Página {page + 1} de {query.data.totalPages} (
              {query.data.totalElements} no total)
            </span>
            <Button
              type="button"
              variant="outline"
              disabled={page + 1 >= query.data.totalPages}
              onClick={() => goTo(page + 1, q)}
            >
              Próxima
            </Button>
          </nav>
        </>
      )}
    </div>
  );
}
