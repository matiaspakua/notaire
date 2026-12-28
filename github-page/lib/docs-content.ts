/** Curated technical-doc copy for the Pages Docs tab (#1414). Deep links point at GitHub SSOT. */

export const REPO = "https://github.com/matiaspakua/notaire";
export const DOCS = `${REPO}/blob/main/docs`;

/** Satellite products Notaire consumes (#2512 / #2515). */
export const SATELLITES = [
  {
    name: "infrastructure",
    url: "https://github.com/matiaspakua/infrastructure",
    pin: "infra-v1.2.0",
    how: "git submodule at infra/",
  },
  {
    name: "notaire-security",
    url: "https://github.com/matiaspakua/notaire-security",
    pin: "security-v1.0.5",
    how: "git submodule at security/",
  },
  {
    name: "notaire-testing",
    url: "https://github.com/matiaspakua/notaire-testing",
    pin: "testing-v1.1.0",
    how: "reusable workflows pinned by SHA (= testing-v1.1.0)",
  },
  {
    name: "ai_sdlc",
    url: "https://github.com/draclab/ai_sdlc",
    pin: "f02c38b (maint/1.1, 2.0.0)",
    how: "git submodule at framework/ai-sdlc/",
  },
  {
    name: "repolens",
    url: "https://github.com/draclab/repolens",
    pin: "6f6a74cd (main, 0.12.0)",
    how: "git submodule at framework/repolens/",
  },
] as const;

export const MODULE_OWNERSHIP_CHART = `
flowchart TB
  subgraph product [Product notaire]
    BE[backend-api]
    FE[frontend]
  end
  subgraph platform [Platform satellites]
    INF["infra/ → infrastructure"]
    SEC["security/ → notaire-security"]
  end
  subgraph assurance [QA satellite]
    QA["pin → notaire-testing"]
  end
  subgraph knowledge [Knowledge]
    DOC[docs]
  end
  subgraph ai [AI kit satellites]
    AIS["framework/ai-sdlc"]
    RL["framework/repolens"]
    LAI[local-ai]
  end
  subgraph control [Control plane]
    CTR[contracts]
    WS[workspace]
  end
  FE --> BE
  INF --> BE
  QA --> BE
  QA --> FE
  WS --> BE
  WS --> FE
  WS --> INF
  WS --> QA
  WS --> LAI
  WS --> DOC
  WS --> CTR
  WS --> SEC
  WS --> AIS
  WS --> RL
`;

export const MODULES = [
  {
    name: "backend-api",
    fleet: "backend",
    responsibility: "REST API, business rules, persistence and Flyway schema",
    verify: "bash backend-api/verify.sh",
  },
  {
    name: "frontend",
    fleet: "frontend",
    responsibility: "Next.js web client; talks to the API over HTTP only",
    verify: "bash frontend/verify.sh",
  },
  {
    name: "infra",
    fleet: "infrastructure",
    responsibility: "Submodule of matiaspakua/infrastructure @ infra-v1.2.0 — observability, Kustomize, k6",
    verify: "bash infra/verify.sh",
  },
  {
    name: "testing",
    fleet: "qa",
    responsibility: "Pin of matiaspakua/notaire-testing @ testing-v1.1.0 — E2E / DB V&V via reusable workflows",
    verify: "python3 workspace/tests/test_testing_workflow_pin.py",
  },
  {
    name: "security",
    fleet: "security",
    responsibility: "Submodule of matiaspakua/notaire-security @ security-v1.0.5 — gates, policy, program docs",
    verify: "bash security/verify.sh",
  },
  {
    name: "ai-sdlc-framework",
    fleet: "ai",
    responsibility: "Submodule of draclab/ai_sdlc @ f02c38b (maint/1.1, 2.0.0) — stack-agnostic kit",
    verify: "bash framework/ai-sdlc/verify.sh",
  },
  {
    name: "repolens",
    fleet: "ai",
    responsibility: "Submodule of draclab/repolens @ 6f6a74cd (main, 0.12.0) — local code knowledge graph",
    verify: "bash framework/repolens/verify.sh",
  },
  {
    name: "local-ai",
    fleet: "ai",
    responsibility: "Local AI SDLC engine; Cursor Cloud fleet does not use it",
    verify: "bash local-ai/verify.sh",
  },
  {
    name: "docs",
    fleet: "knowledge",
    responsibility: "Business and architecture knowledge base; OpenSpec root",
    verify: "bash docs/verify.sh",
  },
  {
    name: "contracts",
    fleet: "foreman",
    responsibility: "Seams between modules and the guards that keep both sides in step",
    verify: "bash contracts/verify.sh",
  },
  {
    name: "workspace",
    fleet: "foreman",
    responsibility: "Unifier, manifest and cross-module guards (includes .github)",
    verify: "bash workspace/verify.sh",
  },
] as const;
