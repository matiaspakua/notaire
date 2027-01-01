// Five environments: the view and the compose files or overlay name the same services (#2626).
import assert from "node:assert/strict";
import test from "node:test";

import * as drift from "./drift-check.mjs";
import { MODEL_DIR, REPO_ROOT, viewIds } from "./model-source.mjs";

const ENVIRONMENTS = ["dev", "cloud", "prod", "staging", "prodKubernetes"];
const CHANGES = ["added", "changed", "removed"];

test("the five views match their files", () => {
  assert.equal(typeof drift.checkEnvironments, "function", "drift-check.mjs must export checkEnvironments");
  const ids = new Set(viewIds());
  for (const id of ENVIRONMENTS) assert.ok(ids.has(id), `missing environment view ${id}`);
  const result = drift.checkEnvironments(REPO_ROOT, MODEL_DIR);
  assert.deepEqual(result.failed, [], result.failed.join("\n"));
  assert.equal(result.environments.length, 5);
});

test("added, changed and removed services fail by name", () => {
  assert.equal(typeof drift.checkEnvironments, "function", "drift-check.mjs must export checkEnvironments");
  for (const environment of ENVIRONMENTS) {
    for (const change of CHANGES) {
      const result = drift.checkEnvironments(REPO_ROOT, MODEL_DIR, {
        mutate: { environment, change, service: "invented-service" },
      });
      assert.ok(result.failed.length > 0, `${environment} ${change} did not fail`);
      const text = result.failed.join("\n");
      assert.match(text, new RegExp(environment));
      assert.match(text, /invented-service|service/);
    }
  }
});

test("an application image behind the product version fails", () => {
  assert.equal(typeof drift.checkEnvironments, "function", "drift-check.mjs must export checkEnvironments");
  const result = drift.checkEnvironments(REPO_ROOT, MODEL_DIR, {
    mutate: { environment: "prod", change: "changed", service: "backend", image: "ghcr.io/matiaspakua/notaire/backend:0.0.1" },
  });
  assert.ok(result.failed.length > 0);
  assert.match(result.failed.join("\n"), /prod/);
  assert.match(result.failed.join("\n"), /backend/);
});
