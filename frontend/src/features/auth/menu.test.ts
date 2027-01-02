import { describe, expect, it } from "vitest";

import { menuFor } from "./menu";

/**
 * Menu da área logada, por papel (função pura, sem React).
 *
 * - ADMIN vê tudo: Início, Alunos, Exercícios, Planos, Financeiro, Instrutores, Usuários
 * - INSTRUCTOR vê Início, Alunos e Exercícios
 * - STUDENT vê Início e Minha matrícula
 *
 * Importante: esconder o link é só conforto visual. Quem protege os dados de
 * verdade é o backend (autorização no B10).
 */

describe("menuFor", () => {
  it("ADMIN vê Início, Alunos, Exercícios, Planos, Financeiro, Instrutores e Usuários, nessa ordem", () => {
    expect(menuFor("ADMIN")).toEqual([
      { href: "/", label: "Início" },
      { href: "/alunos", label: "Alunos" },
      { href: "/exercicios", label: "Exercícios" },
      { href: "/planos", label: "Planos" },
      { href: "/financeiro", label: "Financeiro" },
      { href: "/instrutores", label: "Instrutores" },
      { href: "/usuarios", label: "Usuários" },
    ]);
  });

  it("INSTRUCTOR vê Início, Alunos e Exercícios", () => {
    expect(menuFor("INSTRUCTOR")).toEqual([
      { href: "/", label: "Início" },
      { href: "/alunos", label: "Alunos" },
      { href: "/exercicios", label: "Exercícios" },
    ]);
  });

  it("STUDENT vê Início e Minha matrícula", () => {
    expect(menuFor("STUDENT")).toEqual([
      { href: "/", label: "Início" },
      { href: "/minha-matricula", label: "Minha matrícula" },
    ]);
  });

  it("devolve uma lista nova a cada chamada (quem usa pode mexer sem estragar a dos outros)", () => {
    const first = menuFor("ADMIN");
    first.pop();
    expect(menuFor("ADMIN")).toHaveLength(7);
  });
});
