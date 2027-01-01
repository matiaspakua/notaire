// A closed finding fails; no network is not checked (#2626).
import assert from "node:assert/strict";
import { existsSync } from "node:fs";
import path from "node:path";
import test from "node:test";
import { fileURLToPath } from "node:url";

const HERE = path.dirname(fileURLToPath(import.meta.url));

function fakeFetch(status, body = {}) {
  return async (url) => {
    assert.match(String(url), /^https:\/\/api\.github\.com\/repos\/matiaspakua\/notaire\/issues\/\d+$/);
    if (status === "timeout") {
      const error = new Error("timeout");
      error.name = "TimeoutError";
      throw error;
    }
    return {
      ok: status >= 200 && status < 300,
      status,
      json: async () => body,
    };
  };
}

test("closed fails, no network is not checked", async () => {
  assert.ok(existsSync(path.join(HERE, "findings.mjs")), "findings.mjs is missing");
  const findings = await import("./findings.mjs");
  assert.equal(typeof findings.checkFindings, "function", "findings.mjs must export checkFindings");

  const open = await findings.checkFindings({
    findings: [{ id: "ruleset", issue: 2490 }],
    fetch: fakeFetch(200, { state: "open", number: 2490 }),
  });
  assert.deepEqual(open.failed, []);
  assert.deepEqual(open.notChecked, []);

  const closed = await findings.checkFindings({
    findings: [{ id: "legacy-dto", issue: 2485 }],
    fetch: fakeFetch(200, { state: "closed", number: 2485 }),
  });
  assert.ok(closed.failed.length > 0);
  assert.match(closed.failed.join("\n"), /2485/);
  assert.match(closed.failed.join("\n"), /legacy-dto|closed/);

  for (const status of [403, 404, "timeout"]) {
    const result = await findings.checkFindings({
      findings: [{ id: "ruleset", issue: 2490 }],
      fetch: fakeFetch(status),
    });
    assert.deepEqual(result.failed, [], `${status} must not fail`);
    assert.ok(result.notChecked.length > 0, `${status} must be not checked`);
    assert.equal(result.passed?.length ?? 0, 0, `${status} must never count as passed`);
  }
});
