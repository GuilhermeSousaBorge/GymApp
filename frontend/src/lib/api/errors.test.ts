import { describe, expect, it } from "vitest";

import { ApiError } from "./errors";

/**
 * ApiError: transforma a resposta de erro do backend (ProblemDetail, ADR 005)
 * num erro tipado que as telas conseguem usar.
 */
describe("ApiError.from", () => {
  it("lê status, code, mensagem e erros por campo do ProblemDetail", async () => {
    const response = problem(400, {
      title: "Bad Request",
      detail: "Dados inválidos",
      code: "VALIDATION_ERROR",
      errors: [{ field: "email", message: "não pode estar em branco" }],
    });

    const error = await ApiError.from(response);

    expect(error).toBeInstanceOf(ApiError);
    expect(error).toBeInstanceOf(Error);
    expect(error.status).toBe(400);
    expect(error.code).toBe("VALIDATION_ERROR");
    expect(error.message).toBe("Dados inválidos");
    expect(error.errors).toEqual([{ field: "email", message: "não pode estar em branco" }]);
  });

  it("sem errors no corpo, a lista vem vazia", async () => {
    const error = await ApiError.from(
      problem(401, { detail: "Credenciais inválidas", code: "INVALID_CREDENTIALS" }),
    );

    expect(error.errors).toEqual([]);
  });

  it("sem detail, usa o title como mensagem", async () => {
    const error = await ApiError.from(problem(404, { title: "Not Found", code: "USER_NOT_FOUND" }));

    expect(error.message).toBe("Not Found");
  });

  it("corpo que não é JSON vira code UNKNOWN, mantendo o status", async () => {
    // ex.: 502 do proxy com HTML, ou 403 padrão do Spring sem corpo
    const response = new Response("<html>Bad Gateway</html>", {
      status: 502,
      headers: { "Content-Type": "text/html" },
    });

    const error = await ApiError.from(response);

    expect(error.status).toBe(502);
    expect(error.code).toBe("UNKNOWN");
    expect(error.message).not.toBe("");
    expect(error.errors).toEqual([]);
  });
});

function problem(status: number, body: Record<string, unknown>): Response {
  return new Response(JSON.stringify({ status, ...body }), {
    status,
    headers: { "Content-Type": "application/problem+json" },
  });
}
