# The release cut and CD initialise infra/; the private kits clone with their token

Cutting v0.12.0 on 2026-12-05 (run 47518550204), release-please's "Release branch passes product version coherence for
its tag" failed: the checkout of the release branch did not initialise the `infra` submodule (#2512), so the check read a
missing `infra/deploy/kustomize/overlays/staging/kustomization.yaml` (#2526). `cd.yml`'s `release-identity` job runs the
same check after a plain checkout.

- `release-please.yml` and `cd.yml` initialise `infra` and `security` (public, no token) before the check, as `ci.yml`
  does since #2520.
- `checkout-with-submodules` sets its URL rewrite with `SUBMODULES_READ_TOKEN` in the `--global` config: `git submodule
  update` clones each submodule with a new `git clone`, which does not read the superproject's `--local` config, so the
  token never reached the URL and the clone of the private `draclab/ai_sdlc` and `draclab/repolens` asked for a username
  (deploy-github-page on every run, aisdlc-kit run 47518931864, sdlc-process).

## As built

- Test: `workspace/tests/test_workflows_init_infra_for_coherence.py` — every job that runs
  `check-product-version-coherence.py` initialises `infra` first; it failed on `cd.yml: release-identity` and
  `release-please.yml: release-please` without the fix.
