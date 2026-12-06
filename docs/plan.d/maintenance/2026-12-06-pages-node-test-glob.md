# Pages CI passes globs to node --test, not a directory

Pages CI on the 0.12.0 release branch (run 47522822770) failed at "Architecture model is valid and generated":
`node --test scripts/` → `Cannot find module …/210-architecture-model/scripts` (#2530). Pages CI runs Node 22, where
`--test` takes files or globs; Node 26 accepts a directory, so local preflight passed. The step runs
`node --test 'scripts/*.test.mjs'`.

## As built

- Test: `workspace/tests/test_workflows_node_test_args.py` — no workflow passes a directory to `node --test`; it failed
  on `pages-ci.yml: scripts/` without the fix.
