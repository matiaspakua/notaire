// @vitest-environment node
import { beforeEach, describe, expect, it, vi } from "vitest";

vi.mock("@/lib/api-client", () => ({
  apiGet: vi.fn(),
  apiPut: vi.fn(),
}));

import { apiGet, apiPut } from "@/lib/api-client";
import { externalEntityDocumentHttpGateway } from "./external-entity-document-http-gateway";

describe("externalEntityDocumentHttpGateway", () => {
  beforeEach(() => vi.clearAllMocks());

  it("GETs external-entity documents for a management", async () => {
    vi.mocked(apiGet).mockResolvedValue({ idManagement: 9, documents: [] });
    await externalEntityDocumentHttpGateway.getByManagement(9);
    expect(apiGet).toHaveBeenCalledWith("/managements/9/external-entity-documents");
  });

  it("PUTs a movement", async () => {
    vi.mocked(apiPut).mockResolvedValue({ idSubmittedDocument: 1, delivered: true });
    await externalEntityDocumentHttpGateway.registerMovement(9, 1, { delivered: true });
    expect(apiPut).toHaveBeenCalledWith("/managements/9/external-entity-documents/1", {
      delivered: true,
    });
  });

  it.each([
    ["2026-06-16T03:00:00.000Z", "2026-06-16"],
    ["2026-06-16T00:00:00.000Z", "2026-06-16"],
    ["2026-06-15T22:00:00.000Z", "2026-06-16"],
    ["2026-06-16", "2026-06-16"],
  ])("reads external document dates %s as %s and sends that day back", async (wire, day) => {
    vi.mocked(apiGet).mockResolvedValue({
      idManagement: 9,
      dateStart: wire,
      documents: [{ idSubmittedDocument: 1, dateEntry: wire, dateExit: wire, datePayment: wire, dateReleased: wire }],
    });
    await expect(externalEntityDocumentHttpGateway.getByManagement(9)).resolves.toMatchObject({
      dateStart: day,
      documents: [expect.objectContaining({ dateEntry: day, dateExit: day, datePayment: day, dateReleased: day })],
    });
    vi.mocked(apiPut).mockResolvedValue({});
    await externalEntityDocumentHttpGateway.registerMovement(9, 1, {
      dateEntry: wire,
      dateExit: "",
      datePayment: wire,
      dateReleased: wire,
    });
    expect(apiPut).toHaveBeenCalledWith(
      "/managements/9/external-entity-documents/1",
      expect.objectContaining({ dateEntry: day, datePayment: day, dateReleased: day }),
    );
    const sent = vi.mocked(apiPut).mock.calls[0][1] as { dateExit?: string };
    expect(sent.dateExit === undefined || sent.dateExit === null).toBe(true);
  });
});
