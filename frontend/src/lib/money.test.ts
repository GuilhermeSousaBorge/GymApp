import { describe, expect, it } from "vitest";

import { formatMoney, moneyInput, parseMoney } from "./money";

/**
 * Dinheiro no front (F8). A API só fala em centavos (inteiro); texto é coisa da tela.
 *
 * - formatMoney(27000)    → "R$ 270,00"   para mostrar
 * - moneyInput(27000)     → "270,00"      para preencher o campo ao editar
 * - parseMoney("270,00")  → 27000         o que a pessoa digitou; null se não der para entender
 */

// o Intl separa o R$ do número com um espaço especial (U+00A0); aqui vira espaço comum
const plain = (text: string) => text.replace(/\u00a0/g, " ");

describe("formatMoney", () => {
  it("mostra em reais", () => {
    expect(plain(formatMoney(27000))).toBe("R$ 270,00");
    expect(plain(formatMoney(9990))).toBe("R$ 99,90");
    expect(plain(formatMoney(123456))).toBe("R$ 1.234,56");
    expect(plain(formatMoney(0))).toBe("R$ 0,00");
  });
});

describe("moneyInput", () => {
  it("monta o texto do campo, sem R$", () => {
    expect(moneyInput(27000)).toBe("270,00");
    expect(moneyInput(5)).toBe("0,05");
  });

  it("o texto do campo volta para o mesmo valor", () => {
    for (const cents of [1, 99, 1990, 27000, 123456, 100000000]) {
      expect(parseMoney(moneyInput(cents))).toBe(cents);
    }
  });
});

describe("parseMoney", () => {
  it.each([
    ["270,00", 27000],
    ["270", 27000],
    ["270,5", 27050],
    ["99,90", 9990],
    ["0,05", 5],
    ["1.234,56", 123456],
    ["1234,56", 123456],
    ["R$ 270,00", 27000],
    ["  270,00  ", 27000],
  ])("entende %j", (text, cents) => {
    expect(parseMoney(text)).toBe(cents);
  });

  it("não perde centavo na conta (19,99 * 100 em decimal dá 1998.9999999999998)", () => {
    expect(parseMoney("19,99")).toBe(1999);
    expect(parseMoney("1,15")).toBe(115);
  });

  // "270.50" é recusado de propósito: ponto aqui é milhar, e adivinhar erraria o preço
  it.each(["", "   ", "abc", "-10", "270.50", "270,000", "1,2,3", "12.34,00", ","])("recusa %j", (text) => {
    expect(parseMoney(text)).toBeNull();
  });
});
