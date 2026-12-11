# ADR-034: Proprietary license for the Notaire application

**Status:** Accepted — 2026-12-11
**Date:** 2026-12-11
**Deciders:** Decided under the 2026-12-11 policy that pending design decisions are recorded and implemented without a further owner reply. Issue #1226.
**Related:** #1226, #1445 (item 3), ADR-026 (modules and submodules)

## Context

`README.md` showed a badge that said MIT and linked `LICENSE`. The repository has no `LICENSE` file. The same README, under "License", already says "Todos los derechos reservados — proyecto propietario." Those two statements disagree. Issue #1226 asked for one of them to win: add the license the owner chooses, or stop linking `LICENSE` and stay proprietary.

The application is a private notary system. Vendored trees already name their own terms: the AI SDLC kit is AGPL-3.0-or-later, and other submodules and skills name the license in their own files. A top-level MIT file would not relicense those trees, and it would contradict the license section that is already in the README.

## Decision

The Notaire application stays proprietary. All rights reserved. No `LICENSE` file is added at the repository root. The MIT badge and the link to a missing `LICENSE` are removed. Submodules and vendored skills keep the license each one already states.

## Options considered

| Option | Cost | Quality | Functionality | Verdict |
|--------|------|---------|---------------|---------|
| Add an MIT `LICENSE` so the badge becomes true | Zero money. Grants a reuse right the license section does not grant. | The badge and the file agree, and both disagree with "todos los derechos reservados". | Anyone who receives the tree may reuse the application code under MIT. Submodule licenses stay as they are. | Rejected |
| Add AGPL-3.0 to match the kit | Zero money. The kit's copyleft would be easy to confuse with the application's terms. | Two products under one file. | Network use of a modified application would require publishing source. | Rejected |
| Stay proprietary and remove the MIT badge and the missing-file link | Zero money. One sentence in the README and this record. | The badge, the license section, and the tree agree. | No new right to reuse the application. Submodules stay usable under their own licenses. | Accepted |

## Consequences

- The README license section is the statement of terms, and it points at this ADR.
- A later choice to publish the application under an open license replaces this ADR. It does not edit it in place.
- #1226's acceptance (the badge no longer points at a missing file, and the proprietary statement stays) is implemented in the same change.

## Security

No secret, credential, or access-control change.

## Operational / testing

`python3 docs/tests/test_license_decision.py` fails while the MIT badge or a `LICENSE` link remains, and passes when the README matches this decision.
