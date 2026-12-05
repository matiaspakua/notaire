# testing/ (moved)

Product-level QA suites live in **[matiaspakua/notaire-testing](https://github.com/matiaspakua/notaire-testing)**.

Notaire pins reusable workflows (do not vendor a second copy of the suites):

```yaml
jobs:
  e2e:
    uses: matiaspakua/notaire-testing/.github/workflows/e2e.yml@1d7e6a19c99eff084b76b068f4a9c7bb6197168b
    with:
      app-ref: ${{ github.sha }}
      testing-ref: 1d7e6a19c99eff084b76b068f4a9c7bb6197168b
  database-vv:
    uses: matiaspakua/notaire-testing/.github/workflows/database-vv.yml@1d7e6a19c99eff084b76b068f4a9c7bb6197168b
    with:
      app-ref: ${{ github.sha }}
      testing-ref: 1d7e6a19c99eff084b76b068f4a9c7bb6197168b
```

## Local development

```bash
git clone https://github.com/matiaspakua/notaire-testing.git ~/workspace/notaire-testing
export NOTAIRE_APP_ROOT=$(pwd)
export NOTAIRE_TESTING_ROOT=~/workspace/notaire-testing
bash "$NOTAIRE_TESTING_ROOT/verify.sh"
```

Bruno API tests and `pg-integration` remain in this repository (#1190).
