# Threat model — Notaire system

Scope: the browser, the Next.js BFF, `backend-api`, and PostgreSQL. Personal
data is in scope, so the model uses STRIDE and LINDDUN, as in the
specialization guide §3.4.1
(`final_projects_specialization.md`). Authentication and the audit trail keep
their own register: [THREAT-MODEL-AUTH-AUDIT.md](THREAT-MODEL-AUTH-AUDIT.md)
(`SR-01`..`SR-10`). This file continues at `SR-11`.

Diagram: [diagrams/trust-boundaries.puml](diagrams/trust-boundaries.puml).
Id register: [threat-model/system.stride.yml](threat-model/system.stride.yml).
Assessment dated 2026-11-05: [ASSESSMENT-2026-11-05.md](ASSESSMENT-2026-11-05.md).

Owners: the Security Officer for acceptance, the Development Team for the
control. Likelihood and impact are ordinal (low, medium, high). They are not
percentages.

## Assets and actors

| Asset | Classification | Examples |
|-------|----------------|----------|
| Credentials | Critical | BCrypt hash, JWT secret, actuator password |
| Personal data | High | `Person` DNI, email, name |
| Notarial records | High | `Deed`, `Testimony`, `Folio` — indefinite retention (SAD §2.3) |
| Financial records | Medium | `Budget`, `Payment` — amounts, no card data |
| Audit trail | Medium | `audit_records`, management history |

Actors: notary staff in the browser, an API client with a Bearer token, an
anonymous caller, a compromised low-privilege user, and an operator with
database access. The browser and any request field are outside the trust
boundary. `X-Notaire-User` is not an identity.

## Attack classes

Names follow the guide §2.5.13. The verification column points at a control
already in the tree. No exploitation procedure is specified here.

| ID | Class | Property | Control in tree | Status |
|----|-------|----------|-----------------|--------|
| AT-1 | Credential abuse | Spoofing | BCrypt, lockout, JWT validation | Partial (SR-02; SR-01 mitigated by #1634) |
| AT-2 | IDOR / object access | Elevation | Authenticated route only, except admin paths; tenants are isolated by deployment (ADR-029) | Mitigated (cross-tenant); accepted (intra-tenant, SR-11) |
| AT-3 | Injection | Tampering | JPA parameters | Mitigated — [SQL-INJECTION-PREVENTION.md](SQL-INJECTION-PREVENTION.md) |
| AT-4 | XSS | Tampering / disclosure | Production CSP nonce, no `unsafe-eval` (#1051) | Partial — encoding still required on every render |
| AT-5 | Cookie and session theft | Spoofing | HttpOnly, SameSite, Secure in production; logout revocation | Partial (SR-12) |
| AT-6 | Denial of service | Availability | Login lockout, plus a shared API quota (2000 requests / 60s per user or remote address) | Partial (SR-05). The quota itself is shared (SR-15, #2010) |
| AT-7 | Dependency or image compromise | Tampering | Dependabot, Trivy, image pins, cosign | Partial (SR-13) |
| AT-8 | Secret in git | Disclosure | This change's scanner; GitHub secret scanning is an admin setting | Partial (SR-14) |
| AT-9 | Role conflation | Elevation | `Escribano` receives `ROLE_NOTARY`, not `ROLE_ADMIN` | Mitigated (SR-16, #1638) |
| AT-10 | Concurrent protocol write | Tampering | Database unique and exclusion rules plus `ProtocolNumberGuard` (#2614, ADR-041) | Mitigated (SR-20, #2614) |
| AT-11 | Start script erases office data | Denial of service | Production evidence wins; doubt refuses; erase needs `--reset` (SR-21, ADR-042) | Mitigated (SR-21, #2612) |

## STRIDE

| ID | Asset | Boundary | Threat | Impact | Likelihood | Mitigation | Verification | Residual |
|----|-------|----------|--------|--------|------------|------------|--------------|----------|
| SR-11 | Person, Deed | API | Authenticated user reads or changes another client's record by changing an id (IDOR) | High | Medium | Single tenant per notary (ADR-029): no two notaries share a database or signing secret, so cross-notary access cannot happen. Inside a tenant the office shares its files. `RoleModuleAuthorizationFilter` enforces the caller's module grant (#1683) | Isolation checklist (ADR-029 W3); `RoleModuleGrantIntegrationTest` | Cross-tenant: Mitigated by architecture. Intra-tenant: Accepted by design. Function grants: Mitigated (#1683) |
| SR-12 | Session | Browser → BFF | Stolen JWT from script-readable storage, or a long-lived Bearer token | High | Low | HttpOnly cookie for the browser (#1051). API clients still receive a token in the login JSON | `frontend` security-header tests; auth guide | Partial |
| SR-13 | Build | CI → registry | Vulnerable dependency or base image is published | High | Medium | Trivy filesystem scan fails the release job on fixed CRITICAL/HIGH. The image scan fails that job on CRITICAL. Dependabot, pinned images, cosign SBOM | `ci.yml` `exit-code: '1'`; `security/tests/test_image_pins_and_dependabot.py` | Partial — the blocking scans run on a version tag or manual dispatch, not on a pull request (#2001) |
| SR-14 | Repository | Developer → git | Private key or token committed | High | Low | `python3 security/scan_secrets.py` fails the security job | `security/tests/test_security_policy.py` | Partial — push protection is outside git |
| SR-15 | API availability | Internet → API | Expensive endpoints are called without a quota | Medium | Medium | Shared quota on `/api/**`: 2000 requests per 60 seconds per authenticated username, or per servlet remote address when the caller is anonymous. The counter is `api_rate_windows` (V55). Login lockout stays a separate control (SR-05) | `ApiQuotaSharedStoreIntegrationTest`. `NOTAIRE_API_RATE_LIMIT_MAX` and `NOTAIRE_API_RATE_LIMIT_WINDOW_SECONDS` | Mitigated for the shared window. Lockout-griefing of a known username stays SR-05 |
| SR-16 | Admin capability | API | A user whose type is Escribano was granted `ROLE_ADMIN`, including user, role, and audit-log administration | High | Medium | `UserAuthorityResolver` maps Escribano to `ROLE_NOTARY`; Flyway V49 promotes the seeded `admin`; other former administrators stored as Escribano must be promoted by `admin` | `UserAuthorityResolverTest`, `RbacIntegrationTest` (notary 403), `80_roles.sql` | Mitigated (#1638) |
| SR-17 | Session | API | A phished or guessed password alone yields a session; or the second factor is bypassed (scoped-token reuse as a session, TOTP guessing, code replay, resetting the guess budget with the password) | High | Medium | TOTP (ADR-032). After a valid password a user with a confirmed enrolment gets only a 5-minute `mfa_challenge` token; `JwtTokenService.isValid` rejects any scoped token, and the `mfa_enrollment` token authenticates only `/api/v1/mfa/enrollment/**`. Wrong TOTP/recovery codes use the login lockout (`LoginAttemptService`, 429) and the password step does not clear the counter. Replay: last accepted step stored. `notaire.mfa.policy=ENFORCE` requires enrolment for ADMIN and NOTARY | `MfaLoginFlowIntegrationTest`, `UserLoginMfaControllerTest`, `JwtScopedTokenTest`, `LoginMfaPolicyTest` | Partial — default policy is OPTIONAL so existing installs are unchanged; UI is slice 3; no admin reset of a lost device yet |
| SR-18 | Operations endpoints | Internet → ingress | The production ingress forwards every `/actuator/` path, so threaddump, loggers (writable), mappings, metrics and prometheus are one shared Basic credential away | High | Medium | The ingress forwards only `/actuator/health` and its probe groups and answers 404 to every other actuator path; Prometheus and the probes use the private network | `infra/tests/test_ingress_actuator.py`; `nginx -t` on `nginx:1.27.5-alpine` | Mitigated (#2487) |
| SR-19 | Kubernetes container | Node → service | Whoever takes over a service's container acts as root, leaves a changed program or gains privileges | High | Medium | Each of the four Kubernetes services runs as a user that is not root, on a read-only file system, with no privilege escalation, no capabilities and the default system call filter (ADR-040) | `infra/tests/_restrictions.py`; cluster check inspect | Mitigated (#2641) |
| SR-20 | Protocol numbers | API → PostgreSQL | Two writes at once store the same deed number, the same folio number, or the same folio on two deeds (AT-10) | High | Medium | V56 unique and exclusion rules plus `ProtocolNumberGuard`; a repeated number or a taken folio answers 409 (ADR-041) | `ProtocolNumberConcurrencyPgIntegrationTest`, `DeedNumberTakenPgIntegrationTest`, `ProtocolNumberSchemaPgIntegrationTest` | Mitigated (#2614) |
| SR-21 | Office database | Operator → Docker | Someone with a shell on the office's server erases its records with the start script or the reset (AT-11) | High | Medium | Production evidence wins over everything; doubt refuses; `--reset` is the only erase and production refuses it (ADR-042) | `workspace/tests/test_stack_installation.py` | Mitigated (#2612) |

`SR-06` in the auth model is **Partial**, not open: `hasRole(ADMIN)` is
enforced for the paths listed in the
[API authentication guide](API-AUTHENTICATION-GUIDE.md). `SR-11` records the
object-level question that `SR-06` used to describe too broadly; ADR-029 closes it by tenancy model.

## LINDDUN

| ID | Privacy threat | Data | Mitigation | Verification | Residual |
|----|----------------|------|------------|--------------|----------|
| LD-1 | Identifiability | DNI, email, name | Access requires a JWT. Field-level minimization is not implemented | Schema and API responses still return identifiers to any authenticated caller | Open |
| LD-2 | Linkability | Same person across management, deed, and budget | Identifiers are stable keys. That is required for the notarial record | SAD data model | Accepted for the notarial purpose |
| LD-3 | Disclosure | Request logs | `RequestLoggingFilter` logs method, path, status, and duration. It does not log query, headers, or body (#1463) | `RequestLoggingFilterTest` | Partial — the path can still contain a record id |
| LD-4 | Unawareness | Data subjects | No in-product privacy notice | [CYBERSECURITY-PROGRAM.md](CYBERSECURITY-PROGRAM.md) §7. #309 is closed and did not add a notice | Open |
| LD-5 | Non-compliance | Retention and statute mapping | Notarial retention is indefinite by SAD §2.3. A statute map is not an engineering claim | [CYBERSECURITY-PROGRAM.md](CYBERSECURITY-PROGRAM.md) §7. Counsel owns the statute. This row is not legal advice | Open |
| LD-6 | Detectability of abuse | Login failures | `notaire_operation_total` and Grafana | [MONITORING.md](MONITORING.md) | Partial — read access is not a metric |
| LD-7 | Identifiability | Testimony and folio | A testimony stores number, observed and verified flags, notes, and an optional deed link. It has no person column. A folio stores number, year, status, notes, and the notary person. An authenticated caller needs the `escrituras` module for `/api/v1/testimonies` and `/api/v1/folios` (`ApiModulePathRegistry`). Inside the tenant the office shares the file (SR-11) | `Testimony.java`, `Folio.java`, `ApiModulePathRegistry`, `RoleModuleGrantIntegrationTest` | Partial — identifiers stay on the deed and the notary person |
| LD-8 | Disclosure | Submitted document | The row stores name, card number, `deliveredBy`, notes, dates, and amounts. It does not store file bytes. An authenticated caller needs the `tramites` module for `/api/v1/submitted-documents`. Request logs stay method, path, status, and duration, so the name and `deliveredBy` are not log fields (LD-3) | `SubmittedDocument.java`, `RequestLoggingFilterTest`, `ApiModulePathRegistry` | Partial — the path can still contain the record id |
| LD-9 | Detectability | Reads beyond Person | `@AuditPersonalDataRead` is on `PersonController` only. Testimony, folio, and submitted-document reads are not an audit event | `AuditPersonalDataReadTest` covers Person reads (#1635) | Open |

Non-repudiation of writes stays `SR-07` (mitigated); `SR-08` (`Person` reads) is
mitigated by #1635 and `SR-09` by #1636 in the auth and audit model.

## Assumptions

- No user-controlled outbound HTTP client was found in `backend-api` (no
  `RestTemplate` or `WebClient`). SSRF is not a current exposure. Re-open the
  model if an outbound integration is added.
- Card data is not stored.
- A pentest has not been executed under this change. Status labels are design
  status, not a claim that an attacker failed.
