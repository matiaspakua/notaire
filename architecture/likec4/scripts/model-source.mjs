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

export function relations(source) {
  return [...source.matchAll(/([A-Za-z0-9_.]+)\s+(?:-\[[^\]]+\]-)?->\s+([A-Za-z0-9_.]+)\s+"([^"]*)"/g)].map(
    (match) => ({
      source: match[1],
      target: match[2],
      title: match[3],
    }),
  );
}
