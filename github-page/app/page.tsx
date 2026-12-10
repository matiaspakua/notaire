import { HomeView } from "@/components/home/HomeView";
import { loadFactoryFacts } from "@/lib/ai-sdlc-facts";
import { factoryFlow } from "@/lib/diagram-flows";
import { fact, loadAbout } from "@/lib/about";
import { formatNumber } from "@/lib/format-number";
import { loadOutcomes } from "@/lib/outcomes";
import { migrations, openapi, services, testCounts, versions } from "@/lib/tech-facts";

const n = (x: number | null | undefined, locale: "en" | "es") =>
  x === null || x === undefined ? "—" : formatNumber(x, locale);

/**
 * The landing page. Numbers are read when the site is built. Copy is chosen in the browser.
 */
export default function Home() {
  const v = versions();
  const api = openapi();
  const tests = testCounts();
  const factory = loadFactoryFacts();
  const svc = services();
  const list = migrations();
  const out = loadOutcomes();
  const about = loadAbout();
  const role = fact("On this project");
  const f = factoryFlow();

  // Each row is built in both languages at build time: the "today" cell carries live counts (#2475).
  const beforeNow: { then: string; thenEs: string; now: string; nowEs: string }[] = [
    {
      then: "Java 1.6 Swing desktop monolith: UI, rules and SQL in one class",
      thenEs: "Monolito de escritorio Java 1.6 Swing: UI, reglas y SQL en una sola clase",
      now: `Spring Boot ${v.springBoot ?? "—"} on Java ${v.java ?? "—"}, ports and adapters`,
      nowEs: `Spring Boot ${v.springBoot ?? "—"} sobre Java ${v.java ?? "—"}, puertos y adaptadores`,
    },
    {
      then: "Swing forms",
      thenEs: "Formularios Swing",
      now: `Next.js ${v.next ?? "—"}, React ${v.react ?? "—"}, TypeScript`,
      nowEs: `Next.js ${v.next ?? "—"}, React ${v.react ?? "—"}, TypeScript`,
    },
    {
      then: "MySQL 5, schema not versioned",
      thenEs: "MySQL 5, esquema sin versionar",
      now: `PostgreSQL ${v.postgres ?? "—"}, ${n(list.length, "en")} Flyway migrations`,
      nowEs: `PostgreSQL ${v.postgres ?? "—"}, ${n(list.length, "es")} migraciones Flyway`,
    },
    {
      then: "none",
      thenEs: "ninguno",
      now: `${n(api?.paths, "en")} paths in a committed, CI-checked OpenAPI contract`,
      nowEs: `${n(api?.paths, "es")} rutas en un contrato OpenAPI versionado y verificado en CI`,
    },
    { then: "MD5", thenEs: "MD5", now: "BCrypt (V52)", nowEs: "BCrypt (V52)" },
    {
      then: "none",
      thenEs: "ninguno",
      now: `${n(tests.backend, "en")} JUnit classes, ${n(tests.frontend, "en")} Vitest files, ${n(tests.bruno, "en")} Bruno requests, ${n(tests.e2e, "en")} E2E specs`,
      nowEs: `${n(tests.backend, "es")} clases JUnit, ${n(tests.frontend, "es")} archivos Vitest, ${n(tests.bruno, "es")} requests de Bruno, ${n(tests.e2e, "es")} specs E2E`,
    },
    {
      then: "no containers, manual builds",
      thenEs: "sin contenedores, builds manuales",
      now: `Docker Compose, ${n(factory.workflows, "en")} GitHub Actions workflows, signed images`,
      nowEs: `Docker Compose, ${n(factory.workflows, "es")} workflows de GitHub Actions, imágenes firmadas`,
    },
  ];

  return (
    <HomeView
      model={{
        proof: [
          { key: "openspec", value: factory.archivedChanges, href: "/ai-sdlc/openspec/" },
          { key: "tests", value: tests.backend + tests.frontend, href: "/docs/testing/" },
          { key: "bruno", value: tests.bruno, href: "/docs/api/" },
          { key: "e2e", value: tests.e2e, href: "/docs/testing/" },
          { key: "adrs", value: factory.adrs, href: "/docs/architecture/" },
          { key: "skills", value: factory.skills, href: "/ai-sdlc/agents/" },
        ],
        workflows: factory.workflows,
        observability: svc.observability.length,
        before: beforeNow,
        flow: f,
        shots: [{ file: "dashboard" }, { file: "cases" }, { file: "administration" }, { file: "audit" }],
        outcomes: [
          { key: "median", value: out.lead_time_hours.median, kind: "hours" },
          { key: "p90", value: out.lead_time_hours.p90, kind: "hours" },
          { key: "week", value: out.throughput.median_per_week, kind: "count" },
          { key: "failure", value: out.change_failure.rate_pct, kind: "pct" },
          { key: "issues", value: out.issues_closed, kind: "count" },
          { key: "releases", value: out.releases.count, kind: "count" },
        ],
        outcomeWindow: out.window,
        doors: [
          { key: "product", href: "/product/", facts: [
            { en: `v${v.product ?? "—"}`, es: `v${v.product ?? "—"}` },
            { en: `${n(api?.paths, "en")} API paths`, es: `${n(api?.paths, "es")} rutas de API` },
            { en: `${n(list.length, "en")} migrations`, es: `${n(list.length, "es")} migraciones` },
          ] },
          { key: "docs", href: "/docs/", facts: [
            { en: `Java ${v.java ?? "—"}`, es: `Java ${v.java ?? "—"}` },
            { en: `Spring Boot ${v.springBoot ?? "—"}`, es: `Spring Boot ${v.springBoot ?? "—"}` },
            { en: `Next.js ${v.next ?? "—"}`, es: `Next.js ${v.next ?? "—"}` },
          ] },
          { key: "factory", href: "/ai-sdlc/", facts: [
            { en: `${n(factory.skills, "en")} skills`, es: `${n(factory.skills, "es")} skills` },
            { en: `${n(factory.agents, "en")} agents`, es: `${n(factory.agents, "es")} agentes` },
            { en: "RepoLens benches", es: "bancos de RepoLens" },
          ] },
          { key: "security", href: "/security/", facts: [
            { en: "STRIDE", es: "STRIDE" },
            { en: "local gates", es: "gates locales" },
            { en: "release scans", es: "escaneos de release" },
          ] },
        ],
        name: about.name,
        role: role?.value ?? "",
        contacts: about.facts.filter((x) => x.href).map((x) => ({ label: x.label, href: x.href as string })),
      }}
    />
  );
}
