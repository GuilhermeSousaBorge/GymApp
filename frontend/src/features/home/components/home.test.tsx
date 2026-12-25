import { cleanup, screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
 
import { fakeApi, json, problem, renderWithQuery } from "@/test/fake-api";
import { Home } from "./home";
 
/**
 * Página de início, uma por papel.
 *
 * - ADMIN: total de alunos, total de instrutores e atalhos de cadastro
 * - INSTRUCTOR: só o total dos alunos dele; não chama /api/instructors (daria 403)
 * - STUDENT: só um aviso; não chama nenhuma lista
 * - o total vem do totalElements, pedindo 1 item por página
 */
 
const me = (role: string) => json(200, { id: "me", name: "Logado", email: "l@gymapp.com", role });
 
const total = (totalElements: number) =>
  json(200, { content: [], page: 0, size: 1, totalElements, totalPages: totalElements });
 
afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});
 
describe("Home", () => {
  it("ADMIN vê os totais e os atalhos", async () => {
    const calls = fakeApi((url) => {
      if (url === "/api/me") return me("ADMIN");
      return url.startsWith("/api/instructors") ? total(5) : total(48);
    });
    renderWithQuery(<Home />);
 
    expect(await screen.findByText("48")).toBeInTheDocument();
    expect(await screen.findByText("5")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Alunos cadastrados" })).toHaveAttribute("href", "/alunos");
    expect(screen.getByRole("link", { name: "Instrutores cadastrados" })).toHaveAttribute("href", "/instrutores");
    expect(screen.getByRole("link", { name: "Novo aluno" })).toHaveAttribute("href", "/alunos/novo");
    expect(screen.getByRole("link", { name: "Novo instrutor" })).toHaveAttribute("href", "/instrutores/novo");
    expect(calls.map((c) => c.url)).toContain("/api/students?page=0&size=1");
  });
 
  it("zero aparece como 0, e não como carregando", async () => {
    fakeApi((url) => (url === "/api/me" ? me("INSTRUCTOR") : total(0)));
    renderWithQuery(<Home />);
 
    expect(await screen.findByText("0")).toBeInTheDocument();
  });
 
  it("INSTRUCTOR vê só os alunos dele, sem pedir a lista de instrutores", async () => {
    const calls = fakeApi((url) => (url === "/api/me" ? me("INSTRUCTOR") : total(7)));
    renderWithQuery(<Home />);
 
    expect(await screen.findByText("7")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Seus alunos" })).toHaveAttribute("href", "/alunos");
    expect(screen.queryByRole("link", { name: "Novo aluno" })).not.toBeInTheDocument();
    expect(calls.some((c) => c.url.startsWith("/api/instructors"))).toBe(false);
  });
 
  it("STUDENT vê só o aviso e não chama nenhuma lista", async () => {
    const calls = fakeApi(() => me("STUDENT"));
    renderWithQuery(<Home />);
 
    expect(await screen.findByText(/vão aparecer aqui/)).toBeInTheDocument();
    expect(calls.map((c) => c.url)).toEqual(["/api/me"]);
  });
 
  it("se um total falhar, mostra o erro e o resto da página continua", async () => {
    fakeApi((url) => {
      if (url === "/api/me") return me("ADMIN");
      return url.startsWith("/api/instructors") ? problem(500, "ERROR", "Algo deu errado") : total(48);
    });
    renderWithQuery(<Home />);
 
    expect(await screen.findByRole("alert")).toHaveTextContent("Algo deu errado");
    expect(await screen.findByText("48")).toBeInTheDocument();
  });
});
 