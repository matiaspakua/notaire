"use client";

import { useState } from "react";
import { toast } from "sonner";
import { Plus, Pencil, Trash2 } from "lucide-react";
import { useTranslations } from "next-intl";
import { AppHeader } from "@/components/layout/AppHeader";
import { DataTable, type Column } from "@/components/shared/DataTable";
import { ConfirmDialog } from "@/components/shared/ConfirmDialog";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent } from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
import { FormContainer, FormSection, FormField, FormActions } from "@/theme/form-patterns";
import {
  useItems,
  useCreateItem,
  useUpdateItem,
  useDeleteItem,
  useDiscountsAndSurcharges,
} from "@/hooks/useItems";
import { budgetRuleOf, presentMutationError } from "@/lib/mutation-error";
import type { Item, ItemType } from "@/types";
import { useDeleteError } from "@/hooks/useDeleteError";
import { useFormat } from "@/hooks/useFormat";

const EMPTY: Partial<Item> = {
  name: "",
  value: undefined,
  type: "NORMAL",
};

const ITEM_TYPE_VALUES: ItemType[] = ["NORMAL", "DESCUENTO", "RECARGO"];

export default function ItemsPage() {
  const fmt = useFormat();
  const t = useTranslations("items");
  const showDeleteError = useDeleteError();
  const tc = useTranslations("common");
  const { data: items = [], isLoading, isError, refetch } = useItems();
  const createMutation = useCreateItem();
  const updateMutation = useUpdateItem();
  const deleteMutation = useDeleteItem();

  const [modalOpen, setModalOpen] = useState(false);
  const [deleteId, setDeleteId] = useState<number | null>(null);
  const [editing, setEditing] = useState<Partial<Item>>(EMPTY);
  const [isEditMode, setIsEditMode] = useState(false);
  const [budgetId, setBudgetId] = useState("");
  const [reasonMissing, setReasonMissing] = useState(false);
  const [reportId, setReportId] = useState("");
  const [reportQuery, setReportQuery] = useState<number | undefined>(undefined);
  const { data: discountsAndSurcharges = [], isFetching: reportLoading } =
    useDiscountsAndSurcharges(reportQuery);

  function itemTypeLabel(itemType: ItemType): string {
    return t(`types.${itemType}`);
  }

  function openCreate() {
    setEditing(EMPTY);
    setReasonMissing(false);
    setBudgetId("");
    setIsEditMode(false);
    setModalOpen(true);
  }

  function openEdit(item: Item) {
    setEditing(item);
    setReasonMissing(false);
    setBudgetId(item.fkIdBudget?.idBudget?.toString() ?? "");
    setIsEditMode(true);
    setModalOpen(true);
  }

  async function handleSave() {
    const type = editing.type ?? "NORMAL";
    if (type !== "NORMAL" && !editing.reason?.trim()) {
      setReasonMissing(true);
      return;
    }
    const payload: Partial<Item> = {
      ...editing,
      type,
      fkIdBudget: budgetId ? { idBudget: Number(budgetId) } : undefined,
    };
    try {
      if (isEditMode && editing.idItem) {
        await updateMutation.mutateAsync({ id: editing.idItem, data: payload });
        toast.success(t("updated"));
      } else {
        await createMutation.mutateAsync(payload);
        toast.success(t("created"));
      }
      setModalOpen(false);
    } catch (err) {
      presentMutationError(err, {
        fallback: t("errorSave"),
        translateRule: (rule) => {
          if (rule === "AGREED_BUDGET_FIXED") return t("agreedLocked");
          if (rule === "TOTAL_BELOW_PAID") return t("totalBelowPaid");
          return undefined;
        },
      });
    }
  }

  async function handleDelete() {
    if (!deleteId) return;
    try {
      await deleteMutation.mutateAsync(deleteId);
      toast.success(t("deleted"));
    } catch (err) {
      if (budgetRuleOf(err)) {
        presentMutationError(err, {
          fallback: t("errorDelete"),
          translateRule: (rule) => {
            if (rule === "AGREED_BUDGET_FIXED") return t("agreedLocked");
            if (rule === "TOTAL_BELOW_PAID") return t("totalBelowPaid");
            return undefined;
          },
        });
      } else {
        showDeleteError(err, t("errorDelete"));
      }
    } finally {
      setDeleteId(null);
    }
  }

  const columns: Column<Item>[] = [
    {
      key: "id",
      header: tc("id"),
      render: (i) => <span className="text-xs text-muted-foreground">{i.idItem}</span>,
      className: "w-12",
    },
    {
      key: "name",
      header: t("fields.nombre"),
      render: (i) => i.name ?? "—",
    },
    {
      key: "value",
      header: t("fields.valor"),
      render: (i) => <span className="font-medium">{fmt.currency(i.value)}</span>,
    },
    {
      key: "budget",
      header: t("fields.presupuesto"),
      render: (i) => i.fkIdBudget?.idBudget ? `#${i.fkIdBudget.idBudget}` : "—",
    },
    {
      key: "type",
      header: t("fields.tipo"),
      render: (i) => itemTypeLabel(i.type ?? "NORMAL"),
    },
    {
      key: "actions",
      header: "",
      className: "w-24",
      render: (i) => (
        <div className="flex gap-2 justify-end">
          <Button size="sm" variant="ghost" onClick={() => openEdit(i)} aria-label={tc("edit")}>
            <Pencil className="h-4 w-4" />
          </Button>
          <Button
            size="sm"
            variant="ghost"
            className="text-destructive hover:text-destructive"
            onClick={() => setDeleteId(i.idItem!)}
            aria-label={tc("delete")}
          >
            <Trash2 className="h-4 w-4" />
          </Button>
        </div>
      ),
    },
  ];

  return (
    <div>
      <AppHeader
        title={t("title")}
        description={t("description")}
        actions={
          <Button onClick={openCreate} data-testid="btn-new-item">
            <Plus className="h-4 w-4" />
            {t("newItem")}
          </Button>
        }
      />

      <DataTable
        data={items}
        columns={columns}
        isLoading={isLoading}
        keyExtractor={(i) => i.idItem!}
        emptyMessage={t("noData")}
      
        error={isError ? tc("loadError") : undefined}
        onRetry={() => void refetch()}
      />

      <FormContainer>
        <FormSection title={t("report.title")}>
          <div className="flex items-end gap-3">
            <FormField label={t("fields.presupuestoId")}>
              <Input
                type="number"
                value={reportId}
                onChange={(e) => setReportId(e.target.value)}
                placeholder={t("fields.presupuestoPlaceholder")}
                data-testid="input-report-budget-id"
              />
            </FormField>
            <Button
              variant="secondary"
              onClick={() => setReportQuery(reportId ? Number(reportId) : undefined)}
              data-testid="btn-query-report"
            >
              {t("report.consult")}
            </Button>
          </div>
          {reportQuery && (
            <DataTable
              data={discountsAndSurcharges}
              isLoading={reportLoading}
              keyExtractor={(i) => i.idItem!}
              emptyMessage={t("report.empty")}
              columns={[
                { key: "name", header: t("fields.nombre"), render: (i) => i.name ?? "—" },
                { key: "type", header: t("fields.tipo"), render: (i) => itemTypeLabel(i.type ?? "NORMAL") },
                { key: "reason", header: t("fields.motivo"), render: (i) => i.reason ?? "—" },
                { key: "value", header: t("fields.valor"), render: (i) => fmt.currency(i.value) },
              ]}
            />
          )}
        </FormSection>
      </FormContainer>

      <Dialog open={modalOpen} onOpenChange={setModalOpen}>
        <DialogContent>
          <FormContainer>
            <FormSection dialogTitle title={isEditMode ? t("editItem") : t("newItem")}>
              <FormField label={t("fields.presupuestoId")}>
                <Input
                  type="number"
                  value={budgetId}
                  onChange={(e) => setBudgetId(e.target.value)}
                  placeholder={t("fields.presupuestoPlaceholder")}
                  data-testid="input-budget-id"
                />
              </FormField>
              <div className="grid grid-cols-2 gap-3">
                <FormField label={t("fields.nombre")}>
                  <Input
                    value={editing.name ?? ""}
                    onChange={(e) => setEditing({ ...editing, name: e.target.value })}
                    data-testid="input-quantity"
                  />
                </FormField>
                <FormField label={t("fields.valorLabel")}>
                  <Input
                    type="number"
                    step="0.01"
                    value={editing.value ?? ""}
                    onChange={(e) => setEditing({ ...editing, value: parseFloat(e.target.value) })}
                    data-testid="input-price"
                  />
                </FormField>
              </div>
              <FormField label={t("fields.tipoItem")}>
                <Select
                  value={editing.type ?? "NORMAL"}
                  onValueChange={(v) => { setEditing({ ...editing, type: v as ItemType }); setReasonMissing(false); }}
                >
                  <SelectTrigger data-testid="select-item-type">
                    <SelectValue />
                  </SelectTrigger>
                  <SelectContent>
                    {ITEM_TYPE_VALUES.map((itemType) => (
                      <SelectItem key={itemType} value={itemType}>
                        {itemTypeLabel(itemType)}
                      </SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              </FormField>
              {editing.type && editing.type !== "NORMAL" && (
                <FormField label={t("fields.motivo")} required error={reasonMissing ? t("reasonRequired") : undefined}>
                  <Input
                    value={editing.reason ?? ""}
                    onChange={(e) => { setEditing({ ...editing, reason: e.target.value }); setReasonMissing(false); }}
                    placeholder={t("fields.motivoPlaceholder")}
                    data-testid="input-reason"
                  />
                </FormField>
              )}
            </FormSection>
            <FormActions align="right">
              <Button variant="secondary" onClick={() => setModalOpen(false)}>
                {tc("cancel")}
              </Button>
              <Button
                onClick={handleSave}
                disabled={createMutation.isPending || updateMutation.isPending}
                data-testid="btn-save-item"
              >
                {isEditMode ? tc("update") : tc("create")}
              </Button>
            </FormActions>
          </FormContainer>
        </DialogContent>
      </Dialog>

      <ConfirmDialog
        open={!!deleteId}
        onOpenChange={(v) => !v && setDeleteId(null)}
        onConfirm={handleDelete}
        loading={deleteMutation.isPending}
      />
    </div>
  );
}
