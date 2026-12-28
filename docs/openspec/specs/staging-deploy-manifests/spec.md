# staging-deploy-manifests Specification

## Purpose

Provide a KIS staging/production Kubernetes deploy target (Kustomize) that
mirrors the #1044 four-service production compose topology, with static
validation and honest deployment documentation. Source: #901; owner CU77.
## Requirements
### Requirement: Kustomize base renders the #1044 service set

The repository MUST include a Kustomize base (or equivalently documented
manifest set under `deploy/kustomize/` or `k8s/`) that renders Kubernetes
resources for postgres, backend, frontend, and an ingress/proxy service — the
same four logical services as `docker-compose.prod.yml`. It MUST NOT introduce
unrelated platform services (operators, mesh, observability stack) as part of
this base.

#### Scenario: Base manifests exist for the four app services

- **WHEN** an operator or validator builds the Kustomize base (or loads the
  documented manifest set)
- **THEN** the rendered output includes Deployments (or equivalent) and
  Services for postgres, backend, frontend, and an ingress/proxy

#### Scenario: Staging overlay stays within the same service set

- **WHEN** the staging overlay is built
- **THEN** it does not add application services beyond the #1044 four-service
  set (image/tag/config overlays only)

### Requirement: Data plane isolation parity with production compose

PostgreSQL MUST NOT be exposed via a public host NodePort/LoadBalancer that
re-opens the database on the public host network. Ingress to the application
MUST go through the proxy/ingress resource.

#### Scenario: Postgres is not publicly published

- **WHEN** the rendered staging/prod manifests are inspected for Service types
  and ports for postgres
- **THEN** postgres is ClusterIP (or equivalent internal-only) and is not
  published as a public host NodePort/LoadBalancer for the database port

### Requirement: Secrets are placeholders only

Manifests MUST reference Kubernetes Secrets (or documented external secret
refs) for credentials. The repository MUST NOT commit real production
passwords, JWT secrets, or actuator credentials.

#### Scenario: No committed credential values

- **WHEN** a reviewer inspects the new manifest / overlay files in git
- **THEN** credential fields use Secret references or explicit placeholders
  and do not contain real passwords or JWT material

### Requirement: Production environment and Flyway posture in manifests

The backend container environment in the manifests MUST set
`ENVIRONMENT=production` (or a documented staging-equivalent that activates
the same production credential guard posture) and MUST NOT enable Flyway
baseline-on-migrate.

#### Scenario: Backend ENVIRONMENT is production (or documented equivalent)

- **WHEN** the backend container env in the rendered manifests is inspected
- **THEN** `ENVIRONMENT` is `production` or the documented staging-equivalent
  value that activates production security posture

#### Scenario: Flyway baseline-on-migrate disabled in manifests

- **WHEN** the backend container env in the rendered manifests is inspected
- **THEN** `SPRING_FLYWAY_BASELINE_ON_MIGRATE` is absent or explicitly `false`
  (never `true`)

### Requirement: Static validation proves the deploy target

A static validator (script and/or CI job) MUST fail if the required manifests
are missing or diverge from the four-service set / isolation invariants.

#### Scenario: Static validator fails when manifests are incomplete

- **WHEN** the required base/overlay files are removed or the four-service set
  is incomplete
- **THEN** the static validator exits non-zero

#### Scenario: Static validator passes on the shipped manifests

- **WHEN** the validator runs against the committed Kustomize base + staging
  overlay
- **THEN** it exits zero

### Requirement: Deployment docs describe the apply path honestly

Permanent deployment documentation MUST describe how to apply the manifests,
how they relate to `docker-compose.prod.yml`, and that CD image publish alone
does not imply automated cluster deploy unless a real deploy job exists.

#### Scenario: Deployment guide documents manifests and compose relationship

- **WHEN** a reviewer reads `docs/200-architecture/209-deployment/README.md`
  (and `DEPLOYMENT-PLAN.md` as needed) after the change
- **THEN** the docs name the Kustomize path, required Secret keys, apply
  steps, relationship to prod compose, and do not claim automated production
  cluster deploy unless such a job actually exists

### Requirement: Kubernetes services run without root

Every container of postgres, backend, frontend and reverse-proxy, init containers included, MUST declare a user that is not root, a read-only file system, no privilege escalation, no Linux capabilities and the default system call filter, in the base and in both overlays.

#### Scenario: Every container declares the five restrictions

- **WHEN** the staging or the production overlay is rendered
- **THEN** every container of the four services declares a user that is not root, a read-only file system, no privilege escalation, no capabilities and the default system call filter

#### Scenario: A missing restriction fails verification

- **WHEN** a restriction is removed or loosened for one service, in the base or in an overlay
- **THEN** the repository's verification fails and names the service and the restriction

### Requirement: Writable places are declared

Each place a service must write to MUST be declared. Nothing that must last is kept in a temporary place, except the database volume as it is today.

#### Scenario: The guide and the page match the manifests

- **WHEN** the operation page's list of users and writable places is compared with the manifests
- **THEN** they match, and the page gives the command that shows the restrictions are active

### Requirement: The database volume survives the change

The hardened database MUST open files written before this change. The change MUST be reversible. An update of a database on temporary storage MUST ask for a verified copy first.

#### Scenario: A volume written before the change keeps every row

- **WHEN** the hardened database starts on a lasting volume written before this change, and its pod is then recreated
- **THEN** the row count of every table and the migration history are unchanged

#### Scenario: Undo keeps every record

- **WHEN** the change is undone on a lasting volume as the operation page says
- **THEN** the services start and every record is still there

#### Scenario: The page asks for a verified copy

- **WHEN** an operator with a database on temporary storage follows the update steps
- **THEN** the page says the update erases it and asks for a verified copy before anything is applied

### Requirement: A cluster check proves the running services

One command MUST start the four services on a throwaway cluster, check them, report PASS or FAIL with the service and the reason, and remove the cluster. With no cluster it MUST report not run, never PASS.

#### Scenario: A running service is not root

- **WHEN** each of the four services running on a cluster is inspected
- **THEN** its process is not root and a write outside its declared places is refused

#### Scenario: An empty cluster becomes ready

- **WHEN** the release is applied to an empty cluster with a throwaway Secret
- **THEN** all four services are ready within 10 minutes and none restarts in the next 10

#### Scenario: A user goes through the proxy

- **WHEN** a user goes through the reverse proxy of the hardened services
- **THEN** the page opens, sign-in works, a record is saved and read back, and a report is produced

#### Scenario: The cluster check names FAIL or NOT RUN

- **WHEN** a service does not start or is refused a write it needs
- **THEN** the cluster check ends in FAIL and names the service and the reason; with no cluster it reports not run, never PASS

### Requirement: Production compose keeps the shared proxy file

The reverse proxy MUST keep public port 80 and its routes. The shared configuration file MUST still work in the production compose installation.

#### Scenario: Production compose still answers on port 80

- **WHEN** the production compose installation starts with the shared proxy configuration
- **THEN** page and API answer on port 80 and, of the operations endpoints, only the health one is reachable

### Requirement: Manifest scan reports no HIGH or CRITICAL

Trivy 0.75.0 with no suppression MUST report no HIGH or CRITICAL finding on the Kubernetes manifests.

#### Scenario: Trivy reports no HIGH or CRITICAL

- **WHEN** Trivy 0.75.0, with no suppression, scans the Kubernetes manifests
- **THEN** it reports no HIGH or CRITICAL finding, and KSV-0014 and KSV-0118 go from 12 to 0

