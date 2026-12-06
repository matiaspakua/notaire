#!/usr/bin/env node
// Builds the whole-architecture LikeC4 site into out/architecture (#2531).
// Hash routing: GitHub Pages serves only the root 404.html, so a deep link such as
// /notaire/architecture/view/prod/ would 404; #/view/prod/ always loads index.html.
import { execFileSync } from "node:child_process";
import { existsSync } from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const PAGE = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const MODEL = path.resolve(PAGE, "..", "architecture", "likec4");
const CLI = path.join(MODEL, "node_modules", ".bin", "likec4");
const OUT = path.join(PAGE, "out", "architecture");
const BASE = "/notaire/architecture/";

if (!existsSync(CLI)) {
  console.error(`likec4 is not installed: run \`npm ci\` in ${path.relative(PAGE, MODEL)}`);
  process.exit(1);
}
execFileSync(
  CLI,
  ["build", "--base", BASE, "--use-hash-history", "--title", "Arquitectura de Notaire", "-o", OUT, "."],
  { cwd: MODEL, stdio: "inherit" },
);
if (!existsSync(path.join(OUT, "index.html"))) {
  console.error("LikeC4 build produced no index.html");
  process.exit(1);
}
console.log(`architecture site: ${path.relative(PAGE, OUT)} (base ${BASE})`);
