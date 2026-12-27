// @vitest-environment node
import { beforeEach, describe, expect, it, vi } from "vitest";
vi.mock("@/lib/api-client", () => ({ apiGet: vi.fn(), apiPost: vi.fn(), apiPut: vi.fn(), apiDelete: vi.fn() }));
import { apiGet, apiPost, apiPut } from "@/lib/api-client";
import { substitutionHttpGateway } from "./substitution-http-gateway";

describe("substitutionHttpGateway", () => {
  beforeEach(() => vi.clearAllMocks());
  it("lists and creates", async () => {
    vi.mocked(apiGet).mockResolvedValue([]);
    vi.mocked(apiPost).mockResolvedValue(undefined);
    await substitutionHttpGateway.list();
    await substitutionHttpGateway.create({});
    expect(apiGet).toHaveBeenCalledWith("/substitutions");
    expect(apiPost).toHaveBeenCalledWith("/substitutions", {});
  });

  it.each([
    ["2026-06-16T03:00:00.000Z", "2026-06-16"],
    ["2026-06-16T00:00:00.000Z", "2026-06-16"],
    ["2026-06-15T22:00:00.000Z", "2026-06-16"],
    ["2026-06-16", "2026-06-16"],
  ])("reads substitution dates %s as %s and sends that day back", async (wire, day) => {
    vi.mocked(apiGet).mockResolvedValue([{ idSubstitution: 2, dateStart: wire, dateEnd: wire }]);
    await expect(substitutionHttpGateway.list()).resolves.toEqual([
      expect.objectContaining({ dateStart: day, dateEnd: day }),
    ]);
    vi.mocked(apiPut).mockResolvedValue(undefined);
    await substitutionHttpGateway.update(2, { dateStart: wire, dateEnd: wire });
    expect(apiPut).toHaveBeenCalledWith(
      "/substitutions/2",
      expect.objectContaining({ dateStart: day, dateEnd: day }),
    );
  });
});
