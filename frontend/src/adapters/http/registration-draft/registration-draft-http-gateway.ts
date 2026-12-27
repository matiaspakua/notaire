/**
 * HTTP adapter for registration drafts (#1843 / ADR-030).
 */
import { apiGet, apiGetBytes, apiPost, apiPut } from "@/lib/api-client";
import type {
  ObserveRegistrationDraftInput,
  RegisterRegistrationDraftInput,
  RegistrationDraft,
  SubmitRegistrationDraftInput,
} from "@/core/registration-draft/domain/registration-draft";
import type { RegistrationDraftGateway } from "@/core/registration-draft/application/ports";
import { calendarDayField } from "@/lib/dates";

function toDomain(draft: RegistrationDraft): RegistrationDraft {
  return {
    ...draft,
    dateGeneration: calendarDayField(draft.dateGeneration) ?? undefined,
    dateSubmission: calendarDayField(draft.dateSubmission) ?? undefined,
    dateReception: calendarDayField(draft.dateReception) ?? undefined,
    dateCorrection: calendarDayField(draft.dateCorrection) ?? undefined,
  };
}

export const registrationDraftHttpGateway: RegistrationDraftGateway = {
  getById: async (id) => toDomain(await apiGet<RegistrationDraft>(`/registration-drafts/${id}`)),
  generate: async (idDeed) => toDomain(await apiPost<RegistrationDraft>("/registration-drafts", { idDeed })),
  submit: async (id, input: SubmitRegistrationDraftInput) =>
    toDomain(
      await apiPut<RegistrationDraft>(`/registration-drafts/${id}/submit`, {
        ...input,
        dateSubmission: calendarDayField(input.dateSubmission) ?? undefined,
      }),
    ),
  observe: async (id, input: ObserveRegistrationDraftInput) =>
    toDomain(
      await apiPut<RegistrationDraft>(`/registration-drafts/${id}/observe`, {
        ...input,
        dateCorrection: calendarDayField(input.dateCorrection) ?? undefined,
      }),
    ),
  register: async (id, input: RegisterRegistrationDraftInput) =>
    toDomain(
      await apiPut<RegistrationDraft>(`/registration-drafts/${id}/register`, {
        ...input,
        dateReception: calendarDayField(input.dateReception) ?? undefined,
      }),
    ),
  downloadReport: (id) => apiGetBytes(`/reports/registration-draft/${id}`),
};
