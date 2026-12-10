export type NumberLocale = "en" | "es";

/** Grouping and decimal marks for a page locale. Spanish uses es-AR (`1.135`, `0,904`). */
export function formatNumber(value: number, locale: NumberLocale, maximumFractionDigits?: number): string {
  const tag = locale === "es" ? "es-AR" : "en-US";
  const options = maximumFractionDigits === undefined ? undefined : { maximumFractionDigits };
  return value.toLocaleString(tag, options);
}
