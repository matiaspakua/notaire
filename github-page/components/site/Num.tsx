"use client";

import { formatNumber } from "@/lib/format-number";
import { usePreferences } from "./Preferences";

/** A build-time count rendered with the reader's grouping and decimal marks (#2479). */
export function Num({
  value,
  digits,
  suffix = "",
}: {
  value: number | null | undefined;
  digits?: number;
  suffix?: string;
}) {
  const { locale } = usePreferences();
  if (value === null || value === undefined) return <>{"—"}</>;
  return (
    <>
      {formatNumber(value, locale, digits)}
      {suffix}
    </>
  );
}
