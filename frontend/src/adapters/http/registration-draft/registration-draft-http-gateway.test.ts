// @vitest-environment node
import { beforeEach, describe, expect, it, vi } from "vitest";

vi.mock("@/lib/api-client", () => ({
  apiGet: vi.fn(),
  apiGetBytes: vi.fn(),
  apiPost: vi.fn(),
  apiPut: vi.fn(),
}));

import { apiGet, apiPost, apiGetBytes, apiPut } from "@/lib/api-client";
import { registrationDraftHttpGateway } from "./registration-draft-http-gateway";

describe("registrationDraftHttpGateway", () => {
  beforeEach(() => vi.clearAllMocks());

  it("generates a draft and downloads its PDF", async () => {
    vi.mocked(apiPost).mockResolvedValue({ idRegistrationDraft: 1 });
    vi.mocked(apiGetBytes).mockResolvedValue(new Blob());
    await registrationDraftHttpGateway.generate(9);
    await registrationDraftHttpGateway.downloadReport(1);
    expect(apiPost).toHaveBeenCalledWith("/registration-drafts", { idDeed: 9 });
    expect(apiGetBytes).toHaveBeenCalledWith("/reports/registration-draft/1");
  });

  it.each([
    ["2026-06-16T03:00:00.000Z", "2026-06-16"],
    ["2026-06-16T00:00:00.000Z", "2026-06-16"],
    ["2026-06-15T22:00:00.000Z", "2026-06-16"],
    ["2026-06-16", "2026-06-16"],
  ])("reads registration draft dates %s as %s and sends that day back", async (wire, day) => {
    vi.mocked(apiGet).mockResolvedValue({
      idRegistrationDraft: 3,
      dateGeneration: wire,
      dateSubmission: wire,
      dateReception: wire,
      dateCorrection: wire,
    });
    await expect(registrationDraftHttpGateway.getById(3)).resolves.toMatchObject({
      dateGeneration: day,
      dateSubmission: day,
      dateReception: day,
      dateCorrection: day,
    });
    vi.mocked(apiPut).mockResolvedValue({ idRegistrationDraft: 3 });
    await registrationDraftHttpGateway.submit(3, { dateSubmission: wire, registryEntryNumber: "E-1" });
    expect(apiPut).toHaveBeenCalledWith(
      "/registration-drafts/3/submit",
      expect.objectContaining({ dateSubmission: day }),
    );
    await registrationDraftHttpGateway.observe(3, { registryNotes: "fix", dateCorrection: wire });
    expect(apiPut).toHaveBeenCalledWith(
      "/registration-drafts/3/observe",
      expect.objectContaining({ dateCorrection: day }),
    );
    await registrationDraftHttpGateway.register(3, { dateReception: wire, finalRegistrationNumber: "R-1" });
    expect(apiPut).toHaveBeenCalledWith(
      "/registration-drafts/3/register",
      expect.objectContaining({ dateReception: day }),
    );
  });
});
