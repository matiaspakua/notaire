"use client";

import { formatNumber } from "@/lib/format-number";
import { usePreferences } from "@/components/site/Preferences";

const MONTHS_EN = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];
const MONTHS_ES = ["ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic"];

type Month = { month: string; merged_prs: number; process_prs: number; bug_issues: number };

/** Chart description built in the active locale, not keyed on a snapshot of the counts (#2479). */
export function HistorySummary({ months }: { months: Month[] }) {
  const { locale } = usePreferences();
  const names = locale === "es" ? MONTHS_ES : MONTHS_EN;
  return (
    <>
      {months
        .map((m) => {
          const name = `${names[Number(m.month.slice(5, 7)) - 1]} ${m.month.slice(2, 4)}`;
          const merged = formatNumber(m.merged_prs, locale);
          const process = formatNumber(m.process_prs, locale);
          const bugs = formatNumber(m.bug_issues, locale);
          return locale === "es"
            ? `${name}: ${merged} PRs fusionados, ${process} sobre el proceso, ${bugs} Issues de bug`
            : `${name}: ${merged} merged PRs, ${process} about the process, ${bugs} bug issues`;
        })
        .join("; ")}
    </>
  );
}
