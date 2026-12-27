/**
 * HTTP adapter for copys (#1845 / ADR-030).
 */
import { apiDelete, apiGet, apiGetPage, apiPost, apiPut } from "@/lib/api-client";
import type { Copy, CopyInput } from "@/core/copy/domain/copy";
import type { CopyGateway, CopyPage, CopyPageRequest } from "@/core/copy/application/ports";
import { calendarDayField } from "@/lib/dates";

function toDomain(row: Copy): Copy {
  return {
    ...row,
    datePrinting: calendarDayField(row.datePrinting) ?? undefined,
    dateWithdrawal: calendarDayField(row.dateWithdrawal) ?? undefined,
  };
}

function toWire(input: CopyInput): CopyInput {
  return {
    ...input,
    datePrinting: calendarDayField(input.datePrinting) ?? undefined,
    dateWithdrawal: calendarDayField(input.dateWithdrawal) ?? undefined,
  };
}

export const copyHttpGateway: CopyGateway = {
  list: async () => (await apiGet<Copy[]>("/copies")).map(toDomain),
  listPage: async (request: CopyPageRequest): Promise<CopyPage> => {
    const page = await apiGetPage<Copy>("/copies", {
      page: request.page,
      size: request.size,
      sort: request.sort,
    });
    return {
      content: page.content.map(toDomain),
      totalElements: page.totalElements,
      totalPages: page.totalPages,
      number: page.number,
      size: page.size,
    };
  },
  create: async (input: CopyInput) => { await apiPost<void>("/copies", toWire(input)); },
  update: async (id, input) => { await apiPut<void>(`/copies/${id}`, toWire(input)); },
  delete: async (id) => { await apiDelete(`/copies/${id}`); },
};
