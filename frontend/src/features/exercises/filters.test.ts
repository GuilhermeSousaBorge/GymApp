import { describe, expect, it } from "vitest";

import { readFilters } from "./filters";

const read = (query: string) => readFilters(new URLSearchParams(query));

describe("readFilters", () => {
  it("URL vazia: nenhum filtro", () => {
    expect(read("")).toEqual({ muscleGroup: undefined, active: undefined });
  });

  it("lê o grupo muscular", () => {
    expect(read("muscleGroup=CHEST").muscleGroup).toBe("CHEST");
  });

  it("active vira boolean de verdade, e não texto", () => {
    expect(read("active=true").active).toBe(true);
    expect(read("active=false").active).toBe(false);
  });

  it("lixo na URL é ignorado, sem quebrar a tela", () => {
    expect(read("muscleGroup=PERNA&active=talvez")).toEqual({ muscleGroup: undefined, active: undefined });
    // "toString" existe em todo objeto: o operador `in` deixaria passar
    expect(read("muscleGroup=toString").muscleGroup).toBeUndefined();
  });
});
