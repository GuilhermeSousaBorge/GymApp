import { describe, expect, it } from "vitest";

import { nextCharge } from "./next-charge";
import { cancelled, overdue, paid, pending } from "./test-data";

/** F11, passo 2: qual mensalidade o aluno precisa pagar primeiro. Função pura, sem React. */

describe("nextCharge", () => {
  it("é a em aberto que vence primeiro, em qualquer ordem da lista", () => {
    const march = { ...pending, id: "c9", dueDate: "2027-03-31" };

    expect(nextCharge([march, pending])).toEqual(pending);
    expect(nextCharge([pending, march])).toEqual(pending);
  });

  it("a atrasada também está em aberto", () => {
    expect(nextCharge([pending, overdue])).toEqual(overdue);
  });

  it("paga e cancelada não contam", () => {
    const older = { ...paid, dueDate: "2026-01-01" };

    expect(nextCharge([cancelled, older, pending])).toEqual(pending);
    expect(nextCharge([paid, cancelled])).toBeUndefined();
    expect(nextCharge([])).toBeUndefined();
  });

  it("não muda a lista que recebeu", () => {
    const list = [pending, overdue];

    nextCharge(list);

    expect(list).toEqual([pending, overdue]);
  });
});
