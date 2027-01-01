#!/usr/bin/env node
// Generates everything that repeats the repository or the LikeC4 model (#2483, #2626, ADR-033):
//   src/facts.c4                                 counts, pins and images, from workspace/sdlc/model_facts.py
//   generated/mermaid/<view>.mmd                 one Mermaid file per view
//   github-page/lib/architecture-model.json      views and findings for GitHub Pages
//   <!-- likec4-view: <id> --> blocks            in the Markdown docs under docs/
//
// Usage (from architecture/likec4):  npm run generate   |   npm run generate:check
// --check writes nothing: exit 1 when a generated file is out of date, 2 when the model does not load.
// --no-facts leaves src/facts.c4 to the drift check, which has already read the repository.
import { spawnSync } from "node:child_process";
import { existsSync, mkdirSync, readFileSync, readdirSync, rmSync, writeFileSync } from "node:fs";
import path from "node:path";

import { collectFacts, renderFacts } from "./facts.mjs";
import { mergedRelationOrder, toMermaid } from "./mermaid.mjs";
import { MODEL_DIR as MODEL, REPO_ROOT as ROOT, parseModel, readModel } from "./source.mjs";

const MERMAID_DIR = path.join(MODEL, "generated", "mermaid");
const PAGES_DATA = path.join(ROOT, "github-page", "lib", "architecture-model.json");
const DOCS = path.join(ROOT, "docs");
const SKIP_DIRS = new Set(["000-archive", "openspec", "node_modules"]);
const BLOCK = /<!-- likec4-view: (\S+) -->\n```mermaid\n[\s\S]*?```\n<!-- \/likec4-view -->/g;

const MODEL_DOES_NOT_LOAD = 2;

const check = process.argv.includes("--check");
const drifted = [];

function emit(file, content) {
  const current = existsSync(file) ? readFileSync(file, "utf8") : null;
  if (current === content) return;
  if (check) {
    drifted.push(path.relative(ROOT, file));
    return;
  }
  mkdirSync(path.dirname(file), { recursive: true });
  writeFileSync(file, content);
  console.log(`wrote ${path.relative(ROOT, file)}`);
}

function text(value) {
  if (!value) return "";
  return typeof value === "string" ? value : (value.txt ?? value.md ?? "");
}

function stop(reason) {
  console.error(reason);
  process.exit(MODEL_DOES_NOT_LOAD);
}

async function loadModel() {
  if (!existsSync(path.join(MODEL, "node_modules", "likec4"))) {
    const installed = spawnSync("npm", ["ci", "--no-audit", "--no-fund"], { cwd: MODEL, encoding: "utf8" });
    if (installed.status !== 0) stop(`npm ci failed in architecture/likec4: ${installed.stderr || installed.error}`);
  }
  const { LikeC4 } = await import("likec4");
  const likec4 = await LikeC4.fromWorkspace(MODEL, { logger: false });
  if (likec4.hasErrors()) {
    likec4.printErrors();
    stop("the model has errors");
  }
  return likec4.computedModel();
}

/** The facts a view node shows. A host drawn as its only instance shows the host's. */
function factsReader() {
  const { elements } = parseModel(readModel(MODEL));
  const metadataOf = (id) => elements.get(id)?.metadata ?? {};
  return (node, drawn) => {
    const host = node.id.slice(0, node.id.lastIndexOf("."));
    const hostFacts = drawn.has(host) || !metadataOf(host).service ? {} : metadataOf(host);
    const { service, ...facts } = { ...hostFacts, ...metadataOf(node.id) };
    return Object.values(facts);
  };
}

function relationResolver(model) {
  const find = (id) => {
    try {
      return model.relationship(id);
    } catch {
      return null;
    }
  };
  return {
    title: (id) => find(id)?.title ?? null,
    // The relation drawn between the shallowest elements names a merged edge best.
    // Ties use source and target ids. LikeC4 relationship ids hash the checkout path.
    order: (ids) =>
      [...ids].sort((a, b) => {
        const ra = find(a);
        const rb = find(b);
        if (!ra || !rb) return String(a).localeCompare(String(b));
        return mergedRelationOrder(ra, rb);
      }),
  };
}

function viewsOf(model) {
  const resolver = relationResolver(model);
  const facts = factsReader();
  return [...model.views()].map((v) => {
    const view = v.$view;
    const drawn = new Set(view.nodes.map((node) => node.id));
    const edges = view.edges.map((e) => ({ ...e, relations: resolver.order(e.relations ?? []) }));
    return {
      id: view.id,
      title: view.title ?? view.id,
      description: text(view.description),
      type: view._type,
      mermaid: toMermaid({ ...view, edges }, { relationTitle: resolver.title, facts: (node) => facts(node, drawn) }),
    };
  });
}

function finding(item, kind, title) {
  const issue = item.links?.[0]?.url ?? "";
  // An open security item is published as its Issue number and state, nothing else.
  const description = item.tags.includes("security")
    ? `Issue #${issue.split("/").at(-1)}, open`
    : text(item.$element?.description ?? item.$relationship?.description ?? item.$node?.description);
  return { kind, id: item.id, title, description, issue };
}

function findingsOf(model) {
  const elements = [...model.elements()]
    .filter((e) => e.tags.includes("finding"))
    .map((e) => finding(e, "element", e.title));
  const relations = [...model.relationships()]
    .filter((r) => r.tags.includes("finding"))
    // LikeC4 relationship ids hash the source location, so they change with the checkout path; build a stable one.
    .map((r) => ({
      ...finding(r, "relationship", `${r.source.title} → ${r.target.title}: ${r.title}`),
      id: `${r.source.id} -> ${r.target.id}: ${r.title}`,
    }));
  const nodes = [...model.deployment.elements()]
    .filter((n) => n.tags.includes("finding"))
    .map((n) => finding(n, "deployment", n.title));
  return [...elements, ...relations, ...nodes];
}

function markdownFiles(dir) {
  return readdirSync(dir, { withFileTypes: true }).flatMap((entry) => {
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) return SKIP_DIRS.has(entry.name) ? [] : markdownFiles(full);
    return entry.name.endsWith(".md") ? [full] : [];
  });
}

function writeDocs(views) {
  const byId = new Map(views.map((v) => [v.id, v]));
  for (const file of markdownFiles(DOCS)) {
    const source = readFileSync(file, "utf8");
    if (!source.includes("<!-- likec4-view:")) continue;
    const updated = source.replace(BLOCK, (block, id) => {
      const view = byId.get(id);
      if (!view) throw new Error(`${path.relative(ROOT, file)} embeds unknown view '${id}'`);
      return `<!-- likec4-view: ${id} -->\n\`\`\`mermaid\n${view.mermaid}\`\`\`\n<!-- /likec4-view -->`;
    });
    emit(file, updated);
  }
}

function writeMermaid(views) {
  const expected = new Set(views.map((v) => `${v.id}.mmd`));
  if (existsSync(MERMAID_DIR)) {
    for (const name of readdirSync(MERMAID_DIR)) {
      if (expected.has(name)) continue;
      if (check) drifted.push(`stale ${name}`);
      else rmSync(path.join(MERMAID_DIR, name));
    }
  }
  for (const view of views) emit(path.join(MERMAID_DIR, `${view.id}.mmd`), view.mermaid);
}

if (!process.argv.includes("--no-facts")) {
  emit(path.join(MODEL, "src", "facts.c4"), renderFacts(collectFacts(ROOT), readModel(MODEL)));
}
const model = await loadModel();
const views = viewsOf(model);
const version = JSON.parse(readFileSync(path.join(MODEL, "package.json"), "utf8")).devDependencies.likec4;

writeMermaid(views);
emit(PAGES_DATA, JSON.stringify({ likec4: version, views, findings: findingsOf(model) }, null, 2) + "\n");
writeDocs(views);

if (drifted.length) {
  console.error(`Generated architecture files are out of date (run npm run generate):\n  ${drifted.join("\n  ")}`);
  process.exitCode = 1;
} else if (check) console.log(`${views.length} views in sync`);
