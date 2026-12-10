#!/usr/bin/env node
// Compara módulos (workspace/modules.yaml) y paquetes del código con las líneas
// `// trace: <ruta>` del modelo. Sale 1 si el código tiene algo que el modelo no nombra.
// Las rutas del modelo que no están en disco se informan y no fallan: cubren
// submódulos que este checkout no pudo clonar.

import { readdirSync, readFileSync, statSync } from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const HERE = path.dirname(fileURLToPath(import.meta.url));
export const MODEL_DIR = path.resolve(HERE, "..");
export const REPO_ROOT = path.resolve(MODEL_DIR, "../..");

const TRACE = /^[ \t]*\/\/ trace: (\S+)\s*$/gm;

const PACKAGE_ROOTS = [
  "backend-api/src/main/java/com/licensis/notaire/application/usecase",
  "backend-api/src/main/java/com/licensis/notaire/adapter/in/web",
  "frontend/src/core",
];

export const REQUIRED_VIEWS = [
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
];

export function tracesIn(source) {
  return [...source.matchAll(TRACE)].map((match) => match[1]);
}

export function viewIdsIn(source) {
  const ids = [];
  const view = /^[ \t]*(?:dynamic view|deployment view|view) ([A-Za-z][A-Za-z0-9]*)/gm;
  for (const match of source.matchAll(view)) ids.push(match[1]);
  return ids;
}

export function missingFromModel(source, required) {
  const present = new Set(tracesIn(source));
  return required.filter((item) => !present.has(item));
}

export function missingViews(source, required = REQUIRED_VIEWS) {
  const present = new Set(viewIdsIn(source));
  return required.filter((item) => !present.has(item));
}

function modulePaths(yaml) {
  const paths = [];
  for (const line of yaml.split("\n")) {
    const match = line.match(/^[ \t]+path:[ \t]+(\S+)\s*$/);
    if (match) paths.push(match[1]);
  }
  return paths;
}

function childDirs(root, relative) {
  const absolute = path.join(root, relative);
  try {
    if (!statSync(absolute).isDirectory()) return [];
  } catch {
    return [];
  }
  return readdirSync(absolute, { withFileTypes: true })
    .filter((entry) => entry.isDirectory())
    .map((entry) => path.posix.join(relative, entry.name))
    .sort();
}

export function requiredPaths(root) {
  const yaml = readFileSync(path.join(root, "workspace/modules.yaml"), "utf8");
  const packages = PACKAGE_ROOTS.flatMap((relative) => childDirs(root, relative));
  return [...new Set([...modulePaths(yaml), ...packages])].sort();
}

export function readModel(modelDir) {
  const src = path.join(modelDir, "src");
  return readdirSync(src)
    .filter((name) => name.endsWith(".c4"))
    .sort()
    .map((name) => readFileSync(path.join(src, name), "utf8"))
    .join("\n");
}

export function report(root = REPO_ROOT, modelDir = MODEL_DIR) {
  const source = readModel(modelDir);
  const required = requiredPaths(root);
  const missing = missingFromModel(source, required);
  const views = missingViews(source);
  const onDisk = new Set();
  for (const trace of tracesIn(source)) {
    try {
      statSync(path.join(root, trace));
      onDisk.add(trace);
    } catch {
      // submódulo no clonado, o una ruta que el modelo adelanta
    }
  }
  const unresolved = [...new Set(tracesIn(source))].filter((trace) => !onDisk.has(trace)).sort();
  return { missing, views, unresolved, requiredCount: required.length, traceCount: new Set(tracesIn(source)).size };
}

function main() {
  const result = report();
  console.log(`drift: ${result.traceCount} trazas, ${result.requiredCount} rutas exigidas por el código`);
  if (result.unresolved.length) {
    console.log("rutas del modelo que este checkout no tiene en disco:");
    for (const item of result.unresolved) console.log(`  ${item}`);
  }
  if (result.missing.length || result.views.length) {
    if (result.missing.length) {
      console.error("faltan en el modelo:");
      for (const item of result.missing) console.error(`  ${item}`);
    }
    if (result.views.length) {
      console.error("faltan vistas:");
      for (const item of result.views) console.error(`  ${item}`);
    }
    process.exit(1);
  }
  console.log("drift: el modelo nombra cada módulo y cada paquete exigido");
}

if (process.argv[1] && path.resolve(process.argv[1]) === fileURLToPath(import.meta.url)) {
  main();
}
