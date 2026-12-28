/**
 * Auxiliary protocol page (CU81, #2614): a refused start shows the reason, keeps the typed
 * text, and lets the person choose another free folio in the same dialog.
 */
import { describe, it, expect, vi, beforeEach } from "vitest";
import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import type { ReactNode } from "react";

const listAvailableFolios = vi.fn();
const startDeed = vi.fn();
const toast = vi.hoisted(() => ({ success: vi.fn(), error: vi.fn(), warning: vi.fn(), info: vi.fn() }));
const localeState = vi.hoisted(() => ({ locale: "es" as "es" | "en" }));

vi.mock("@/composition/auxiliary-protocol", () => ({
  auxiliaryProtocolUseCases: {
    listAvailableFolios: () => listAvailableFolios(),
    startDeed: (input: unknown) => startDeed(input),
  },
}));
vi.mock("sonner", () => ({ toast }));
vi.mock("next/navigation", () => ({
  useRouter: () => ({ push: vi.fn(), replace: vi.fn() }),
  usePathname: () => "/dashboard/protocol/auxiliary",
  useSearchParams: () => new URLSearchParams(),
}));
vi.mock("next-intl", () => ({
  useTranslations: (ns: string) => (key: string) => `${ns}.${key}`,
  useLocale: () => localeState.locale,
}));

import { ApiError } from "@/lib/api-client";
import AuxiliaryProtocolPage from "@/app/dashboard/protocol/auxiliary/page";

const FOLIOS = [
  { idFolio: 11, number: 1, fkIdFolioType: { name: "Auxiliar" } },
  { idFolio: 12, number: 2, fkIdFolioType: { name: "Auxiliar" } },
];

function wrapper({ children }: { children: ReactNode }) {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return <QueryClientProvider client={client}>{children}</QueryClientProvider>;
}

async function renderPage() {
  render(<AuxiliaryProtocolPage />, { wrapper });
  await screen.findByText("1");
}

beforeEach(() => {
  localeState.locale = "es";
  listAvailableFolios.mockReset().mockResolvedValue(FOLIOS);
  startDeed.mockReset().mockResolvedValue(undefined);
  Object.values(toast).forEach((fn) => fn.mockReset());
});

describe("auxiliary protocol refusals", () => {
  it("showsTheNamedRefusalKeepsTheTextAndLetsAnotherFolioBeChosen", async () => {
    startDeed.mockRejectedValue(new ApiError(409, "/auxiliary-protocol/deeds", JSON.stringify({
      message: "The indicated folio already has a deed associated",
      details: { rule: "FOLIO_TAKEN", number: 1, notaryId: 5, year: 2026, protocol: "auxiliary" },
    })));
    await renderPage();
    fireEvent.click(screen.getAllByRole("button", { name: /protocolo.auxiliar.iniciarEscritura/ })[0]);
    const body = await screen.findByTestId("textarea-deed-body-auxiliary");
    fireEvent.change(body, { target: { value: "texto del acta" } });
    fireEvent.click(screen.getByRole("button", { name: "common.create" }));

    await waitFor(() => expect(toast.error).toHaveBeenCalled());
    expect(String(toast.error.mock.calls[0][0])).toMatch(/protocolo\.auxiliar\.(folioTaken|folioInUse)/);
    expect(screen.getByTestId("textarea-deed-body-auxiliary")).toHaveValue("texto del acta");
    expect(screen.getByRole("dialog")).toBeInTheDocument();
    expect(screen.getByTestId("select-folio-auxiliary")).toBeInTheDocument();

    startDeed.mockResolvedValueOnce(undefined);
    fireEvent.click(screen.getByTestId("select-folio-auxiliary"));
    fireEvent.click(await screen.findByRole("option", { name: /2/ }));
    fireEvent.click(screen.getByRole("button", { name: "common.create" }));

    await waitFor(() => expect(startDeed).toHaveBeenCalledWith({ idFolio: 12, body: "texto del acta" }));
  });

  it("showsTheRefusalInEnglishWhenTheLocaleIsEnglish", async () => {
    localeState.locale = "en";
    startDeed.mockRejectedValue(new ApiError(409, "/auxiliary-protocol/deeds", JSON.stringify({
      message: "The indicated folio already has a deed associated",
      details: { rule: "FOLIO_TAKEN", number: 1, notaryId: 5, year: 2026, protocol: "auxiliary" },
    })));
    await renderPage();
    fireEvent.click(screen.getAllByRole("button", { name: /protocolo.auxiliar.iniciarEscritura/ })[0]);
    fireEvent.change(await screen.findByTestId("textarea-deed-body-auxiliary"), { target: { value: "body" } });
    fireEvent.click(screen.getByRole("button", { name: "common.create" }));

    await waitFor(() => expect(toast.error).toHaveBeenCalled());
    expect(String(toast.error.mock.calls[0][0])).toMatch(/protocolo\.auxiliar\.(folioTaken|folioInUse)/);
    expect(String(toast.error.mock.calls[0][0])).not.toMatch(/already has a deed associated/);
    expect(screen.getByTestId("textarea-deed-body-auxiliary")).toHaveValue("body");
  });
});
