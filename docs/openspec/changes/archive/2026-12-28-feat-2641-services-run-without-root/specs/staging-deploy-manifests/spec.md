## ADDED Requirements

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
