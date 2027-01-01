import assert from "node:assert/strict";
import test from "node:test";

import * as drift from "./drift-check.mjs";
import { missingFromModel, missingViews, report, REQUIRED_VIEWS, tracesIn } from "./drift-check.mjs";

import "./model.test.mjs";
import "./facts.test.mjs";
import "./environments.test.mjs";
import "./generate.test.mjs";
import "./findings.test.mjs";

test("una ruta que el modelo no traza se informa", () => {
  const source = "// trace: frontend/src/core/auth\n";
  assert.deepEqual(missingFromModel(source, ["frontend/src/core/auth", "frontend/src/core/payment"]), [
    "frontend/src/core/payment",
  ]);
});

test("una traza indentada cuenta", () => {
  const source = "  // trace: backend-api\n";
  assert.deepEqual(missingFromModel(source, ["backend-api"]), []);
});

test("el modelo del repositorio cubre módulos, paquetes y las vistas pedidas", () => {
  const result = report();
  assert.deepEqual(result.missing, []);
  assert.deepEqual(result.views, []);
  for (const id of REQUIRED_VIEWS) {
    assert.equal(result.views.includes(id), false);
  }
});

test("una vista que falta se informa", () => {
  assert.deepEqual(missingViews("view index {\n}\n", ["index", "context"]), ["context"]);
});

test("una traza a un directorio ausente se informa y no es un faltante del modelo", () => {
  const source = "// trace: framework/ai-sdlc/factory-dashboard\n// trace: backend-api\n";
  assert.deepEqual(missingFromModel(source, ["backend-api"]), []);
  const onDisk = new Set(["backend-api"]);
  const unresolved = [...new Set(tracesIn(source))].filter((item) => !onDisk.has(item));
  assert.deepEqual(unresolved, ["framework/ai-sdlc/factory-dashboard"]);
});

test("a trace to nothing names the element and the path", () => {
  assert.equal(typeof drift.checkTraces, "function", "drift-check.mjs must export checkTraces");
  const result = drift.checkTraces({
    source: 'archiveDebt = component "Archive" {\n  // trace: backend-api/does-not-exist\n}\n',
    root: "/tmp/nota16-empty-root",
    modules: [],
  });
  assert.ok(result.failed.length > 0);
  assert.match(result.failed.join("\n"), /archiveDebt|Archive/);
  assert.match(result.failed.join("\n"), /backend-api\/does-not-exist/);
});

test("an absent module is not checked", () => {
  assert.equal(typeof drift.checkTraces, "function", "drift-check.mjs must export checkTraces");
  const result = drift.checkTraces({
    source: "// trace: infra/observability/docker-compose.yml\n// trace: backend-api\n",
    root: "/tmp/nota16-empty-root",
    modules: [{ path: "infra" }, { path: "backend-api" }],
    present: new Set(["backend-api"]),
  });
  assert.equal(result.found + result.notChecked.length + result.failed.length, result.total);
  assert.ok(result.notChecked.some((line) => String(line).includes("infra")));
  assert.equal(
    result.passed?.some((line) => String(line).includes("infra")),
    false,
    "what is not checked is never counted as passed",
  );
});

test("one run checks validity, copies and traces", () => {
  assert.equal(typeof drift.checkAll, "function", "drift-check.mjs must export checkAll");
  const result = drift.checkAll();
  assert.ok("valid" in result);
  assert.ok("copies" in result);
  assert.ok("traces" in result);
});
