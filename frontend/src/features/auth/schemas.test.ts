import { describe, expect, it } from "vitest";

import { loginSchema } from "./schemas";

/** Validação do formulário de login no navegador, antes de chamar a API. */
describe("loginSchema", () => {
  it("aceita e-mail e senha preenchidos", () => {
    const result = loginSchema.safeParse({ email: "ana@gymapp.com", password: "senha-forte-123" });

    expect(result.success).toBe(true);
  });

  it("tira espaços do e-mail", () => {
    const result = loginSchema.parse({ email: "  ana@gymapp.com ", password: "x" });

    expect(result.email).toBe("ana@gymapp.com");
  });

  it("e-mail inválido dá erro no campo email", () => {
    const result = loginSchema.safeParse({ email: "ana", password: "x" });

    expect(result.success).toBe(false);
    expect(result.error!.issues.map((issue) => issue.path[0])).toEqual(["email"]);
  });

  it("senha vazia dá erro no campo password", () => {
    const result = loginSchema.safeParse({ email: "ana@gymapp.com", password: "" });

    expect(result.success).toBe(false);
    expect(result.error!.issues.map((issue) => issue.path[0])).toEqual(["password"]);
  });
});
