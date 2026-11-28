# testing/ (moved)

Product-level QA suites live in **[matiaspakua/notaire-testing](https://github.com/matiaspakua/notaire-testing)**.

Notaire pins reusable workflows (do not vendor a second copy of the suites):

```yaml
jobs:
  e2e:
    uses: matiaspakua/notaire-testing/.github/workflows/e2e.yml@99a91245caefbd950d0864b4332168f8f5f757fa
    with:
      app-ref: ${{ github.sha }}
      testing-ref: 99a91245caefbd950d0864b4332168f8f5f757fa
  database-vv:
    uses: matiaspakua/notaire-testing/.github/workflows/database-vv.yml@99a91245caefbd950d0864b4332168f8f5f757fa
    with:
      app-ref: ${{ github.sha }}
      testing-ref: 99a91245caefbd950d0864b4332168f8f5f757fa
```

## Local development

```bash
git clone https://github.com/matiaspakua/notaire-testing.git ~/workspace/notaire-testing
export NOTAIRE_APP_ROOT=$(pwd)
export NOTAIRE_TESTING_ROOT=~/workspace/notaire-testing
bash "$NOTAIRE_TESTING_ROOT/verify.sh"
```

Bruno API tests and `pg-integration` remain in this repository (#1190).
