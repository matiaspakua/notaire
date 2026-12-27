/**
 * HTTP adapter for substitutions (#1845 / ADR-030).
 */
import { apiDelete, apiGet, apiPost, apiPut } from "@/lib/api-client";
import type { Substitution, SubstitutionInput } from "@/core/substitution/domain/substitution";
import type { SubstitutionGateway } from "@/core/substitution/application/ports";
import { calendarDayField } from "@/lib/dates";

function toDomain(row: Substitution): Substitution {
  return {
    ...row,
    dateStart: calendarDayField(row.dateStart) ?? undefined,
    dateEnd: calendarDayField(row.dateEnd) ?? undefined,
  };
}

function toWire(input: SubstitutionInput): SubstitutionInput {
  return {
    ...input,
    dateStart: calendarDayField(input.dateStart) ?? undefined,
    dateEnd: calendarDayField(input.dateEnd) ?? undefined,
  };
}

export const substitutionHttpGateway: SubstitutionGateway = {
  list: async () => (await apiGet<Substitution[]>("/substitutions")).map(toDomain),
  create: async (input: SubstitutionInput) => { await apiPost<void>("/substitutions", toWire(input)); },
  update: async (id, input) => { await apiPut<void>(`/substitutions/${id}`, toWire(input)); },
  delete: async (id) => { await apiDelete(`/substitutions/${id}`); },
};
