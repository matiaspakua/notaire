#!/usr/bin/env node
// Exports every view to PNG. LikeC4 renders them in a browser.
// Usage, from architecture/likec4: node scripts/export-images.mjs png

import { execFileSync } from "node:child_process";
import { existsSync } from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const cli = path.join(root, "node_modules", ".bin", "likec4");
const kind = process.argv[2];

if (kind !== "png") {
  console.error("usage: node scripts/export-images.mjs png");
  console.error("likec4 1.60.0 exports png, jpg, json, drawio and markdown. It does not export SVG.");
  process.exit(2);
}
if (!existsSync(cli)) {
  console.error("likec4 is not installed. Run npm ci in architecture/likec4.");
  process.exit(1);
}

const out = path.join(root, "dist", kind);
execFileSync(cli, ["export", kind, "-o", out, "."], { cwd: root, stdio: "inherit" });
console.log(`exported to ${path.relative(root, out)}`);
