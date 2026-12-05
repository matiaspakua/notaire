# Version-tag CI checks out the submodules; pins move to v1.0.2

The version-tag CI (`ci.yml`, run by hand on `main` on 2026-12-05) failed in two jobs since the four-repository split
(#2512, #2514): no job initialised the `infra/` and `security/` submodules, so the version coherence check read a missing
`infra/deploy/kustomize/overlays/staging/kustomization.yaml` and the security gate a missing `security/scan_secrets.py`.

- Every job of `ci.yml` initialises `infra` and `security` (public, no token) after its checkout. Not
  `./.github/actions/checkout-with-submodules`: on a dispatched run its HTTPS path still asked for a username when it
  cloned the private `framework/` kits (run 47505838612), and this workflow needs neither kit.
- The reusable `e2e.yml` and `database-vv.yml` of notaire-testing were invalid YAML at the pinned `testing-v1.0.1`
  (an unquoted colon in a description): fixed and tested in notaire-testing #4; `playwright-e2e.yml` and `database-vv.yml`
  pin `testing-v1.0.2` (`1d7e6a19c99e`).
- Submodules `infra` @ `infra-v1.0.2`, `security` @ `security-v1.0.2`; README, AGENTS, MULTI-TEAM-CONTRACT and the Pages
  pins name v1.0.2.
