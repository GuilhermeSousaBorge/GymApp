import { cleanup, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

import { ExerciseFilters } from "./exercise-filters";

const navigation = vi.hoisted(() => ({ replace: vi.fn(), search: new URLSearchParams() }));

vi.mock("next/navigation", () => ({
  useRouter: () => ({ replace: navigation.replace }),
  usePathname: () => "/exercicios",
  useSearchParams: () => navigation.search,
}));

const lastUrl = () =>
  Object.fromEntries(new URL(navigation.replace.mock.lastCall?.[0], "http://localhost").searchParams);

beforeEach(() => {
  navigation.replace.mockReset();
  navigation.search = new URLSearchParams();
});

afterEach(cleanup);

describe("ExerciseFilters", () => {
  it("sem filtro, mostra Todos nos dois campos", () => {
    render(<ExerciseFilters />);

    expect(screen.getByLabelText("Grupo muscular")).toHaveDisplayValue("Todos");
    expect(screen.getByLabelText("Status")).toHaveDisplayValue("Todos");
  });

  it("mostra o que está escolhido, inclusive Inativos", () => {
    render(<ExerciseFilters muscleGroup="CHEST" active={false} />);

    expect(screen.getByLabelText("Grupo muscular")).toHaveDisplayValue("Peitoral");
    expect(screen.getByLabelText("Status")).toHaveDisplayValue("Inativos");
  });

  it("mudar um filtro volta para a primeira página e mantém a busca e o outro filtro", async () => {
    navigation.search = new URLSearchParams("q=supino&active=true&page=2");
    render(<ExerciseFilters active />);

    await userEvent.selectOptions(screen.getByLabelText("Grupo muscular"), "Tríceps");

    expect(lastUrl()).toEqual({ q: "supino", active: "true", muscleGroup: "TRICEPS" });
  });

  it("escolher o status põe active na URL", async () => {
    render(<ExerciseFilters />);

    await userEvent.selectOptions(screen.getByLabelText("Status"), "Inativos");

    expect(lastUrl()).toEqual({ active: "false" });
  });

  it("voltar para Todos tira o filtro da URL", async () => {
    navigation.search = new URLSearchParams("muscleGroup=CHEST&active=true");
    render(<ExerciseFilters muscleGroup="CHEST" active />);

    await userEvent.selectOptions(screen.getByLabelText("Grupo muscular"), "Todos");

    expect(lastUrl()).toEqual({ active: "true" });
  });

  it("quando os filtros saem da URL, os campos voltam para Todos", () => {
    const { rerender } = render(<ExerciseFilters muscleGroup="CHEST" active />);

    rerender(<ExerciseFilters />);

    expect(screen.getByLabelText("Grupo muscular")).toHaveDisplayValue("Todos");
    expect(screen.getByLabelText("Status")).toHaveDisplayValue("Todos");
  });
});
