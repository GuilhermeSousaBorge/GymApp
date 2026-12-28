import { cleanup, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
 
import { fakeApi, json, problem, renderWithQuery } from "@/test/fake-api";
import { NewStudentForm } from "./new-student-form";
import { StudentDetail } from "./student-detail";
 
/** F6: cadastro e detalhe do aluno. */
 
const navigation = vi.hoisted(() => {
  const push = vi.fn();
  return { push, router: { push, replace: () => {} } };
});
 
vi.mock("next/navigation", () => ({
  useRouter: () => navigation.router,
  useParams: () => ({ id: "s1" }),
}));
 
const student = {
  id: "s1",
  userId: "u1",
  instructorId: null,
  name: "Ana Souza",
  email: "ana@gymapp.com",
  cpf: "529.982.247-25",
  birthDate: "2000-05-10",
  phone: "11999990000",
  healthNotes: null,
  status: "ACTIVE",
};
 
const me = (role: string) => json(200, { id: "me", name: "Logado", email: "l@gymapp.com", role });
 
const instructors = () =>
  json(200, {
    content: [{ id: "i1", name: "Carlos", email: "c@gymapp.com", role: "INSTRUCTOR" }],
    page: 0,
    size: 100,
    totalElements: 1,
    totalPages: 1,
  });
 
// a ficha também busca as matrículas e os planos (F9)
const emptyPage = () => json(200, { content: [], page: 0, size: 100, totalElements: 0, totalPages: 0 });
const memberships = emptyPage;
const plans = emptyPage;

beforeEach(() => navigation.push.mockReset());
 
afterEach(() => {
  cleanup();
  vi.unstubAllGlobals();
});
 
async function fillNewStudent() {
  await userEvent.type(screen.getByLabelText("E-mail"), "ana@gymapp.com");
  await userEvent.type(screen.getByLabelText("CPF"), "52998224725");
  await userEvent.type(screen.getByLabelText("Nome"), "Ana Souza");
  await userEvent.click(screen.getByRole("button", { name: "Cadastrar aluno" }));
}
 
describe("NewStudentForm", () => {
  it("cadastra sem mandar campos vazios e abre o aluno", async () => {
    const calls = fakeApi(() => json(201, student));
    renderWithQuery(<NewStudentForm />);
 
    await fillNewStudent();
 
    await waitFor(() => expect(navigation.push).toHaveBeenCalledWith("/alunos/s1"));
    expect(calls[0].body).toEqual({ name: "Ana Souza", email: "ana@gymapp.com", cpf: "529.982.247-25" });
  });
 
  it("CPF repetido aparece no campo CPF", async () => {
    fakeApi(() => problem(409, "CPF_ALREADY_IN_USE", "O cpf já está em uso"));
    renderWithQuery(<NewStudentForm />);
 
    await fillNewStudent();
 
    expect(await screen.findByText("O cpf já está em uso")).toHaveAttribute("data-field-error", "cpf");
    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
  });
});
 
describe("StudentDetail", () => {
  it("ADMIN edita, e apagar o telefone o tira do PUT", async () => {
    const calls = fakeApi((url) => {
      if (url === "/api/me") return me("ADMIN");
      if (url.startsWith("/api/instructors")) return instructors();
      if (url.includes("/memberships")) return memberships();
      if (url.startsWith("/api/plans")) return plans();
      return json(200, student);
    });
    renderWithQuery(<StudentDetail />);
 
    await userEvent.clear(await screen.findByLabelText("Telefone"));
    await userEvent.click(screen.getByRole("button", { name: "Salvar" }));
 
    expect(await screen.findByRole("status")).toHaveTextContent("Dados salvos");
    expect(calls.find((c) => c.method === "PUT")).toEqual({
      url: "/api/students/s1",
      method: "PUT",
      body: { name: "Ana Souza", birthDate: "2000-05-10" },
    });
  });
 
  it("ADMIN escolhe o instrutor", async () => {
    const calls = fakeApi((url) => {
      if (url === "/api/me") return me("ADMIN");
      if (url.startsWith("/api/instructors")) return instructors();
      if (url.includes("/memberships")) return memberships();
      if (url.startsWith("/api/plans")) return plans();
      return json(200, student);
    });
    renderWithQuery(<StudentDetail />);
 
    await userEvent.selectOptions(await screen.findByLabelText("Instrutor responsável"), "Carlos");
 
    await waitFor(() =>
      expect(calls.find((c) => c.method === "PUT")).toEqual({
        url: "/api/students/s1/instructor",
        method: "PUT",
        body: { instructorId: "i1" },
      }),
    );
  });
 
  it("ADMIN desativa depois de confirmar no diálogo", async () => {
    const calls = fakeApi((url, method) => {
      if (url === "/api/me") return me("ADMIN");
      if (url.startsWith("/api/instructors")) return instructors();
      if (url.includes("/memberships")) return memberships();
      if (url.startsWith("/api/plans")) return plans();
      return method === "POST" ? new Response(null, { status: 204 }) : json(200, student);
    });
    renderWithQuery(<StudentDetail />);
 
    await userEvent.click(await screen.findByRole("button", { name: "Desativar aluno" }));
    expect(calls.some((c) => c.method === "POST")).toBe(false);
    const dialog = await screen.findByRole("alertdialog", { name: "Desativar Ana Souza?" });
    await userEvent.click(within(dialog).getByRole("button", { name: "Desativar" }));
 
    expect(await screen.findByText("Aluno desativado.")).toHaveAttribute("role", "status");
    expect(calls.some((c) => c.url === "/api/students/s1/deactivate" && c.method === "POST")).toBe(true);
  });
 
  it("ADMIN reativa um aluno inativo, e o botão volta a ser Desativar aluno (F8)", async () => {
    let status = "INACTIVE";
    const calls = fakeApi((url, method) => {
      if (url === "/api/me") return me("ADMIN");
      if (url.startsWith("/api/instructors")) return instructors();
      if (url.includes("/memberships")) return memberships();
      if (url.startsWith("/api/plans")) return plans();
      if (method !== "POST") return json(200, { ...student, status });
      status = "ACTIVE";
      return new Response(null, { status: 204 });
    });
    renderWithQuery(<StudentDetail />);

    expect(await screen.findByText("Inativo")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Desativar aluno" })).not.toBeInTheDocument();
    await userEvent.click(await screen.findByRole("button", { name: "Reativar aluno" }));

    expect(await screen.findByRole("button", { name: "Desativar aluno" })).toBeInTheDocument();
    // a mensagem conta o que foi feito, mesmo depois de o status mudar
    expect(screen.getByRole("status")).toHaveTextContent("Aluno reativado.");
    expect(screen.getByText("Ativo")).toBeInTheDocument();
    expect(calls.some((c) => c.url === "/api/students/s1/reactivate" && c.method === "POST")).toBe(true);
  });

  it("aluno pendente (sem senha ainda) pode ser desativado, e não tem Reativar", async () => {
    const calls = fakeApi((url, method) => {
      if (url === "/api/me") return me("ADMIN");
      if (url.startsWith("/api/instructors")) return instructors();
      if (url.includes("/memberships")) return memberships();
      if (url.startsWith("/api/plans")) return plans();
      return method === "POST" ? new Response(null, { status: 204 }) : json(200, { ...student, status: "PENDING" });
    });
    renderWithQuery(<StudentDetail />);

    await userEvent.click(await screen.findByRole("button", { name: "Desativar aluno" }));
    expect(screen.queryByRole("button", { name: "Reativar aluno" })).not.toBeInTheDocument();
    const dialog = await screen.findByRole("alertdialog", { name: "Desativar Ana Souza?" });
    await userEvent.click(within(dialog).getByRole("button", { name: "Desativar" }));

    expect(await screen.findByText("Aluno desativado.")).toBeInTheDocument();
    expect(calls.filter((c) => c.method === "POST").map((c) => c.url)).toEqual(["/api/students/s1/deactivate"]);
  });

  it("desativar o aluno também atualiza a matrícula na tela (F9)", async () => {
    let status = "ACTIVE";
    const membership = {
      id: "m1", studentId: "s1", planId: "p1", planName: "Trimestral", priceCents: 27000,
      periodMonths: 3, startsOn: "2026-12-01",
    };
    fakeApi((url, method) => {
      if (url === "/api/me") return me("ADMIN");
      if (url.startsWith("/api/instructors")) return instructors();
      if (url.startsWith("/api/plans")) return plans();
      if (method === "POST") {
        status = "INACTIVE";
        return new Response(null, { status: 204 });
      }
      if (!url.includes("/memberships")) return json(200, { ...student, status });
      const current =
        status === "ACTIVE"
          ? { ...membership, status: "ACTIVE", endsOn: null }
          : { ...membership, status: "CANCELLED", endsOn: "2026-12-27" };
      return json(200, { content: [current], page: 0, size: 100, totalElements: 1, totalPages: 1 });
    });
    renderWithQuery(<StudentDetail />);

    expect(await screen.findByRole("button", { name: "Cancelar matrícula" })).toBeInTheDocument();
    await userEvent.click(screen.getByRole("button", { name: "Desativar aluno" }));
    const dialog = await screen.findByRole("alertdialog", { name: "Desativar Ana Souza?" });
    expect(dialog).toHaveTextContent("A matrícula ativa é cancelada.");
    await userEvent.click(within(dialog).getByRole("button", { name: "Desativar" }));

    expect(await screen.findByText("Reative o aluno para matricular.")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Cancelar matrícula" })).not.toBeInTheDocument();
  });

  it("INSTRUCTOR só lê: sem formulário e sem desativar", async () => {
    fakeApi((url) => (url === "/api/me" ? me("INSTRUCTOR") : json(200, student)));
    renderWithQuery(<StudentDetail />);
 
    expect(await screen.findByText("10/05/2000")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Salvar" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Desativar aluno" })).not.toBeInTheDocument();
  });
 
  it("aluno que não existe (ou não é seu) mostra o erro", async () => {
    fakeApi((url) => (url === "/api/me" ? me("INSTRUCTOR") : problem(404, "STUDENT_NOT_FOUND", "Estudante não encontrado")));
    renderWithQuery(<StudentDetail />);
 
    expect(await screen.findByRole("alert")).toHaveTextContent("Estudante não encontrado");
  });
});
 