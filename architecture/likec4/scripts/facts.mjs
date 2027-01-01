// The counts, pins and images the model repeats from the repository. `npm run generate` writes them to
// src/facts.c4 and the drift check compares them, so nobody types one (#2626).
import { spawnSync } from "node:child_process";
import { existsSync, readdirSync, readFileSync } from "node:fs";
import path from "node:path";

import { parseModel, readModel } from "./source.mjs";

export const ENVIRONMENTS = ["dev", "cloud", "prod", "staging", "prodKubernetes"];
const PRODUCT_IMAGES = "ghcr.io/matiaspakua/notaire/";

// Fact name -> the element that shows it, and its words there.
const COUNTS = {
  "Application files that import web DTOs": ["notaire.backend.application.legacyDtoPorts", (n) => `${n} files import web DTOs`],
  "Backend test classes": ["delivery.tests.unit", (n) => `${n} test classes`],
  "Bruno requests": ["delivery.tests.bruno", (n) => `${n} requests`],
  "Domain contexts": ["notaire.backend.domain.model", (n) => `${n} contexts`],
  Entities: ["notaire.backend.outbound.legacyJpa", (n) => `${n} @Entity classes`],
  "Entities in business": ["notaire.backend.outbound.legacyJpa", (n) => `${n} of them in business`],
  "Flyway version": ["notaire.database", (version) => `Flyway ${version}`],
  "Frontend Vitest files": ["delivery.tests.vitest", (n) => `${n} test files`],
  "Frontend contexts": ["notaire.frontend.core", (n) => `${n} contexts`],
  "Hexagon baseline lines": ["delivery.gates.boundaries", (n) => `${n} lines in the hexagon baseline`],
  "Persistence contexts": ["notaire.backend.outbound.persistence", (n) => `${n} persistence contexts`],
  "Playwright specs": ["notaireTesting.e2e", (n) => `${n} specs`],
  "R8 baseline lines": ["delivery.gates.boundaries", (n) => `${n} lines in the R8 baseline`],
  "Repository files": ["notaire.backend.outbound.legacyJpa", (n) => `${n} repository files`],
  "Use-case contexts": ["notaire.backend.application.slices", (n) => `${n} contexts`],
  "Web contexts": ["notaire.backend.inbound.web", (n) => `${n} contexts`],
};
const PINS = { "ai-sdlc-framework": "aiSdlc", repolens: "repolens" };

const collected = new Map();

export function collectFacts(root) {
  if (!collected.has(root)) {
    const ran = spawnSync("python3", [path.join(root, "workspace/sdlc/model_facts.py")], { cwd: root, encoding: "utf8" });
    if (ran.status !== 0) throw new Error(`workspace/sdlc/model_facts.py failed: ${ran.stderr || ran.error}`);
    collected.set(root, JSON.parse(ran.stdout));
  }
  return collected.get(root);
}

const metadataKey = (name) => name.toLowerCase().replace(/[^a-z0-9]+/g, "_");

export function isAbsent(root, folder) {
  const absolute = path.join(root, folder);
  return !existsSync(absolute) || readdirSync(absolute).length === 0;
}

/** Every count and pin as {name, element, key, value}; value is null when this checkout cannot give it. */
function expectedFacts({ counts, pins }) {
  const unknown = Object.keys(counts).filter((name) => !COUNTS[name]);
  const unplaced = Object.keys(pins).filter((name) => !PINS[name]);
  if (unknown.length || unplaced.length) throw new Error(`facts without a place in the model: ${[...unknown, ...unplaced]}`);
  return [
    ...Object.entries(counts).map(([name, value]) => {
      const [element, words] = COUNTS[name];
      return { name, element, key: metadataKey(name), value: value === null ? null : words(value) };
    }),
    ...Object.entries(pins).map(([name, sha]) => ({ name, element: PINS[name], key: "pin", value: `@ ${sha}` })),
  ];
}

// An application image changes at every release: the model names it, and its tag is the product version.
function shownImage(image, product) {
  return image.startsWith(PRODUCT_IMAGES) && image.endsWith(`:${product}`)
    ? `${image.slice(0, image.lastIndexOf(":"))}, product version`
    : image;
}

function servicesOf(elements, environment) {
  return [...elements]
    .filter(([name, { metadata }]) => name.startsWith(`${environment}.`) && metadata.service)
    .map(([name, { metadata }]) => ({ name, ...metadata }));
}

function block(section, entries) {
  const lines = [...entries.keys()].sort().flatMap((name) => [
    `  extend ${name} {`,
    "    metadata {",
    ...Object.entries(entries.get(name)).sort().map(([key, value]) => `      ${key} '${value}'`),
    "    }",
    "  }",
  ]);
  return [`${section} {`, ...lines, "}"].join("\n");
}

/** src/facts.c4. What this checkout cannot give keeps its committed value. */
export function renderFacts(facts, source) {
  const { elements } = parseModel(source);
  const model = new Map();
  for (const { element, key, value } of expectedFacts(facts)) {
    const shown = value ?? elements.get(element)?.metadata[key];
    if (shown) model.set(element, { ...model.get(element), [key]: shown });
  }
  const deployment = new Map();
  for (const environment of ENVIRONMENTS) {
    const images = new Map(facts.environments[environment]?.map(({ service, image }) => [service, image]));
    for (const { name, service, image } of servicesOf(elements, environment)) {
      const shown = images.has(service) ? shownImage(images.get(service), facts.product) : image;
      if (shown) deployment.set(name, { image: shown });
    }
  }
  return [
    "// Generated by `npm run generate` from workspace/sdlc/model_facts.py. Do not edit.",
    block("model", model),
    block("deployment", deployment),
    "",
  ].join("\n");
}

export function checkFacts(root, modelDir, { facts = collectFacts(root) } = {}) {
  const source = readModel(modelDir);
  const { elements } = parseModel(source);
  const result = { failed: [], notChecked: [], passed: [] };
  for (const { name, element, key, value } of expectedFacts(facts)) {
    const shown = elements.get(element)?.metadata[key];
    if (value === null) result.notChecked.push(`${name}: its folder is not in this checkout`);
    else if (shown === value) result.passed.push(name);
    else result.failed.push(`${name}: ${element} shows '${shown}' and the repository has '${value}' (run npm run generate)`);
  }
  const file = path.join(modelDir, "src/facts.c4");
  if (!result.failed.length && (!existsSync(file) || readFileSync(file, "utf8") !== renderFacts(facts, source))) {
    result.failed.push("src/facts.c4 is not what npm run generate writes");
  }
  return result;
}

function withMutation(services, { change, service, image = "invented/image:1" }) {
  const others = services.filter((entry) => entry.service !== service);
  return change === "removed" ? others : [...others, { service, image }];
}

/** Compares each environment of the model with its compose files or overlay, service by service. */
export function checkEnvironments(root, modelDir, { mutate } = {}) {
  const facts = collectFacts(root);
  const { elements } = parseModel(readModel(modelDir));
  const result = { failed: [], notChecked: [], passed: [], environments: ENVIRONMENTS };
  for (const environment of ENVIRONMENTS) {
    let inFiles = facts.environments[environment];
    const inModel = new Map(servicesOf(elements, environment).map(({ service, image }) => [service, image]));
    if (mutate?.environment === environment) {
      inFiles = withMutation(inFiles, mutate);
      if (mutate.change !== "added" && !inModel.has(mutate.service)) inModel.set(mutate.service, "invented/image:0");
    }
    if (!inFiles) {
      const line = `${environment}: its compose files or overlay are not in this checkout`;
      result[isAbsent(root, "infra") ? "notChecked" : "failed"].push(line);
      continue;
    }
    const failures = [];
    for (const { service, image } of inFiles) {
      if (image.startsWith(PRODUCT_IMAGES) && !image.endsWith(`:${facts.product}`)) {
        failures.push(`${environment}: service ${service} runs ${image} and the product version is ${facts.product}`);
      } else if (!inModel.has(service)) {
        failures.push(`${environment}: service ${service} is in the files and not in the model`);
      } else if (inModel.get(service) !== shownImage(image, facts.product)) {
        failures.push(`${environment}: service ${service} runs ${image} and the model shows ${inModel.get(service)}`);
      }
    }
    const named = new Set(inFiles.map(({ service }) => service));
    for (const service of inModel.keys()) {
      if (!named.has(service)) failures.push(`${environment}: service ${service} is in the model and not in the files`);
    }
    if (failures.length) result.failed.push(...failures);
    else result.passed.push(environment);
  }
  return result;
}
