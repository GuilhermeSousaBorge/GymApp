import { afterEach, describe, expect, it, vi } from "vitest";

import { addMonths, currentMonth, formatDate, formatMonth } from "./date";

afterEach(() => {
  vi.useRealTimers();
});

describe("datas", () => {
  it("mostra dia e mês em português", () => {
    expect(formatDate("2027-01-10")).toBe("10/01/2027");
    expect(formatMonth("2027-03")).toBe("março de 2027");
  });

  it("anda pelos meses, virando o ano", () => {
    expect(addMonths("2027-01", -1)).toBe("2026-12");
    expect(addMonths("2026-12", 1)).toBe("2027-01");
    expect(addMonths("2027-05", -12)).toBe("2026-05");
  });

  it("o mês de hoje", () => {
    vi.useFakeTimers();
    vi.setSystemTime(new Date(2027, 0, 31, 22));
    expect(currentMonth()).toBe("2027-01");
  });
});
