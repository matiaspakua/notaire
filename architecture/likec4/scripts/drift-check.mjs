#!/usr/bin/env node
// One run that says whether the model is valid and still shows what the repository has: modules and
// packages, traces, facts, environments, generated copies and open findings (#2626). Exits 1 on any
// difference. What this checkout cannot verify is listed as not checked, never as passed.
import { spawnSync } from "node:child_process";
import { existsSync, readdirSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import path from "node:path";
import { fileURLToPath } from "node:url";

import { checkEnvironments, checkFacts, isAbsent } from "./facts.mjs";
import { checkFindings } from "./findings.mjs";
import { MODEL_DIR, REPO_ROOT, parseModel, readModel } from "./source.mjs";

export { checkEnvironments, checkFacts, MODEL_DIR, REPO_ROOT };

const GENERATE = path.join(MODEL_DIR, "scripts", "generate.mjs");
const PAGES_DATA = path.join(REPO_ROOT, "github-page", "lib", "architecture-model.json");
const NOT_CHECKED_FILE = path.join(process.env.TMPDIR || tmpdir(), "architecture-not-checked");
const COPIES_DRIFTED = 1;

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
  "prodKubernetes",
  "cloud",
];

export function tracesIn(source) {
  return parseModel(source).traces.map((trace) => trace.path);
}

function viewIdsIn(source) {
  const view = /^[ \t]*(?:dynamic view|deployment view|view) ([A-Za-z][A-Za-z0-9]*)/gm;
  return [...source.matchAll(view)].map((match) => match[1]);
}

export function missingFromModel(source, required) {
  const present = new Set(tracesIn(source));
  return required.filter((item) => !present.has(item));
}

export function missingViews(source, required = REQUIRED_VIEWS) {
  const present = new Set(viewIdsIn(source));
  return required.filter((item) => !present.has(item));
}

function readModules(root) {
  const yaml = readFileSync(path.join(root, "workspace/modules.yaml"), "utf8");
  return [...yaml.matchAll(/^[ \t]+path:[ \t]+(\S+)\s*$/gm)].map((match) => ({ path: match[1] }));
}

function childDirs(root, relative) {
  const absolute = path.join(root, relative);
  if (!existsSync(absolute)) return [];
  return readdirSync(absolute, { withFileTypes: true })
    .filter((entry) => entry.isDirectory())
    .map((entry) => path.posix.join(relative, entry.name));
}

export function report(root = REPO_ROOT, modelDir = MODEL_DIR) {
  const source = readModel(modelDir);
  const packages = PACKAGE_ROOTS.flatMap((relative) => childDirs(root, relative));
  const required = [...new Set([...readModules(root).map((module) => module.path), ...packages])].sort();
  return { missing: missingFromModel(source, required), views: missingViews(source) };
}

/**
 * Each trace is found, not checked (its module is absent or empty here) or failed (it points to nothing).
 * @param {{ source: string, root: string, modules: { path: string }[], present?: Set<string> }} input
 *   `present` replaces the disk: the modules this checkout has.
 */
export function checkTraces({ source, root, modules, present }) {
  const exists = (item) => present?.has(item) || existsSync(path.join(root, item));
  const absent = modules
    .map((module) => module.path)
    .filter((folder) => (present ? !present.has(folder) : isAbsent(root, folder)));
  const { traces } = parseModel(source);
  const result = { passed: [], notChecked: [], failed: [] };
  for (const trace of traces) {
    const line = `${trace.element ?? "the model"} traces ${trace.path}`;
    if (exists(trace.path)) result.passed.push(line);
    else if (absent.some((folder) => `${trace.path}/`.startsWith(`${folder}/`))) result.notChecked.push(line);
    else result.failed.push(`${line}, which does not exist`);
  }
  return { ...result, found: result.passed.length, total: traces.length };
}

/** Everything but the findings, which need the network. Loads LikeC4 once, in its own process. */
export function checkAll(root = REPO_ROOT, modelDir = MODEL_DIR) {
  const { missing, views } = report(root, modelDir);
  const generated = spawnSync(process.execPath, [GENERATE, "--check", "--no-facts"], { encoding: "utf8" });
  const output = (generated.stderr || generated.stdout || String(generated.error)).trim();
  const copiesDrifted = generated.status === COPIES_DRIFTED;
  const loads = generated.status === 0 || copiesDrifted;
  return {
    valid: { failed: loads ? [] : [`the model does not load: ${output}`] },
    copies: {
      failed: copiesDrifted ? [output] : [],
      notChecked: loads ? [] : ["generated copies: the model does not load"],
    },
    coverage: {
      failed: [
        ...missing.map((item) => `${item} is in the code and not in the model`),
        ...views.map((id) => `view ${id} is missing`),
      ],
    },
    traces: checkTraces({ source: readModel(modelDir), root, modules: readModules(root) }),
    facts: checkFacts(root, modelDir),
    environments: checkEnvironments(root, modelDir),
  };
}

async function main() {
  const { findings } = JSON.parse(readFileSync(PAGES_DATA, "utf8"));
  const pending = checkFindings({ findings });
  const results = { ...checkAll(), findings: await pending };
  const notChecked = Object.values(results).flatMap((result) => result.notChecked ?? []);

  for (const [name, { failed, notChecked: skipped = [] }] of Object.entries(results)) {
    const state = failed.length ? "FAILED" : skipped.length ? "not checked in full" : "ok";
    console.log(`architecture ${name}: ${state}`);
    for (const line of skipped) console.log(`  not checked: ${line}`);
    for (const line of failed) console.error(`  ${line}`);
  }
  // The preflight summary reads this file, so it lists these lines as skipped.
  if (notChecked.length) writeFileSync(NOT_CHECKED_FILE, `${notChecked.join("\n")}\n`);
  else rmSync(NOT_CHECKED_FILE, { force: true });
  if (Object.values(results).some(({ failed }) => failed.length)) process.exitCode = 1;
}

if (process.argv[1] && path.resolve(process.argv[1]) === fileURLToPath(import.meta.url)) {
  await main();
}
