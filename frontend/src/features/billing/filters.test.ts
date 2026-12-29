import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

import { monthOptions, readFilters } from "./filters";

beforeEach(() => {
  vi.useFakeTimers();
  vi.setSystemTime(new Date(2027, 0, 9));
});

afterEach(() => {
  vi.useRealTimers();
});

const read = (query: string) => readFilters(new URLSearchParams(query));

describe("readFilters", () => {
  it("sem nada na URL, é o mês de hoje e qualquer status", () => {
    expect(read("")).toEqual({ month: "2027-01", status: undefined });
  });

  it("lê o que está na URL", () => {
    expect(read("month=2026-11&status=OVERDUE")).toEqual({ month: "2026-11", status: "OVERDUE" });
    expect(read("month=todos").month).toBe("todos");
  });

  it("ignora lixo", () => {
    expect(read("month=2027-13&status=toString")).toEqual({ month: "2027-01", status: undefined });
  });
});

describe("monthOptions", () => {
  it("vai do mês que vem até um ano atrás", () => {
    const months = monthOptions("2027-01");
    expect(months[0]).toBe("2027-02");
    expect(months.at(-1)).toBe("2026-01");
  });

  it("inclui o escolhido que está fora da faixa", () => {
    expect(monthOptions("2025-06")).toContain("2025-06");
  });
});
