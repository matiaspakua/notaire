// One architecture model, in English, that shows what the code does (#2626).
import assert from "node:assert/strict";
import { spawnSync } from "node:child_process";
import { readdirSync, readFileSync, statSync } from "node:fs";
import path from "node:path";
import test from "node:test";

import { MODEL_DIR, REPO_ROOT, readReadme, readSrc, relations, viewBody, viewIds } from "./model-source.mjs";

const EARLIER_VIEW_IDS = [
  "index",
  "context",
  "containers",
  "backend",
  "frontend",
  "modManagement",
  "modPeople",
  "modDocuments",
  "modProtocol",
  "modMoney",
  "modReports",
  "modAuth",
  "security",
  "testing",
  "factory",
  "loginJwt",
  "createManagement",
  "archiveOnHold",
  "pdfReport",
  "intentLoop",
  "dev",
  "prod",
  "staging",
  "cloud",
  "observability",
  "delivery",
  "securityPipeline",
  "findings",
  "apiRequest",
  "loginMfa",
];

const REQUEST_VIEWS = ["security", "apiRequest", "createManagement", "archiveOnHold", "pdfReport"];

function java(relative) {
  return readFileSync(path.join(REPO_ROOT, relative), "utf8");
}

function dirs(relative) {
  const absolute = path.join(REPO_ROOT, relative);
  return readdirSync(absolute).filter((name) => statSync(path.join(absolute, name)).isDirectory());
}

function walkJava(relative) {
  const root = path.join(REPO_ROOT, relative);
  const files = [];
  const visit = (dir) => {
    for (const name of readdirSync(dir)) {
      const absolute = path.join(dir, name);
      if (statSync(absolute).isDirectory()) visit(absolute);
      else if (name.endsWith(".java")) files.push(absolute);
    }
  };
  visit(root);
  return files;
}

function entityCount(under) {
  return walkJava(under).filter((file) => readFileSync(file, "utf8").includes("@Entity")).length;
}

function pinOf(moduleName) {
  const yaml = readFileSync(path.join(REPO_ROOT, "workspace/modules.yaml"), "utf8");
  const block = yaml.split(`${moduleName}:`)[1] ?? "";
  const match = block.match(/@ ([0-9a-f]{7,40})/);
  assert.ok(match, `modules.yaml names no pin for ${moduleName}`);
  return match[1];
}

function requestOrder(source) {
  const steps = relations(source);
  const token = steps.findIndex((step) => /jwtFilter|token/i.test(`${step.source} ${step.target} ${step.title}`));
  const quota = steps.findIndex((step) => /rateLimit|quota|cupo/i.test(`${step.source} ${step.target} ${step.title}`));
  const module = steps.findIndex((step) => /moduleAuthz|module/i.test(`${step.source} ${step.target} ${step.title}`));
  const controller = steps.findIndex((step) => /Controller|inbound\.web/i.test(`${step.source} ${step.target}`));
  return { token, quota, module, controller, steps };
}

test("the model is valid and keeps the 30 earlier view ids", () => {
  const validated = spawnSync("npm", ["run", "validate"], { cwd: MODEL_DIR, encoding: "utf8" });
  assert.equal(validated.status, 0, validated.stdout + validated.stderr);
  const ids = new Set(viewIds());
  for (const id of EARLIER_VIEW_IDS) {
    assert.ok(ids.has(id), `missing earlier view id ${id}`);
  }
  assert.ok(ids.has("prodKubernetes"), "missing added view prodKubernetes");
});

test("N1 archive goes through the inbound port, not ManagementArchiveDebtService", () => {
  const controller = java(
    "backend-api/src/main/java/com/licensis/notaire/adapter/in/web/management/ManagementController.java",
  );
  assert.match(controller, /manageManagements\.archive/);
  const source = readSrc();
  assert.doesNotMatch(
    source,
    /managementController\s*->\s*[^\n]*archiveDebt/,
    "N1: ManagementController still calls archiveDebt",
  );
  const archive = viewBody("archiveOnHold");
  assert.match(archive, /manageManagements|slices\.management/, "N1: archiveOnHold skips the inbound port");
  assert.doesNotMatch(archive, /managementController\s*->\s*[^\n]*archiveDebt/, "N1: archiveOnHold still skips the port");
});

test("N2 ReportService implements GenerateReportsUseCase", () => {
  const report = java("backend-api/src/main/java/com/licensis/notaire/adapter/out/report/ReportService.java");
  assert.match(report, /class ReportService implements GenerateReportsUseCase/);
  const source = readSrc();
  const pdf = viewBody("pdfReport");
  assert.match(`${source}\n${pdf}`, /ReportService implements GenerateReportsUseCase|GenerateReportsUseCase.*ReportService/);
  assert.doesNotMatch(
    pdf,
    /reportController\s*->\s*[^\n]*slices\.report/,
    "N2: pdfReport still draws a use-case slice the code does not have",
  );
});

test("N3 SecurityAndCorsConfig is token, quota, module permission, controller", () => {
  const config = java("backend-api/src/main/java/com/licensis/notaire/config/SecurityAndCorsConfig.java");
  assert.match(config, /addFilterBefore\(jwtAuthenticationFilter/);
  assert.match(config, /addFilterAfter\(apiRateLimitFilter, JwtAuthenticationFilter/);
  assert.match(config, /addFilterAfter\(roleModuleAuthorizationFilter, ApiRateLimitFilter/);
  const backend = readFileSync(path.join(MODEL_DIR, "src/backend.c4"), "utf8");
  assert.doesNotMatch(backend, /rateLimit\s*->\s*inbound\.web/, "N3: the model still skips module permission");
  assert.match(backend, /jwtFilter\s*->\s*[^\n]*rateLimit/);
  assert.match(backend, /rateLimit\s*->\s*[^\n]*moduleAuthz/);
  assert.match(backend, /moduleAuthz\s*->\s*[^\n]*(inbound|Controller)/);
});

test("N4 the kit UI is framework/ai-sdlc/ui, not factory-dashboard", () => {
  const source = readSrc();
  assert.doesNotMatch(source, /factory-dashboard/, "N4: the model still names factory-dashboard");
  assert.match(source, /framework\/ai-sdlc\/ui/);
  assert.match(source, /aisdlc serve/);
});

test("N5 module pins come from workspace/modules.yaml", () => {
  const source = `${readSrc()}\n${readReadme()}`;
  const kit = pinOf("ai-sdlc-framework");
  const repolens = pinOf("repolens");
  assert.match(source, new RegExp(kit), `N5: the model does not show the kit pin ${kit}`);
  assert.match(source, new RegExp(repolens), `N5: the model does not show the RepoLens pin ${repolens}`);
  assert.doesNotMatch(source, /4e7e64c6|160aa82b/, "N5: the model still types a pin that modules.yaml does not have");
});

test("N6 e2e-swing is retired, not pending", () => {
  const landscape = readFileSync(path.join(MODEL_DIR, "src/landscape.c4"), "utf8");
  const swing = landscape.slice(landscape.indexOf("swing"));
  assert.doesNotMatch(swing, /#todo/, "N6: e2e-swing is still tagged todo");
  assert.match(swing, /retired|#811|retirad/i);
});

test("N7 both framework submodules are present and modelled", () => {
  const readme = readReadme();
  assert.doesNotMatch(readme, /no estuvieron disponibles|were not available|not available/i);
  assert.match(readme, /ai-sdlc/);
  assert.match(readme, /repolens/);
});

test("N8 entity and repository counts match the code", () => {
  const entities = entityCount("backend-api/src/main/java/com/licensis/notaire");
  const business = entityCount("backend-api/src/main/java/com/licensis/notaire/business");
  const repositories = readdirSync(path.join(REPO_ROOT, "backend-api/src/main/java/com/licensis/notaire/repository")).filter(
    (name) => name.endsWith(".java"),
  ).length;
  const source = readSrc();
  assert.match(source, new RegExp(`${entities}.*@Entity|@Entity.*${entities}`), `N8: model misses ${entities} @Entity`);
  assert.match(source, new RegExp(`${business}`), `N8: model misses ${business} entities in business`);
  assert.match(source, new RegExp(`${repositories}`), `N8: model misses ${repositories} repository files`);
  assert.doesNotMatch(source, /36 @Entity|36 Spring Data/, "N8: a stale typed count remains");
});

test("N9 four port files import web DTOs and the debt links to 2350", () => {
  const ports = [
    "application/port/in/workflow/QueryWorkflowTraceUseCase.java",
    "application/port/in/workflow/DocumentReentryUseCase.java",
    "application/port/in/document/QueryUpcomingExpirationsUseCase.java",
    "application/port/in/document/ExternalEntityDocumentUseCase.java",
  ];
  for (const relative of ports) {
    assert.match(java(`backend-api/src/main/java/com/licensis/notaire/${relative}`), /com\.licensis\.notaire\.dto/);
  }
  const source = readSrc();
  assert.match(source, /4 files|four files|4 archivos/i);
  assert.match(source, /issues\/2350/);
  assert.doesNotMatch(source, /40 files in 8 contexts|#2485/, "N9: the closed debt is still described as open");
});

test("N10 domain contexts are 21, with audit and item", () => {
  const contexts = dirs("backend-api/src/main/java/com/licensis/notaire/domain");
  assert.equal(contexts.length, 21);
  assert.ok(contexts.includes("audit") && contexts.includes("item"));
  const source = readSrc();
  assert.match(source, /21 contexts|21 contextos/);
  assert.doesNotMatch(source, /19 contexts with a p/, "N10: the model still says 19 domain contexts");
});

test("N11 persistence, web and use-case context counts match the code", () => {
  const persistence = dirs("backend-api/src/main/java/com/licensis/notaire/adapter/out/persistence").length;
  const web = dirs("backend-api/src/main/java/com/licensis/notaire/adapter/in/web").length;
  const usecase = dirs("backend-api/src/main/java/com/licensis/notaire/application/usecase").length;
  assert.equal(persistence, 25);
  assert.equal(web, 24);
  assert.equal(usecase, 24);
  const source = readSrc();
  assert.match(source, /25 persistence|25 contextos de persistencia|persistence.*25/i);
  assert.doesNotMatch(source, /24 persistence contexts/, "N11: persistence is still typed as 24");
});

test("N12 the suites live in notaire-testing and the fleet file counts 108 specs", () => {
  const fleet = JSON.parse(readFileSync(path.join(REPO_ROOT, "github-page/lib/testing-fleet-facts.json"), "utf8"));
  assert.equal(fleet.e2eSpecCount, 108);
  const source = readSrc();
  assert.match(source, /notaire-testing/);
  assert.match(source, /\b108\b/);
  assert.doesNotMatch(source, /107 specs in testing\/e2e/, "N12: delivery still counts a vendored suite");
});

test("N13 backend test classes are the count repo_facts.py reports", () => {
  const counted = walkJava("backend-api/src/test").filter((file) => file.endsWith("Test.java")).length;
  const source = readSrc();
  assert.match(source, new RegExp(`${counted} test classes|${counted} clases`), `N13: model misses ${counted}`);
  assert.doesNotMatch(source, /430 test classes/, "N13: the stale 430 count remains");
});

test("trust zones are areas, not steps of the request", () => {
  const security = readFileSync(path.join(MODEL_DIR, "src/security.c4"), "utf8");
  assert.doesNotMatch(security, /trust\.(browser|office|api|data)\s*->/, "a trust zone is still a step");
  assert.doesNotMatch(security, /->\s*trust\.(browser|office|api|data)/, "a trust zone is still a step");
});

test("pdfReport and archiveOnHold keep the BFF, the quota and the module permission", () => {
  for (const id of ["pdfReport", "archiveOnHold"]) {
    const body = viewBody(id);
    assert.match(body, /bff/i, `${id} skips the BFF`);
    assert.match(body, /rateLimit|quota|cupo/i, `${id} skips the quota`);
    assert.match(body, /moduleAuthz|module permission|módulo/i, `${id} skips the module permission`);
  }
});

test("loginMfa goes through UserController, which calls lockout and the MFA gate", () => {
  const controller = java("backend-api/src/main/java/com/licensis/notaire/adapter/in/web/user/UserController.java");
  assert.match(controller, /rejectWhenLocked/);
  assert.match(controller, /mfaGate/);
  const body = viewBody("loginMfa");
  assert.ok(body, "loginMfa is missing");
  assert.match(body, /userController/);
  assert.doesNotMatch(body, /bff\s*->\s*[^\n]*mfaGate/, "loginMfa still goes from the BFF to the MFA gate");
});

test("the R8 baseline is the generated line count, not 652", () => {
  const lines = readFileSync(
    path.join(REPO_ROOT, "backend-api/src/test/resources/architecture/legacy-dependents-baseline.txt"),
    "utf8",
  )
    .split("\n")
    .filter((line) => line.trim() && !line.startsWith("#")).length;
  assert.equal(lines, 460);
  const source = readSrc();
  assert.match(source, /\b460\b/);
  assert.doesNotMatch(source, /652-line|lists 652/);
});

test("a request passes token, quota, module permission, controller", () => {
  for (const id of REQUEST_VIEWS) {
    const body =
      id === "security"
        ? readFileSync(path.join(MODEL_DIR, "src/security.c4"), "utf8")
        : viewBody(id);
    assert.ok(body, `${id} is missing`);
    const order = requestOrder(body);
    assert.ok(order.token >= 0, `${id} has no token step`);
    assert.ok(order.quota > order.token, `${id} quota does not follow the token`);
    assert.ok(order.module > order.quota, `${id} module permission does not follow the quota`);
    assert.ok(order.controller > order.module, `${id} controller does not follow the module permission`);
  }
});

test("no trust zone is a step", () => {
  const security = viewBody("security") + readFileSync(path.join(MODEL_DIR, "src/security.c4"), "utf8");
  for (const zone of ["trust.browser", "trust.office", "trust.api", "trust.data"]) {
    assert.doesNotMatch(security, new RegExp(`${zone}\\s*->`));
    assert.doesNotMatch(security, new RegExp(`->\\s*${zone}`));
  }
});

test("observability and production show the real wiring", () => {
  const source = readSrc();
  const steps = relations(source);
  assert.ok(
    steps.some((step) => /promtail/i.test(step.source) && /loki/i.test(step.target)),
    "Promtail to Loki is missing",
  );
  assert.ok(
    steps.some((step) => /blackbox|probe/i.test(`${step.source} ${step.target} ${step.title}`)),
    "the blackbox probes are missing",
  );
  assert.ok(
    steps.some(
      (step) =>
        (/prometheus/i.test(step.source) && /otelCollector|collector/i.test(step.target)) ||
        (/otelCollector|collector/i.test(step.source) && /prometheus/i.test(step.target)),
    ),
    "Prometheus reading the collector is missing",
  );
  assert.match(source, /TLS ends in front of the proxy|TLS termina delante del proxy|TLS ending in front of the proxy/i);
  assert.ok(viewIds().includes("prodKubernetes"), "missing added view prodKubernetes");
  assert.match(source, /metrics and traces|métricas y trazas/i);
});
