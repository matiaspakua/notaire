#!/usr/bin/env node
// Exporta cada vista a PNG o SVG. LikeC4 usa un navegador para el render.
// Uso, desde architecture/likec4: node scripts/export-images.mjs png|svg

import { execFileSync } from "node:child_process";
import { existsSync } from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const cli = path.join(root, "node_modules", ".bin", "likec4");
const kind = process.argv[2];

if (kind !== "png") {
  console.error("uso: node scripts/export-images.mjs png");
  console.error("likec4 1.60.0 exporta png, jpg, json, drawio y markdown. No exporta SVG.");
  process.exit(2);
}
if (!existsSync(cli)) {
  console.error("likec4 no está instalado. Corre npm ci en architecture/likec4.");
  process.exit(1);
}

const out = path.join(root, "dist", kind);
execFileSync(cli, ["export", kind, "-o", out, "."], { cwd: root, stdio: "inherit" });
console.log(`exportadas en ${path.relative(root, out)}`);
