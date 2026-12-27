import { cleanup, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, describe, expect, it, vi } from "vitest";
 
import { fakeApi, json, problem, renderWithQuery } from "@/test/fake-api";
import { InstructorsList } from "./instructors-list";
import { NewInstructorForm } from "./new-instructor-form";
 
/** F6: instrutores. */
 
vi.mock("next/navigation", () => ({
  useRouter: () => ({ push: () => {}, replace: () => {} }),
  usePathname: () => "/instrutores",
  useSearchParams: () => new URLSearchParams(),
}));
 
const list = (status = "ACTIVE") =>
  json(200, {
    content: [{ id: "i1", name: "Carlos", email: "c@gymapp.com", role: "INSTRUCTOR", status }],
    page: 0,
    size: 20,
    totalElements: 1,
    totalPages: 1,
  });
 
afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
  vi.restoreAllMocks();
});
 
describe("InstructorsList", () => {
  it("desativa depois de confirmar", async () => {
    const calls = fakeApi((_url, method) => (method === "POST" ? new Response(null, { status: 204 }) : list()));
    renderWithQuery(<InstructorsList />);
 
    await userEvent.click(await screen.findByRole("button", { name: "Desativar" }));
    const dialog = await screen.findByRole("alertdialog", { name: "Desativar Carlos?" });
    await userEvent.click(within(dialog).getByRole("button", { name: "Desativar" }));
 
    expect(await screen.findByRole("status")).toHaveTextContent("Carlos foi desativado");
    expect(calls.some((c) => c.url === "/api/instructors/i1/deactivate" && c.method === "POST")).toBe(true);
  });
 
  it("cancelar a confirmação não chama a API", async () => {
    const calls = fakeApi(() => list());
    renderWithQuery(<InstructorsList />);
 
    await userEvent.click(await screen.findByRole("button", { name: "Desativar" }));
    await userEvent.click(await screen.findByRole("button", { name: "Cancelar" }));
 
    await waitFor(() => expect(screen.queryByRole("alertdialog")).not.toBeInTheDocument());
 
    expect(calls.every((c) => c.method === "GET")).toBe(true);
  });
});
 
describe("InstructorsList: status e reativar (F8)", () => {
  it.each([
    ["ACTIVE", "Ativo"],
    ["PENDING", "Pendente"],
    ["INACTIVE", "Inativo"],
  ])("status %s aparece como %s", async (status, label) => {
    fakeApi(() => list(status));
    renderWithQuery(<InstructorsList />);

    expect(await screen.findByText(label)).toBeInTheDocument();
  });

  it("desativar quem está pendente chama deactivate, e não reactivate", async () => {
    const calls = fakeApi((_url, method) => (method === "POST" ? new Response(null, { status: 204 }) : list("PENDING")));
    renderWithQuery(<InstructorsList />);

    await userEvent.click(await screen.findByRole("button", { name: "Desativar" }));
    const dialog = await screen.findByRole("alertdialog", { name: "Desativar Carlos?" });
    await userEvent.click(within(dialog).getByRole("button", { name: "Desativar" }));

    expect(await screen.findByRole("status")).toHaveTextContent("Carlos foi desativado");
    expect(calls.filter((c) => c.method === "POST").map((c) => c.url)).toEqual(["/api/instructors/i1/deactivate"]);
  });

  it("quem está inativo tem Reativar, sem pedir confirmação, e a lista é recarregada", async () => {
    let status = "INACTIVE";
    const calls = fakeApi((_url, method) => {
      if (method !== "POST") return list(status);
      status = "ACTIVE";
      return new Response(null, { status: 204 });
    });
    renderWithQuery(<InstructorsList />);

    await userEvent.click(await screen.findByRole("button", { name: "Reativar" }));

    expect(await screen.findByText("Ativo")).toBeInTheDocument();
    expect(await screen.findByRole("status")).toHaveTextContent("Carlos foi reativado");
    expect(screen.queryByRole("button", { name: "Reativar" })).not.toBeInTheDocument();
    expect(calls.some((c) => c.url === "/api/instructors/i1/reactivate" && c.method === "POST")).toBe(true);
  });
});

describe("NewInstructorForm", () => {
  it("e-mail repetido aparece no campo", async () => {
    fakeApi(() => problem(409, "EMAIL_ALREADY_IN_USE", "Esse email ja esta em uso"));
    renderWithQuery(<NewInstructorForm />);
 
    await userEvent.type(screen.getByLabelText("Nome"), "Carlos");
    await userEvent.type(screen.getByLabelText("E-mail"), "c@gymapp.com");
    await userEvent.click(screen.getByRole("button", { name: "Cadastrar instrutor" }));
 
    expect(await screen.findByText("Esse email ja esta em uso")).toHaveAttribute("data-field-error", "email");
  });
});
 