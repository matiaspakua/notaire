import { beforeEach, describe, expect, it, vi } from "vitest";
import { ApiError } from "@/lib/api-client";
import {
  budgetRuleOf,
  parseFieldErrors,
  presentDeleteError,
  presentMutationError,
} from "@/lib/mutation-error";

vi.mock("sonner", () => ({
  toast: { error: vi.fn(), success: vi.fn(), warning: vi.fn() },
}));

describe("parseFieldErrors()", () => {
  it("parses bean-validation joined field: message pairs", () => {
    expect(
      parseFieldErrors("name: must not be blank; amount: must be positive", [
        "name",
        "amount",
      ])
    ).toEqual({
      name: "must not be blank",
      amount: "must be positive",
    });
  });

  it("ignores segments that do not match known form fields", () => {
    expect(
      parseFieldErrors("unknownField: bad; name: required", ["name"])
    ).toEqual({ name: "required" });
  });

  it("returns empty map when message has no field detail", () => {
    expect(parseFieldErrors("Balance exceeded", ["amount"])).toEqual({});
  });
});

describe("presentMutationError()", () => {
  beforeEach(async () => {
    const { toast } = await import("sonner");
    vi.mocked(toast.error).mockClear();
  });

  it("toasts the server message from an ApiError body (not only the fallback)", async () => {
    const { toast } = await import("sonner");
    const err = new ApiError(
      409,
      "/payments",
      JSON.stringify({
        message: "The payment amount ($10.00) cannot exceed the outstanding balance ($5.00)",
      })
    );

    const result = presentMutationError(err, { fallback: "Error while saving" });

    expect(result.message).toBe(
      "The payment amount ($10.00) cannot exceed the outstanding balance ($5.00)"
    );
    expect(toast.error).toHaveBeenCalledWith(
      "The payment amount ($10.00) cannot exceed the outstanding balance ($5.00)"
    );
    expect(result.toasted).toBe(true);
  });

  it("falls back when the body has no parseable business message", async () => {
    const { toast } = await import("sonner");
    const err = new ApiError(500, "/payments", "plain text");

    const result = presentMutationError(err, { fallback: "Error while saving" });

    expect(result.message).toBe("Error while saving");
    expect(toast.error).toHaveBeenCalledWith("Error while saving");
  });

  it("does not toast authenticated 401 (session-expiry owns that path)", async () => {
    const { toast } = await import("sonner");
    const err = new ApiError(401, "/users", "Unauthorized");

    const result = presentMutationError(err, { fallback: "Error while saving" });

    expect(result.toasted).toBe(false);
    expect(toast.error).not.toHaveBeenCalled();
  });

  it("maps field detail into fieldErrors and invokes setFieldErrors", async () => {
    const { toast } = await import("sonner");
    const setFieldErrors = vi.fn();
    const err = new ApiError(
      400,
      "/roles",
      JSON.stringify({ message: "name: must not be blank" })
    );

    const result = presentMutationError(err, {
      fallback: "Error while saving the role",
      fieldNames: ["name"],
      setFieldErrors,
    });

    expect(result.fieldErrors).toEqual({ name: "must not be blank" });
    expect(setFieldErrors).toHaveBeenCalledWith({ name: "must not be blank" });
    // Unmapped-only path still toasts; mapped fields also keep the full server toast.
    expect(toast.error).toHaveBeenCalledWith("name: must not be blank");
  });

  it("toasts the full message when field-like detail does not match known controls", async () => {
    const { toast } = await import("sonner");
    const setFieldErrors = vi.fn();
    const err = new ApiError(
      400,
      "/roles",
      JSON.stringify({ message: "other: invalid value" })
    );

    const result = presentMutationError(err, {
      fallback: "Error while saving the role",
      fieldNames: ["name"],
      setFieldErrors,
    });

    expect(result.fieldErrors).toEqual({});
    expect(setFieldErrors).not.toHaveBeenCalled();
    expect(toast.error).toHaveBeenCalledWith("other: invalid value");
  });

  it("extracts messages for 404 ApiError bodies", async () => {
    const { toast } = await import("sonner");
    const err = new ApiError(
      404,
      "/documents/99",
      JSON.stringify({ message: "Document not found" })
    );

    presentMutationError(err, { fallback: "Could not delete" });
    expect(toast.error).toHaveBeenCalledWith("Document not found");
  });

  it("preferFallback toasts curated fallback even when body has a message", async () => {
    const { toast } = await import("sonner");
    const err = new ApiError(
      400,
      "/budgets/1/items-from-template",
      JSON.stringify({ message: "El tipo de trámite no tiene plantilla configurada" })
    );

    const result = presentMutationError(err, {
      fallback: "El tipo de trámite seleccionado no tiene una plantilla configurada",
      preferFallback: true,
    });

    expect(result.message).toBe(
      "El tipo de trámite seleccionado no tiene una plantilla configurada"
    );
    expect(toast.error).toHaveBeenCalledWith(
      "El tipo de trámite seleccionado no tiene una plantilla configurada"
    );
  });

  it("reads a budget money rule and ignores a numbering rule", () => {
    const payment = new ApiError(
      409,
      "/payments/1",
      JSON.stringify({
        message: "Payment exceeds the outstanding balance",
        details: { rule: "PAYMENT_ABOVE_BALANCE" },
      })
    );
    const numbering = new ApiError(
      409,
      "/deeds",
      JSON.stringify({
        message: "The number 1 was already used",
        details: { rule: "DEED_NUMBER_TAKEN", number: 1, notaryId: 5, year: 2026, protocol: "principal" },
      })
    );

    expect(budgetRuleOf(payment)).toBe("PAYMENT_ABOVE_BALANCE");
    expect(budgetRuleOf(numbering)).toBeNull();
  });

  it("still toasts a payment refusal when the body also names the payment rule", async () => {
    const { toast } = await import("sonner");
    const err = new ApiError(
      409,
      "/payments/1",
      JSON.stringify({
        message: "Payment exceeds the outstanding balance",
        details: { rule: "PAYMENT_ABOVE_BALANCE" },
      })
    );

    const result = presentMutationError(err, {
      fallback: "The amount exceeds the balance",
      translateRule: (rule) => (rule === "PAYMENT_ABOVE_BALANCE" ? "The payment is above the balance" : undefined),
    });

    expect(result.toasted).toBe(true);
    expect(toast.error).toHaveBeenCalledWith("The payment is above the balance");
  });
});

describe("presentDeleteError() and numbering rules", () => {
  it("warns that a folio is in use when the 409 names FOLIO_IN_USE", async () => {
    const { toast } = await import("sonner");
    vi.mocked(toast.error).mockClear();
    const err = new ApiError(
      409,
      "/folios/1",
      JSON.stringify({
        message: "That folio is in use and cannot be changed or deleted (22799)",
        details: { rule: "FOLIO_IN_USE", number: 22799, notaryId: 2, year: 2026, protocol: "principal" },
      })
    );

    const result = presentDeleteError(err, {
      fallback: "Could not delete",
      inUse: "Still in use",
      notFound: "Gone",
    });

    expect(result.kind).toBe("in-use");
    expect(toast.warning).toHaveBeenCalled();
    expect(toast.error).not.toHaveBeenCalled();
  });
});
