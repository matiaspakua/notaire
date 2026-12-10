"use client";

import type { ReactNode } from "react";
import { Es } from "@/components/site/Es";
import { usePreferences } from "@/components/site/Preferences";
import { formatNumber } from "@/lib/format-number";
import { tr } from "@/lib/i18n/es";
import "@/lib/i18n/strings";
import { type DeliveryMetrics, hoursText, pctText } from "@/lib/outcomes";

type Metric = { id: string; label: string; value: ReactNode; detail: ReactNode; method: string; reason?: string };

function metrics(d: DeliveryMetrics, locale: "en" | "es"): Metric[] {
  const lead = d.lead_time_hours;
  const restore = d.restore_main_hours;
  const ci = d.first_push_ci;
  const hours = (h: number | null) => hoursText(h, locale);
  const pct = (p: number | null) => pctText(p, locale);
  const n = (v: number) => formatNumber(v, locale);
  const text = (s: string) => tr(locale, s);
  return [
    {
      id: "lead",
      label: "PR lead time",
      value: `${hours(lead.median)} ${text("median")}`,
      detail: `${text("p90")} ${hours(lead.p90)} · ${n(lead.n)} ${text("merged PRs")}`,
      method: text(d.method.lead_time),
    },
    {
      id: "throughput",
      label: "Throughput",
      value: `${d.throughput.median_per_week === null ? "n/a" : n(d.throughput.median_per_week)} ${text("PRs / week")}`,
      detail: `${text("median over")} ${n(d.throughput.weeks)} ${text("weeks")} · ${n(d.throughput.merged_prs)} ${text("merged")}, ${n(d.throughput.bot_prs_excluded)} ${text("bot PRs excluded")}`,
      method: text(d.method.throughput),
    },
    {
      id: "cfr",
      label: "Change-failure proxy",
      value: pct(d.change_failure.rate_pct),
      detail: `${n(d.change_failure.failure_prs)} ${text("revert or hotfix PRs of")} ${n(d.change_failure.merged_prs)}${d.change_failure.examples.length ? ` (${d.change_failure.examples.join(", ")})` : ""}`,
      method: text(d.method.change_failure),
    },
    restore.available
      ? {
          id: "restore",
          label: "Time to restore main",
          value: `${hours(restore.median)} ${text("median")}`,
          detail: `${text("p90")} ${hours(restore.p90)} · ${n(restore.red_episodes)} ${text("red episodes in")} ${n(restore.main_runs)} ${text("runs")}`,
          method: text(d.method.restore_main),
        }
      : { id: "restore", label: "Time to restore main", value: text("not available"), detail: null, method: text(d.method.restore_main), reason: restore.reason ? text(restore.reason) : undefined },
    ci.available
      ? {
          id: "first-push",
          label: "First-push CI pass rate",
          value: pct(ci.rate_pct),
          detail: `${n(ci.passed)} ${text("of")} ${n(ci.judged)} ${text("PRs passed CI on their first run")}`,
          method: text(d.method.first_push_ci),
        }
      : { id: "first-push", label: "First-push CI pass rate", value: text("not available"), detail: null, method: text(d.method.first_push_ci), reason: ci.reason ? text(ci.reason) : undefined },
    {
      id: "issues",
      label: "Issues closed",
      value: n(d.issues_closed),
      detail: "closed as completed",
      method: text(d.method.issues_closed),
    },
    {
      id: "releases",
      label: "Releases",
      value: String(d.releases.count),
      detail: d.releases.tags.length ? `${text("latest")} ${d.releases.tags[d.releases.tags.length - 1].tag}` : text("none in the window"),
      method: text(d.method.releases),
    },
  ];
}

/**
 * Delivery outcomes (#1985): each value from the snapshot, next to how it was computed and the
 * window it covers. A metric the GitHub data cannot support says so and why.
 */
export function OutcomesSection({ data }: { data: DeliveryMetrics }) {
  const { locale } = usePreferences();
  const list = metrics(data, locale);
  return (
    <Es>
    <section aria-labelledby="outcomes">
      <h2 id="outcomes" className="mb-4 mt-16 font-display text-2xl font-semibold tracking-tight text-slate-900 text-balance sm:text-3xl">
        Delivery outcomes
      </h2>
      <p className="max-w-[65ch] leading-relaxed text-slate-700">
        From the GitHub API for <span className="font-semibold">{data.window.from}</span> to{" "}
        <span className="font-semibold">{data.window.to}</span> ({data.window.days} days), generated{" "}
        {data.generated_at.slice(0, 10)} by <code className="font-mono text-[13px]">{data.generated_by}</code>.
      </p>
      <div className="mt-4 grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-3">
        {list.map((m) => (
          <div key={m.id} role="group" aria-labelledby={`outcome-${m.id}`} className="rounded-2xl border border-slate-200 bg-white p-5 shadow-[var(--shadow-card)]">
            <p id={`outcome-${m.id}`} className="text-xs font-medium uppercase tracking-wider text-slate-600">{m.label}</p>
            <p className={`mt-1 font-display font-semibold tabular-nums ${m.reason ? "text-xl text-slate-600" : "text-3xl text-slate-900"}`}>{m.value}</p>
            {m.detail && <p className="mt-1 text-sm text-slate-700">{m.detail}</p>}
            {m.reason && <p className="mt-1 text-sm text-slate-700">{m.reason}</p>}
            <details className="mt-3 text-xs text-slate-600">
              <summary className="cursor-pointer font-medium text-slate-700">How it is computed</summary>
              <p className="mt-1 leading-relaxed">{m.method}</p>
            </details>
          </div>
        ))}
      </div>
    </section>
    </Es>
  );
}
