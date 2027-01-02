import { cleanup, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

import { fakeApi, json, problem, renderWithQuery } from "@/test/fake-api";
import { ExerciseDetail } from "./exercise-detail";
import { NewExerciseForm } from "./new-exercise-form";

const navigation = vi.hoisted(() => {
  const push = vi.fn();
  return { push, router: { push, replace: () => {} } };
});

vi.mock("next/navigation", () => ({
  useRouter: () => navigation.router,
  useParams: () => ({ id: "e1" }),
}));

const exercise = {
  id: "e1", name: "Supino Reto", muscleGroup: "CHEST", equipment: "Barra",
  instructions: null, videoUrl: null, active: true,
};

const fieldError = (name: string) => document.querySelector(`[data-field-error=${name}]`);

beforeEach(() => navigation.push.mockReset());

afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});

describe("NewExerciseForm", () => {
  it("cadastra e volta para a lista", async () => {
    const calls = fakeApi(() => json(201, exercise));
    renderWithQuery(<NewExerciseForm />);

    await userEvent.type(screen.getByLabelText("Nome"), "Supino Reto");
    await userEvent.selectOptions(screen.getByLabelText("Grupo muscular"), "Peitoral");
    await userEvent.type(screen.getByLabelText("Link do vídeo (opcional)"), "https://youtu.be/abc");
    await userEvent.click(screen.getByRole("button", { name: "Cadastrar exercício" }));

    await waitFor(() => expect(navigation.push).toHaveBeenCalledWith("/exercicios"));
    expect(calls[0]).toEqual({
      url: "/api/exercises",
      method: "POST",
      body: { name: "Supino Reto", muscleGroup: "CHEST", equipment: "", instructions: "", videoUrl: "https://youtu.be/abc" },
    });
  });

  it("nome vazio, grupo sem escolha e link sem https não chegam na API", async () => {
    const calls = fakeApi(() => json(201, exercise));
    renderWithQuery(<NewExerciseForm />);

    await userEvent.type(screen.getByLabelText("Link do vídeo (opcional)"), "youtube.com/abc");
    await userEvent.click(screen.getByRole("button", { name: "Cadastrar exercício" }));

    await waitFor(() => expect(fieldError("name")).toHaveTextContent("Informe o nome"));
    expect(fieldError("muscleGroup")).toHaveTextContent("Escolha o grupo muscular");
    expect(fieldError("videoUrl")).toHaveTextContent("O link precisa começar com https://");
    expect(calls).toHaveLength(0);
  });

  it("nome repetido aparece no campo do nome", async () => {
    fakeApi(() => problem(409, "EXERCISE_ALREADY_EXISTS", "Já existe um exercício com esse nome"));
    renderWithQuery(<NewExerciseForm />);

    await userEvent.type(screen.getByLabelText("Nome"), "Supino Reto");
    await userEvent.selectOptions(screen.getByLabelText("Grupo muscular"), "Peitoral");
    await userEvent.click(screen.getByRole("button", { name: "Cadastrar exercício" }));

    await waitFor(() => expect(fieldError("name")).toHaveTextContent("Já existe um exercício com esse nome"));
    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
  });
});

describe("ExerciseDetail", () => {
  it("abre com os dados e salva a edição", async () => {
    const calls = fakeApi((_url, method) => json(200, method === "PUT" ? { ...exercise, equipment: "Halteres" } : exercise));
    renderWithQuery(<ExerciseDetail />);

    const equipment = await screen.findByLabelText("Equipamento (opcional)");
    expect(equipment).toHaveValue("Barra");
    expect(screen.getByLabelText("Grupo muscular")).toHaveDisplayValue("Peitoral");

    await userEvent.clear(equipment);
    await userEvent.type(equipment, "Halteres");
    await userEvent.click(screen.getByRole("button", { name: "Salvar" }));

    expect(await screen.findByRole("status")).toHaveTextContent("Dados salvos");
    expect(calls.find((c) => c.method === "PUT")).toMatchObject({
      url: "/api/exercises/e1",
      body: { name: "Supino Reto", muscleGroup: "CHEST", equipment: "Halteres" },
    });
  });

  it("desativa depois de confirmar, e ativa direto", async () => {
    let active = true;
    const calls = fakeApi((url, method) => {
      if (method !== "POST") return json(200, { ...exercise, active });
      active = url.endsWith("/activate");
      return new Response(null, { status: 204 });
    });
    renderWithQuery(<ExerciseDetail />);

    await userEvent.click(await screen.findByRole("button", { name: "Desativar exercício" }));
    expect(calls.some((c) => c.method === "POST")).toBe(false);
    const dialog = await screen.findByRole("alertdialog", { name: "Desativar Supino Reto?" });
    await userEvent.click(within(dialog).getByRole("button", { name: "Desativar" }));

    await userEvent.click(await screen.findByRole("button", { name: "Ativar exercício" }));
    expect(await screen.findByRole("button", { name: "Desativar exercício" })).toBeInTheDocument();
  });

  it("exercício que não existe mostra o erro", async () => {
    fakeApi(() => problem(404, "EXERCISE_NOT_FOUND", "Exercício não encontrado"));
    renderWithQuery(<ExerciseDetail />);

    expect(await screen.findByRole("alert")).toHaveTextContent("Exercício não encontrado");
  });
});
