import { cleanup, render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

import { currentMonth, formatMonth } from "@/lib/date";
import { ChargeFilters } from "./charge-filters";

/** F10, passo 2: os filtros de mês e status, guardados na URL. */

const navigation = vi.hoisted(() => ({ replace: vi.fn(), search: new URLSearchParams() }));

vi.mock("next/navigation", () => ({
  useRouter: () => ({ replace: navigation.replace }),
  usePathname: () => "/financeiro",
  useSearchParams: () => navigation.search,
}));

const lastUrl = () =>
  Object.fromEntries(new URL(navigation.replace.mock.lastCall?.[0], "http://localhost").searchParams);

beforeEach(() => {
  navigation.replace.mockReset();
  navigation.search = new URLSearchParams();
});

afterEach(cleanup);

describe("ChargeFilters", () => {
  it("mostra o que está escolhido", () => {
    render(<ChargeFilters month="2027-01" status="OVERDUE" />);

    expect(screen.getByLabelText("Mês do vencimento")).toHaveDisplayValue("janeiro de 2027");
    expect(screen.getByLabelText("Status")).toHaveDisplayValue("Atrasada");
  });

  it("sem status, mostra Todos", () => {
    render(<ChargeFilters month="todos" />);

    expect(screen.getByLabelText("Mês do vencimento")).toHaveDisplayValue("Todos os meses");
    expect(screen.getByLabelText("Status")).toHaveDisplayValue("Todos");
  });

  it("mudar um filtro volta para a primeira página e mantém os outros", async () => {
    navigation.search = new URLSearchParams("month=2027-01&q=maria&page=3");
    render(<ChargeFilters month="2027-01" />);

    await userEvent.selectOptions(screen.getByLabelText("Status"), "Paga");

    expect(lastUrl()).toEqual({ month: "2027-01", q: "maria", status: "PAID" });
  });

  it("escolher o mês põe o mês na URL", async () => {
    render(<ChargeFilters month="todos" />);

    await userEvent.selectOptions(screen.getByLabelText("Mês do vencimento"), formatMonth(currentMonth()));

    expect(lastUrl()).toEqual({ month: currentMonth() });
  });

  it("voltar para Todos tira o status da URL", async () => {
    navigation.search = new URLSearchParams("status=PAID&month=2027-01");
    render(<ChargeFilters month="2027-01" status="PAID" />);

    await userEvent.selectOptions(screen.getByLabelText("Status"), "Todos");

    expect(lastUrl()).toEqual({ month: "2027-01" });
  });
});
