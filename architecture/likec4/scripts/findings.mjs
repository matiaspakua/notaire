// A finding the model still shows must be an open Issue (#2626). GitHub is read without a token, and only the
// Issue's number leaves the model.
const ISSUES = "https://api.github.com/repos/matiaspakua/notaire/issues/";
const LIMIT_MS = 3000;

async function stateOf(number, fetch) {
  try {
    const answer = await fetch(`${ISSUES}${number}`, { signal: AbortSignal.timeout(LIMIT_MS) });
    return answer.ok ? (await answer.json()).state : `GitHub answered ${answer.status}`;
  } catch (error) {
    return `GitHub not reachable (${error.name})`;
  }
}

/** @param {{ findings: { id: string, issue: string | number }[], fetch?: typeof globalThis.fetch }} input */
export async function checkFindings({ findings, fetch = globalThis.fetch }) {
  const idsByIssue = new Map();
  for (const { id, issue } of findings) {
    const number = String(issue).match(/\d+$/)?.[0];
    idsByIssue.set(number, [...(idsByIssue.get(number) ?? []), id]);
  }
  const result = { failed: [], notChecked: [], passed: [] };
  await Promise.all(
    [...idsByIssue].map(async ([number, ids]) => {
      const named = `#${number} (${ids.join(", ")})`;
      if (!number) {
        result.failed.push(`a finding without an Issue: ${ids.join(", ")}`);
        return;
      }
      const state = await stateOf(number, fetch);
      if (state === "open") result.passed.push(named);
      else if (state === "closed") result.failed.push(`${named} is closed: take its finding out of the model`);
      else result.notChecked.push(`finding ${named}: ${state}`);
    }),
  );
  return result;
}
