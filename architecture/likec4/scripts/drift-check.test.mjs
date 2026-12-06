import assert from "node:assert/strict";
import test from "node:test";

import { missingFromModel, missingViews, report, REQUIRED_VIEWS, tracesIn } from "./drift-check.mjs";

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
