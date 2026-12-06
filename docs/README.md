# Documentation — Notaire

Navigation index for all Notaire project documentation, organized by lifecycle phase:
business, architecture, and development.

## Structure

| Folder | Contents |
|---------|-----------|
| [`100-business/`](100-business/) | Requirements, use cases, actors, and business traceability |
| [`200-architecture/`](200-architecture/) | SAD (arc42), ADRs, design, diagrams, data model, security, monitoring, DevSecOps, and deployment |
| [`300-development/`](300-development/) | Setup guides, code standards, testing, the [AI SDLC Cloud fleet](300-development/304-ai-sdlc-cloud/), and the [repository-split assessment](300-development/REPO-SPLIT-ASSESSMENT.md); current audit: [DOCUMENTATION-AUDIT-2026-11.md](300-development/DOCUMENTATION-AUDIT-2026-11.md), previous: [DOCUMENTATION-AUDIT-2026-10.md](300-development/DOCUMENTATION-AUDIT-2026-10.md) |
| [`github/`](github/) | GitHub organization (board, milestones, labels) and the September 2026 production-readiness audit |
| [`300-development/305-project-management/`](300-development/305-project-management/) | Project scheduling: history, delivery trains, requirements catalog, roadmap chart |
| [`000-archive/`](000-archive/) | Superseded legacy documents and artifacts, kept for historical traceability |

## Recommended entry point

1. **Business**: [Use cases](100-business/102-use-cases/) — what the system does and for whom.
2. **Lifecycle**: [CICLO-DE-VIDA.md](200-architecture/203-design/CICLO-DE-VIDA.md) — states, sequences, and C4 views of the product. The case walkthrough is [GESTION.md](200-architecture/203-design/GESTION.md). The coherence assessment is [EVALUACION-DOCUMENTACION.md](100-business/EVALUACION-DOCUMENTACION.md).
3. **Method**: [INGENIERIA.md](300-development/INGENIERIA.md) — artifacts, traceability, and processes. The catalog check is [EVALUACION-INGENIERIA.md](300-development/EVALUACION-INGENIERIA.md).
4. **Architecture**: [SAD](200-architecture/201-SAD/sad.md) — the full arc42 view of the system. The living model is [architecture/likec4](../architecture/likec4/README.md) (LikeC4, CU76).
5. **Development**: [`CLAUDE.md`](../CLAUDE.md) and [`CONSTITUTION.md`](../CONSTITUTION.md) — the mandatory workflow for any code change.
6. **Delivery**: [GitHub organization](github/README.md) — where the work is tracked and how it is labeled.

The public site renders this tree as a guided story. Its
[Engineering artifacts](https://matiaspakua.github.io/notaire/docs/artifacts/) page walks every
artifact below in order, from requirement to runbook, with counts read from the repository.

## Conventions

- Every numbered folder (`1XX-`, `2XX-`, `3XX-`) follows the suggested reading order inside its phase.
- Active diagrams are Mermaid inside Markdown ([ADR-027](200-architecture/202-ADR/ADR-027-mermaid-diagrams.md)). Remaining `.puml` files are legacy.
- Superseded documents (legacy formats such as `.drawio`/`.jpg`, or replaced content) move to `000-archive/` with a `README.md` that links to the current equivalent, and a redirect note stays in the original folder.
