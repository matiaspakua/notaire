// Reads the model's sources without LikeC4, so the checks that compare them with the repository run
// before anything is installed.
import { readdirSync, readFileSync } from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

export const MODEL_DIR = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
export const REPO_ROOT = path.resolve(MODEL_DIR, "../..");

export function readModel(modelDir) {
  const src = path.join(modelDir, "src");
  return readdirSync(src)
    .filter((name) => name.endsWith(".c4"))
    .sort()
    .map((name) => readFileSync(path.join(src, name), "utf8"))
    .join("\n");
}

const TRACE = /^\/\/ trace: (\S+)$/;
const ELEMENT = /^(\w+) = \w+/;
const DEPLOYMENT_NODE = /^(?:environment|network|host|pod) (\w+)/;
const EXTEND = /^extend ([\w.]+)/;
const METADATA = /^(\w+) '((?:[^'\\]|\\.)*)'$/;
const STRINGS = /"(?:[^"\\]|\\.)*"|'(?:[^'\\]|\\.)*'/g;

/**
 * Elements and deployment nodes by full name, with their metadata, and every trace with the element it
 * describes: the one that holds it or, for a trace above a declaration, the one declared next.
 */
export function parseModel(source) {
  const elements = new Map();
  const traces = [];
  const scopes = [];
  const waiting = [];
  const owner = () => scopes.findLast((scope) => scope.name)?.name;

  for (const raw of source.split("\n")) {
    const line = raw.trim();
    const trace = line.match(TRACE);
    if (trace) {
      const entry = { path: trace[1], element: owner() };
      traces.push(entry);
      if (!entry.element) waiting.push(entry);
      continue;
    }
    if (line.startsWith("//")) continue;

    const metadata = scopes.at(-1)?.metadata && line.match(METADATA);
    if (metadata) {
      elements.get(owner()).metadata[metadata[1]] = metadata[2];
      continue;
    }

    const extended = line.match(EXTEND);
    const declared = line.match(ELEMENT) ?? line.match(DEPLOYMENT_NODE);
    const name = extended?.[1] ?? (declared ? [owner(), declared[1]].filter(Boolean).join(".") : undefined);
    if (name && !elements.has(name)) elements.set(name, { metadata: {} });
    if (name) for (const entry of waiting.splice(0)) entry.element = name;

    const code = line.replace(STRINGS, "");
    const opened = code.split("{").length - code.split("}").length;
    if (opened > 0) scopes.push({ name, metadata: line.startsWith("metadata") });
    if (opened < 0) scopes.pop();
  }
  return { elements, traces };
}
