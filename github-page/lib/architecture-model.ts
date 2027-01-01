/**
 * The architecture views on Pages (#2483, #2626, ADR-033). architecture-model.json is generated from the LikeC4 model
 * in architecture/likec4 by `npm run generate`; never edit it by hand.
 */
import data from "./architecture-model.json";

export type ModelViewData = { id: string; title: string; description: string; type: string; mermaid: string };
export type ModelFinding = { kind: string; id: string; title: string; description: string; issue: string };

export const MODEL_VIEWS: ModelViewData[] = data.views;
export const MODEL_FINDINGS: ModelFinding[] = data.findings;
export const LIKEC4_VERSION: string = data.likec4;

/** The interactive LikeC4 site, built into the export by `npm run build:architecture` (hash routing, see ADR-033). */
export const MODEL_SITE_HREF = "/architecture/";

export const MODEL_GROUPS: { label: string; views: string[] }[] = [
  { label: "Context and containers", views: ["index", "context", "containers"] },
  { label: "Inside the hexagons", views: ["backend", "frontend", "apiRequest"] },
  {
    label: "Components by module",
    views: ["modManagement", "modPeople", "modDocuments", "modProtocol", "modMoney", "modReports", "modAuth"],
  },
  { label: "Use cases step by step", views: ["createManagement", "archiveOnHold", "pdfReport"] },
  { label: "Security", views: ["security", "loginJwt", "loginMfa", "securityPipeline"] },
  { label: "Testing and delivery", views: ["testing", "delivery", "factory", "intentLoop"] },
  { label: "Infrastructure", views: ["dev", "prod", "staging", "prodKubernetes", "cloud", "observability"] },
  { label: "Findings", views: ["findings"] },
];

export function modelView(id: string): ModelViewData {
  const view = MODEL_VIEWS.find((v) => v.id === id);
  if (!view) throw new Error(`architecture model has no view '${id}'`);
  return view;
}

export function modelViewHref(id: string): string {
  return `${MODEL_SITE_HREF}#/view/${id}/`;
}

/**
 * Where a link to the retired /architecture-model/ site goes. The address is visitor input: it only selects a known
 * view, and no part of it reaches the result, so an altered link cannot send anyone to another site.
 */
export function redirectFromOldAddress(hash: string): string {
  const asked = /^#\/view\/([A-Za-z]+)\/?$/.exec(hash)?.[1];
  return modelViewHref(MODEL_VIEWS.find((view) => view.id === asked)?.id ?? "index");
}
