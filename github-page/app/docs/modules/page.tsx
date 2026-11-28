import { MermaidDiagram } from "@/components/MermaidDiagram";
import { DOCS, MODULE_OWNERSHIP_CHART, MODULES, SATELLITES } from "@/lib/docs-content";
import { pageMetadata } from "@/lib/site";

export const metadata = pageMetadata("/docs/modules/");

export default function DocsModulesPage() {
  return (
    <div className="space-y-8">
      <header className="space-y-3">
        <h1 className="text-3xl font-semibold text-neutral-900" style={{ fontFamily: "var(--font-display)" }}>
          Module ownership
        </h1>
        <p className="text-neutral-600 max-w-3xl leading-relaxed">
          Folder ownership stays ADR-026. Extractions fleets (#2512 / #2515) live in their own
          repositories and are consumed as git submodules or pinned reusable workflows. Four-fleet
          sync:{" "}
          <a
            className="text-brand-700 underline decoration-brand-700/30 underline-offset-2 hover:decoration-current"
            href={`${DOCS}/300-development/MULTI-TEAM-CONTRACT.md`}
          >
            MULTI-TEAM-CONTRACT.md
          </a>
          . Owner umbrella{" "}
          <a
            className="text-brand-700 underline decoration-brand-700/30 underline-offset-2 hover:decoration-current"
            href="https://github.com/matiaspakua/notaire/issues/1445"
          >
            #1445
          </a>
          .
        </p>
        <div className="flex flex-wrap gap-x-4 gap-y-1 text-sm">
          <a
            className="text-brand-700 underline decoration-brand-700/30 underline-offset-2 hover:decoration-current"
            href={`${DOCS}/300-development/MODULE-OWNERSHIP.md`}
          >
            MODULE-OWNERSHIP.md →
          </a>
          <a
            className="text-brand-700 underline decoration-brand-700/30 underline-offset-2 hover:decoration-current"
            href={`${DOCS}/300-development/REPO-SPLIT-PLAN.md`}
          >
            REPO-SPLIT-PLAN.md →
          </a>
          <a
            className="text-brand-700 underline decoration-brand-700/30 underline-offset-2 hover:decoration-current"
            href={`${DOCS}/300-development/REPO-METRICS-BASELINE.md`}
          >
            REPO-METRICS-BASELINE.md →
          </a>
        </div>
      </header>

      <section className="space-y-3">
        <h2 className="text-lg font-semibold text-neutral-900">Satellite products</h2>
        <p className="text-sm text-neutral-600 max-w-3xl">
          Release tags pin the versions Notaire consumes. Workflow pins for QA use the commit SHA
          that the testing tag names.
        </p>
        <div className="overflow-x-auto rounded-2xl border border-neutral-200 bg-white" tabIndex={0} aria-label="Satellite products">
          <table className="min-w-full text-sm">
            <thead className="bg-neutral-50 text-left text-neutral-500">
              <tr>
                <th className="px-4 py-3 font-medium">Product</th>
                <th className="px-4 py-3 font-medium">Release tag</th>
                <th className="px-4 py-3 font-medium">How Notaire consumes it</th>
              </tr>
            </thead>
            <tbody>
              {SATELLITES.map((s) => (
                <tr key={s.name} className="border-t border-neutral-100">
                  <td className="px-4 py-3">
                    <a
                      className="font-mono text-xs text-brand-700 underline decoration-brand-700/30 underline-offset-2"
                      href={s.url}
                    >
                      {s.name}
                    </a>
                  </td>
                  <td className="px-4 py-3 font-mono text-xs text-neutral-700">{s.pin}</td>
                  <td className="px-4 py-3 text-neutral-600">{s.how}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>

      <section className="space-y-3">
        <h2 className="text-lg font-semibold text-neutral-900">Dependencies</h2>
        <MermaidDiagram chart={MODULE_OWNERSHIP_CHART} />
      </section>

      <section className="overflow-x-auto rounded-2xl border border-neutral-200 bg-white" tabIndex={0} aria-label="Scrollable table">
        <table className="min-w-full text-sm">
          <thead className="bg-neutral-50 text-left text-neutral-500">
            <tr>
              <th className="px-4 py-3 font-medium">Module</th>
              <th className="px-4 py-3 font-medium">Fleet</th>
              <th className="px-4 py-3 font-medium">Responsibility</th>
              <th className="px-4 py-3 font-medium">Verify</th>
            </tr>
          </thead>
          <tbody>
            {MODULES.map((m) => (
              <tr key={m.name} className="border-t border-neutral-100">
                <td className="px-4 py-3 font-mono text-xs text-neutral-900">{m.name}</td>
                <td className="px-4 py-3 text-neutral-600">{m.fleet}</td>
                <td className="px-4 py-3 text-neutral-700">{m.responsibility}</td>
                <td className="px-4 py-3 font-mono text-xs text-neutral-500">{m.verify}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </section>

      <pre className="rounded-xl bg-neutral-900 text-neutral-100 text-xs p-4 overflow-x-auto" tabIndex={0} aria-label="Module commands">{`python3 workspace/modules.py list
python3 workspace/modules.py verify --all`}</pre>
    </div>
  );
}
