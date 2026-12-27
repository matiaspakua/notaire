/**
 * Issue #2617, scenario 5: a stored date opened and saved three times without
 * being touched is sent back as the same calendar day, for the old answer form
 * and the new one. The raw old value must not go back to the API.
 */
import { describe, it, expect, vi, beforeEach } from "vitest";
import { fireEvent, render, screen, waitFor, within } from "@testing-library/react";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import type { ReactNode } from "react";

const apiGet = vi.fn();
const apiGetPage = vi.fn();
const apiPost = vi.fn();
const apiPut = vi.fn();
const apiDelete = vi.fn();
const toast = vi.hoisted(() => ({ success: vi.fn(), error: vi.fn(), warning: vi.fn(), info: vi.fn() }));
vi.mock("@/lib/api-client", async (orig) => ({
  ...(await orig<typeof import("@/lib/api-client")>()),
  apiGet: (path: string) => apiGet(path),
  apiGetPage: (path: string, request: unknown) => apiGetPage(path, request),
  apiPost: (path: string, body: unknown) => apiPost(path, body),
  apiPut: (path: string, body: unknown) => apiPut(path, body),
  apiDelete: (path: string) => apiDelete(path),
}));
vi.mock("sonner", () => ({ toast }));
vi.mock("next/navigation", () => ({
  useRouter: () => ({ push: vi.fn(), replace: vi.fn() }),
  usePathname: () => "/dashboard",
  useSearchParams: () => new URLSearchParams(),
}));
vi.mock("next-intl", () => ({
  useTranslations: (ns: string) => (key: string, values?: Record<string, unknown>) =>
    values ? `${ns}.${key}:${JSON.stringify(values)}` : `${ns}.${key}`,
  useLocale: () => "es",
}));
vi.mock("@/hooks/useReports", () => ({ usePaymentReceipt: () => ({ download: vi.fn() }) }));
vi.mock("@/components/shared/BudgetPicker", () => ({
  budgetLabel: (b: { idBudget: number }) => `#${b.idBudget}`,
  BudgetPicker: () => null,
}));
vi.mock("@/components/shared/PersonPicker", () => ({
  PersonPicker: () => null,
}));

import DeedsPage from "@/app/dashboard/deeds/page";
import BudgetsPage from "@/app/dashboard/budgets/page";
import PaymentsPage from "@/app/dashboard/payments/page";
import SubstitutionsPage from "@/app/dashboard/substitutions/page";
import ExternalEntityDocumentsPage from "@/app/dashboard/external-entity-documents/page";
import PeoplePage from "@/app/dashboard/people/page";

const OLD = "2026-06-16T03:00:00.000Z";
const NEW = "2026-06-16";
const DAY = "2026-06-16";

function wrapper({ children }: { children: ReactNode }) {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return <QueryClientProvider client={client}>{children}</QueryClientProvider>;
}

function pageOf(content: unknown[]) {
  return { content, number: 0, size: 20, totalElements: content.length, totalPages: 1 };
}

async function saveThreeTimes(open: () => Promise<void>, save: () => void, sentDay: () => unknown) {
  for (let i = 0; i < 3; i++) {
    await open();
    save();
    await waitFor(() => expect(sentDay()).toBe(DAY));
  }
}

beforeEach(() => {
  apiGet.mockReset().mockResolvedValue([]);
  apiGetPage.mockReset().mockResolvedValue(pageOf([]));
  apiPost.mockReset().mockResolvedValue(undefined);
  apiPut.mockReset().mockResolvedValue(undefined);
  apiDelete.mockReset().mockResolvedValue(undefined);
  Object.values(toast).forEach((fn) => fn.mockReset());
});

describe.each([
  ["old", OLD],
  ["new", NEW],
])("untouched save keeps the day (%s form)", (_name, wire) => {
  it("deedDated20260616IsSentBackUnchangedAfterThreeSaves", async () => {
    apiGet.mockImplementation((path: string) =>
      path === "/folios" ? Promise.resolve([]) : Promise.resolve([]),
    );
    apiGetPage.mockResolvedValue(
      pageOf([{ idDeed: 1, number: 701, dateDeedrecording: wire, status: "Sin Firmar", body: "Deed" }]),
    );
    render(<DeedsPage />, { wrapper });
    await screen.findByText("701");
    await saveThreeTimes(
      async () => {
        fireEvent.click(screen.getAllByRole("button", { name: "common.edit" })[0]);
        await screen.findByRole("dialog");
      },
      () => fireEvent.click(screen.getByRole("button", { name: "common.update" })),
      () => (apiPut.mock.calls.at(-1)?.[1] as { dateDeedrecording?: string } | undefined)?.dateDeedrecording,
    );
  });

  it("budget date is sent back unchanged after three saves", async () => {
    apiGet.mockImplementation((path: string) => {
      if (path === "/procedure-types" || path === "/items") return Promise.resolve([]);
      if (path.startsWith("/items/budget/")) return Promise.resolve([]);
      return Promise.resolve([]);
    });
    apiGetPage.mockResolvedValue(
      pageOf([{
        idBudget: 1,
        date: wire,
        status: "PENDIENTE",
        propertyAmount: 1000,
        person: { personId: 4, name: "Luis", surname: "Gómez" },
      }]),
    );
    render(<BudgetsPage />, { wrapper });
    fireEvent.click(await screen.findByTestId("btn-edit-budget-1"));
    await screen.findByTestId("btn-save-budget");
    fireEvent.click(screen.getByTestId("btn-save-budget"));
    await waitFor(() => expect(apiPut).toHaveBeenCalled());
    expect((apiPut.mock.calls[0][1] as { date?: string }).date).toBe(DAY);

    for (let i = 0; i < 2; i++) {
      fireEvent.click(await screen.findByTestId("btn-edit-budget-1"));
      await screen.findByTestId("btn-save-budget");
      fireEvent.click(screen.getByTestId("btn-save-budget"));
      await waitFor(() => expect(apiPut.mock.calls.length).toBe(i + 2));
      expect((apiPut.mock.calls.at(-1)?.[1] as { date?: string }).date).toBe(DAY);
    }
  });

  it("payment date is sent back unchanged after three saves", async () => {
    const payment = { idPayment: 1, idBudget: 3, amount: 10, date: wire, paymentMethod: "Efectivo", notes: "n1" };
    apiGet.mockImplementation((path: string) => {
      if (path.startsWith("/payments")) return Promise.resolve(pageOf([payment]));
      return Promise.resolve([]);
    });
    apiGetPage.mockResolvedValue(pageOf([payment]));
    render(<PaymentsPage />, { wrapper });
    await screen.findByText("Efectivo");
    for (let i = 0; i < 3; i++) {
      const row = screen.getAllByRole("row").find((item) => within(item).queryByText("Efectivo"))!;
      fireEvent.click(within(row).getByRole("button", { name: "common.edit" }));
      await screen.findByTestId("input-amount-payment");
      fireEvent.click(within(screen.getByRole("dialog")).getByRole("button", { name: /common\.(create|update)/ }));
      await waitFor(() => expect(apiPut.mock.calls.length).toBe(i + 1));
      expect((apiPut.mock.calls.at(-1)?.[1] as { date?: string }).date).toBe(DAY);
    }
  });

  it("external document entry date is sent back unchanged after three saves", async () => {
    apiGetPage.mockResolvedValue(pageOf([{ idManagement: 7, number: 5007, heading: "Compraventa", currentStatus: "Iniciada" }]));
    apiGet.mockImplementation((path: string) =>
      path === "/managements/7/external-entity-documents"
        ? Promise.resolve({
            number: 5007,
            documents: [{ idSubmittedDocument: 21, name: "Plano", delivered: false, dateEntry: wire }],
          })
        : Promise.resolve([]),
    );
    render(<ExternalEntityDocumentsPage />, { wrapper });
    fireEvent.click(await screen.findByTestId("btn-view-documents-7"));
    await screen.findByText("Plano");
    for (let i = 0; i < 3; i++) {
      fireEvent.click(screen.getByTestId("btn-edit-document-21"));
      fireEvent.click(await screen.findByTestId("btn-save-movement"));
      await waitFor(() => expect(apiPut.mock.calls.length).toBe(i + 1));
      expect((apiPut.mock.calls.at(-1)?.[1] as { dateEntry?: string }).dateEntry).toBe(DAY);
    }
  });
});

describe.each([
  ["old", OLD],
  ["new", NEW],
])("untouched save keeps the day on fetch pages (%s form)", (_name, wire) => {
  it("substitution dates are sent back unchanged after three saves", async () => {
    apiGet.mockImplementation((path: string) =>
      path === "/substitutions"
        ? Promise.resolve([{
            idSubstitution: 2,
            dateStart: wire,
            dateEnd: wire,
            fkIdSubstituted: { personId: 1, name: "Ana", lastName: "Paz" },
            fkIdSubstitute: { personId: 2, name: "Luis", lastName: "Sol" },
          }])
        : Promise.resolve([]),
    );
    render(<SubstitutionsPage />, { wrapper });
    await screen.findByText("Ana Paz");
    for (let i = 0; i < 3; i++) {
      fireEvent.click(screen.getByRole("button", { name: "common.edit" }));
      fireEvent.click(await screen.findByTestId("btn-save-substitution"));
      await waitFor(() => expect(apiPut.mock.calls.length).toBe(i + 1));
      const sent = apiPut.mock.calls.at(-1)?.[1] as { dateStart?: string; dateEnd?: string };
      expect(sent.dateStart).toBe(DAY);
      expect(sent.dateEnd).toBe(DAY);
    }
  });

  it("hiddenBirthDateIsSentBackAsTheStoredDayAfterThreeSaves", async () => {
    apiGet.mockImplementation((path: string) =>
      path === "/identification-types"
        ? Promise.resolve([{ idIdentificationType: 1, name: "DNI", characters: "8", version: 0 }])
        : Promise.resolve([]),
    );
    apiGetPage.mockResolvedValue(pageOf([{
      personId: 7,
      firstName: "Carla",
      lastName: "Garcia",
      identificationNumber: "20111222",
      identificationTypeId: 1,
      birthDate: wire,
      isClient: true,
      version: 0,
    }]));
    render(<PeoplePage />, { wrapper });
    await screen.findByText("Carla Garcia");
    for (let i = 0; i < 3; i++) {
      fireEvent.click(screen.getByRole("button", { name: "common.edit" }));
      fireEvent.click(await screen.findByTestId("btn-save-person"));
      await waitFor(() => expect(apiPut.mock.calls.length).toBe(i + 1));
      expect((apiPut.mock.calls.at(-1)?.[1] as { birthDate?: string }).birthDate).toBe(DAY);
    }
  });
});
