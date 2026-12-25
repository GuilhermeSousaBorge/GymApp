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
 
const list = () =>
  json(200, {
    content: [{ id: "i1", name: "Carlos", email: "c@gymapp.com", role: "INSTRUCTOR" }],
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
 