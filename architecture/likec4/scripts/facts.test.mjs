// Generated counts and pins fail by name when they drift (#2626).
import assert from "node:assert/strict";
import { spawnSync } from "node:child_process";
import { mkdtempSync, readFileSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import path from "node:path";
import test from "node:test";

import * as drift from "./drift-check.mjs";
import { MODEL_DIR, REPO_ROOT } from "./model-source.mjs";

function factsFromRepo() {
  const ran = spawnSync("python3", ["workspace/sdlc/model_facts.py"], {
    cwd: REPO_ROOT,
    encoding: "utf8",
  });
  assert.equal(ran.status, 0, ran.stdout + ran.stderr);
  return JSON.parse(ran.stdout);
}

test("a stale count or pin fails by name", () => {
  assert.equal(typeof drift.checkFacts, "function", "drift-check.mjs must export checkFacts");
  const facts = factsFromRepo();
  const current = drift.checkFacts(REPO_ROOT, MODEL_DIR);
  assert.deepEqual(current.failed, [], current.failed.join("\n"));

  const scratch = mkdtempSync(path.join(tmpdir(), "nota16-facts-"));
  const stale = { ...facts, counts: { ...facts.counts, "Domain contexts": "0" } };
  writeFileSync(path.join(scratch, "facts.json"), JSON.stringify(stale));
  const failed = drift.checkFacts(REPO_ROOT, MODEL_DIR, { facts: stale });
  assert.ok(failed.failed.length > 0, "a stale count must fail");
  assert.match(failed.failed.join("\n"), /Domain contexts/);

  const pin = facts.pins["ai-sdlc-framework"];
  const stalePin = { ...facts, pins: { ...facts.pins, "ai-sdlc-framework": "deadbeef" } };
  const pinFailed = drift.checkFacts(REPO_ROOT, MODEL_DIR, { facts: stalePin });
  assert.ok(pinFailed.failed.length > 0, "a stale pin must fail");
  assert.match(pinFailed.failed.join("\n"), /ai-sdlc-framework|deadbeef|pin/);
  assert.ok(pin, "modules.yaml pin is present");
});

test("every generated fact is named when it is outdated", () => {
  assert.equal(typeof drift.checkFacts, "function", "drift-check.mjs must export checkFacts");
  const facts = factsFromRepo();
  for (const name of Object.keys(facts.counts)) {
    const stale = { ...facts, counts: { ...facts.counts, [name]: "outdated" } };
    const result = drift.checkFacts(REPO_ROOT, MODEL_DIR, { facts: stale });
    assert.match(result.failed.join("\n"), new RegExp(name.replace(/[.*+?^${}()|[\]\\]/g, "\\$&")));
  }
  for (const name of Object.keys(facts.pins)) {
    const stale = { ...facts, pins: { ...facts.pins, [name]: "outdated" } };
    const result = drift.checkFacts(REPO_ROOT, MODEL_DIR, { facts: stale });
    assert.match(result.failed.join("\n"), new RegExp(name.replace(/[.*+?^${}()|[\]\\]/g, "\\$&")));
  }
  const model = readFileSync(path.join(MODEL_DIR, "src/facts.c4"), "utf8");
  assert.match(model, /extend /);
});
