// @vitest-environment node
import { beforeEach, describe, expect, it, vi } from "vitest";
vi.mock("@/lib/api-client", () => ({ apiGet: vi.fn(), apiPost: vi.fn(), apiPut: vi.fn(), apiDelete: vi.fn() }));
import { apiGet, apiPost, apiPut } from "@/lib/api-client";
import { copyHttpGateway } from "./copy-http-gateway";

describe("copyHttpGateway", () => {
  beforeEach(() => vi.clearAllMocks());
  it("lists and creates", async () => {
    vi.mocked(apiGet).mockResolvedValue([]);
    vi.mocked(apiPost).mockResolvedValue(undefined);
    await copyHttpGateway.list();
    await copyHttpGateway.create({});
    expect(apiGet).toHaveBeenCalledWith("/copies");
    expect(apiPost).toHaveBeenCalledWith("/copies", {});
  });

  it.each([
    ["2026-06-16T03:00:00.000Z", "2026-06-16"],
    ["2026-06-16T00:00:00.000Z", "2026-06-16"],
    ["2026-06-15T22:00:00.000Z", "2026-06-16"],
    ["2026-06-16", "2026-06-16"],
  ])("reads copy dates %s as %s and sends that day back", async (wire, day) => {
    vi.mocked(apiGet).mockResolvedValue([{ idCopy: 5, datePrinting: wire, dateWithdrawal: wire }]);
    await expect(copyHttpGateway.list()).resolves.toEqual([
      expect.objectContaining({ datePrinting: day, dateWithdrawal: day }),
    ]);
    vi.mocked(apiPut).mockResolvedValue(undefined);
    await copyHttpGateway.update(5, { datePrinting: wire, dateWithdrawal: "" });
    expect(apiPut).toHaveBeenCalledWith("/copies/5", expect.objectContaining({ datePrinting: day }));
    const sent = vi.mocked(apiPut).mock.calls[0][1] as { dateWithdrawal?: string };
    expect(sent.dateWithdrawal === undefined || sent.dateWithdrawal === null).toBe(true);
  });
});
