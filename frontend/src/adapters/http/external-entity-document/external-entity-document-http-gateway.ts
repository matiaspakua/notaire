/**
 * HTTP adapter for external-entity documents (#1841 / ADR-030).
 */
import { apiGet, apiPut } from "@/lib/api-client";
import type {
  ExternalEntityDocumentMovementInput,
  ManagementExternalEntityDocuments,
} from "@/core/external-entity-document/domain/external-entity-document";
import type { ExternalEntityDocumentGateway } from "@/core/external-entity-document/application/ports";
import { calendarDayField } from "@/lib/dates";

function toDomain(row: ManagementExternalEntityDocuments): ManagementExternalEntityDocuments {
  return {
    ...row,
    dateStart: calendarDayField(row.dateStart) ?? undefined,
    documents: (row.documents ?? []).map((document) => ({
      ...document,
      dateEntry: calendarDayField(document.dateEntry) ?? undefined,
      dateExit: calendarDayField(document.dateExit) ?? undefined,
      datePayment: calendarDayField(document.datePayment) ?? undefined,
      dateReleased: calendarDayField(document.dateReleased) ?? undefined,
    })),
  };
}

function toWire(movement: ExternalEntityDocumentMovementInput): ExternalEntityDocumentMovementInput {
  return {
    ...movement,
    dateEntry: calendarDayField(movement.dateEntry) ?? undefined,
    dateExit: calendarDayField(movement.dateExit) ?? undefined,
    datePayment: calendarDayField(movement.datePayment) ?? undefined,
    dateReleased: calendarDayField(movement.dateReleased) ?? undefined,
  };
}

export const externalEntityDocumentHttpGateway: ExternalEntityDocumentGateway = {
  getByManagement: async (managementId: number) =>
    toDomain(
      await apiGet<ManagementExternalEntityDocuments>(
        `/managements/${managementId}/external-entity-documents`,
      ),
    ),
  registerMovement: (managementId, idSubmittedDocument, movement: ExternalEntityDocumentMovementInput) =>
    apiPut(
      `/managements/${managementId}/external-entity-documents/${idSubmittedDocument}`,
      toWire(movement),
    ),
};
