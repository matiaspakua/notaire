// One architecture model, in English, that shows what the code does (#2626).
import assert from "node:assert/strict";
import { spawnSync } from "node:child_process";
import { readdirSync, readFileSync, statSync } from "node:fs";
import path from "node:path";
import test from "node:test";

import {
  MODEL_DIR,
  REPO_ROOT,
  drawnSteps,
  dynamicViewIds,
  readReadme,
  readSrc,
  requestsIn,
  viewBody,
  viewIds,
} from "./model-source.mjs";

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

const REQUEST_PATH = [
  /_frontend_edge_bff$/,
  /_security_jwtFilter$/,
  /_security_rateLimit$/,
  /_security_moduleAuthz$/,
  /_backend_inbound_/,
];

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

// The paths SecurityAndCorsConfig opens to everybody: login, second factor and logout.
function publicPaths() {
  const config = java("backend-api/src/main/java/com/licensis/notaire/config/SecurityAndCorsConfig.java");
  return [...config.matchAll(/requestMatchers\(HttpMethod\.POST, "([^"]+)"\)\.permitAll/g)].map((match) => match[1]);
}

function isPublic(request) {
  const called = request[0].title.match(/^POST (\S+)/)?.[1];
  return publicPaths().includes(called);
}

function followsRequestPath(request) {
  return REQUEST_PATH.every((stop, index) => stop.test(request[index]?.target ?? ""));
}

test("the model is valid and keeps the 30 earlier view ids", () => {
  const likec4 = path.join(MODEL_DIR, "node_modules", ".bin", "likec4");
  const validated = spawnSync(likec4, ["validate", "."], { cwd: MODEL_DIR, encoding: "utf8" });
  const detail = [validated.stdout, validated.stderr, validated.error?.message].filter(Boolean).join("\n");
  assert.equal(validated.status, 0, detail);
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
  assert.equal(lines, 457);
  const source = readSrc();
  assert.match(source, /\b457\b/);
  assert.doesNotMatch(source, /652-line|lists 652/);
});

test("a request passes token, quota, module permission, controller", () => {
  const checked = {};
  for (const id of dynamicViewIds()) {
    const requests = requestsIn(drawnSteps(id)).filter((request) => !isPublic(request));
    requests.forEach((request, index) => {
      const drawn = request.map((step) => step.target).join(" -> ");
      assert.ok(followsRequestPath(request), `${id}, request ${index + 1} skips a control: ${drawn}`);
    });
    if (requests.length > 0) checked[id] = requests.length;
  }
  assert.deepEqual(checked, { apiRequest: 1, createManagement: 1, archiveOnHold: 3, pdfReport: 1 });
});

test("a request that skips any one control is found, also after a complete one", () => {
  const complete = ["n_frontend_edge_bff", "n_security_jwtFilter", "n_security_rateLimit", "n_security_moduleAuthz", "n_backend_inbound_web"];
  const steps = (targets) => targets.map((target) => ({ source: "clerk", target, title: "" }));
  assert.deepEqual(requestsIn(steps([...complete, ...complete])).map(followsRequestPath), [true, true]);
  for (let skipped = 1; skipped < complete.length; skipped += 1) {
    const broken = complete.filter((_, index) => index !== skipped);
    assert.deepEqual(requestsIn(steps([...complete, ...broken])).map(followsRequestPath), [true, false]);
  }
});

test("the security view draws the request path, and only the public login goes around it", () => {
  const steps = drawnSteps("security");
  for (let stop = 1; stop < REQUEST_PATH.length; stop += 1) {
    const [from, to] = [REQUEST_PATH[stop - 1], REQUEST_PATH[stop]];
    assert.ok(steps.some((step) => from.test(step.source) && to.test(step.target)), `security misses ${from} to ${to}`);
  }
  const around = steps.filter((step) => /_backend_inbound_/.test(step.target) && !/_moduleAuthz$/.test(step.source));
  for (const step of around) {
    assert.match(step.target, /_userController$/);
    assert.match(step.title, /^Login/);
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
  const steps = drawnSteps("observability");
  const draws = (from, to) => steps.some((step) => step.source.endsWith(from) && step.target.endsWith(to));
  assert.ok(draws("_promtail", "_loki"), "Promtail to Loki is missing");
  assert.ok(draws("_prometheus", "_blackbox"), "Prometheus asking for the probes is missing");
  assert.ok(draws("_blackbox", "_backend"), "the probe of the backend is missing");
  assert.ok(draws("_blackbox", "_frontend"), "the probe of the frontend is missing");
  assert.ok(draws("_prometheus", "_otelCollector"), "Prometheus reading the collector is missing");
  assert.ok(
    steps.some((step) => step.target.endsWith("_otelCollector") && /metrics and traces/.test(step.title)),
    "the backend sending metrics and traces is missing",
  );

  const published = JSON.parse(readFileSync(path.join(REPO_ROOT, "github-page/lib/architecture-model.json"), "utf8"));
  const production = published.views.filter((view) => /^Deployment: production/.test(view.title));
  assert.deepEqual(production.map((view) => view.id).sort(), ["prod", "prodKubernetes"]);
  for (const { id, description, mermaid } of production) {
    assert.match(description, /TLS ends in front of the proxy/, `${id}: the description does not say where TLS ends`);
    const proxy = mermaid.split("\n").filter((line) => /proxy(Host|Pod)\w*\["/.test(line)).join("\n");
    assert.match(proxy, /TLS ends in front of the proxy/, `${id}: the drawn proxy does not say where TLS ends`);
  }
});
