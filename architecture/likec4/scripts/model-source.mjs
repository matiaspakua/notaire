// Shared readers for the architecture-model tests (#2626). Not production code.
import { readdirSync, readFileSync } from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

export const HERE = path.dirname(fileURLToPath(import.meta.url));
export const MODEL_DIR = path.resolve(HERE, "..");
export const REPO_ROOT = path.resolve(MODEL_DIR, "../..");
export const SRC = path.join(MODEL_DIR, "src");

export function readSrc() {
  return readdirSync(SRC)
    .filter((name) => name.endsWith(".c4"))
    .sort()
    .map((name) => readFileSync(path.join(SRC, name), "utf8"))
    .join("\n");
}

export function readReadme() {
  return readFileSync(path.join(MODEL_DIR, "README.md"), "utf8");
}

export function viewIds(source = readSrc()) {
  return [...source.matchAll(/^[ \t]*(?:dynamic view|deployment view|view) ([A-Za-z][A-Za-z0-9]*)/gm)].map(
    (match) => match[1],
  );
}

export function viewBody(id, source = readSrc()) {
  const start = source.search(new RegExp(`(?:dynamic view|deployment view|view) ${id}\\b`));
  if (start < 0) return "";
  const rest = source.slice(start);
  const next = rest.slice(1).search(/\n  (?:dynamic view|deployment view|view) /);
  return next < 0 ? rest : rest.slice(0, next + 1);
}

export function dynamicViewIds(source = readSrc()) {
  return [...source.matchAll(/^[ \t]*dynamic view (\w+)/gm)].map((match) => match[1]);
}

/** The arrows of a generated drawing, in order. An answer (`-->>`) is not a step of a request. */
export function drawnSteps(id) {
  const drawing = readFileSync(path.join(MODEL_DIR, "generated/mermaid", `${id}.mmd`), "utf8");
  const arrow = /^ +(\w+) (?:--|-\.) "(?:\d+\. )?([^"]*)" (?:-->|\.->) (\w+)$|^ +(\w+)->>(\w+): (.*)$/gm;
  return [...drawing.matchAll(arrow)].map((match) => ({
    source: match[1] ?? match[4],
    target: match[3] ?? match[5],
    title: match[2] ?? match[6],
  }));
}

/** One list of steps for each call that reaches the BFF from the browser. */
export function requestsIn(steps) {
  const starts = steps.flatMap((step, index) =>
    step.target.endsWith("_frontend_edge_bff") && !step.source.includes("_backend_") ? [index] : [],
  );
  return starts.map((start, index) => steps.slice(start, starts[index + 1]));
}
