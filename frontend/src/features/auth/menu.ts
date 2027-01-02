import type { Role } from "./types";

export type MenuItem = {
    label: string;
    href: string;
}

export const menuFor = (role: Role): MenuItem[] => {

    switch (role) {
        case "ADMIN":
            return [
                { label: "Início", href: "/" },
                { label: "Alunos", href: "/alunos" },
                { label: "Exercícios", href: "/exercicios" },
                { label: "Planos", href: "/planos"},
                { label: "Financeiro", href: "/financeiro" },
                { label: "Instrutores", href: "/instrutores" },
                { label: "Usuários", href: "/usuarios" }
            ];
        case "INSTRUCTOR":
            return [
                { label: "Início", href: "/" },
                { label: "Alunos", href: "/alunos" },
                { label: "Exercícios", href: "/exercicios" },
            ];
        case "STUDENT":
            return [
                { label: "Início", href: "/" },
                { label: "Minha matrícula", href: "/minha-matricula" },
            ];
    }
}