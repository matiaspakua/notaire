import { describe, expect, it } from "vitest";
import { formatNumber } from "@/lib/format-number";

describe("formatNumber (#2479)", () => {
  it("uses Spanish grouping and decimals on es and en-US on en", () => {
    expect(formatNumber(1135, "es")).toBe("1.135");
    expect(formatNumber(1135, "en")).toBe("1,135");
    expect(formatNumber(0.904, "es", 3)).toBe("0,904");
    expect(formatNumber(0.904, "en", 3)).toBe("0.904");
  });
});
