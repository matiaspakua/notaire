# Security Policy

**Fleet split (#2514):** program/procedure docs (CYBERSECURITY-PROGRAM, assessment,
SECURITY-TOOLS, MONITORING, HTTPS-TLS runbook, installation-isolation checklist)
live in [matiaspakua/notaire-security](https://github.com/matiaspakua/notaire-security)
(`docs/`). This directory keeps **code-tied** threat models, diagrams and guides.
Stubs in this folder link to the fleet copies.

The system threat model is [THREAT-MODEL-SYSTEM.md](THREAT-MODEL-SYSTEM.md).
Program entry points: [CYBERSECURITY-PROGRAM.md](CYBERSECURITY-PROGRAM.md) (stub → fleet),
[ASSESSMENT-2026-11-05.md](ASSESSMENT-2026-11-05.md) (stub → fleet).
Gates run from the `security/` submodule (`bash security/verify.sh`,
`python3 security/run_gates.py`).

## Supported Versions

We actively support and provide security updates for the following versions:

| Version | Supported          | Notes |
| ------- | ------------------ | ----- |
| 1.x     | :white_check_mark: | Current stable release |

## Reporting a Vulnerability

If you discover a security vulnerability within Notaire, please send an e-mail to the maintainer. All security vulnerabilities will be promptly addressed.

Please include the following information:

- Type of vulnerability
- Full paths of source file(s) related to the vulnerability
- Location of the affected source code (tag/branch/commit or direct URL)
- Any special configuration required to reproduce the issue
- Step-by-step instructions to reproduce the issue
- Proof-of-concept or exploit code (if possible)
- Impact of the issue, including how an attacker might exploit it

## Data Classification & Threat Model

Notaire manages **notarial deeds and personal data** (`Person` records
include DNI, email, and legal-act involvement) subject to Argentine legal
retention requirements (see the SAD's Legal Constraints, §2.3) — a breach
exposes both PII and legally-binding document metadata, not just
application data.

### Data sensitivity

| Category | Examples | Sensitivity |
|----------|----------|--------------|
| PII | `Person` (DNI, email, firstName/lastName) | High — regulated personal data |
| Legal/notarial records | `Deed`, `Testimony`, `Folio`, `SubmittedDocument` | High — legally binding, indefinite retention |
| Financial | `Budget`, `Payment` | Medium — budget/payment amounts, no card data stored |
| Operational | `AuditRecord`, `History` | Medium — who-did-what audit trail, itself a control |
| Credentials | `User.password` (BCrypt hash) | Critical |

### Primary threats and current mitigations

| Threat | Mitigation | Gap |
|--------|-----------|-----|
| Credential stuffing / brute force on login | `LoginAttemptService` lockout (5 attempts / 15 min) | Single-instance only — see [ADR-018](../202-ADR/ADR-018-rate-limiting-policy.md) |
| Unauthorized data access | JWT on `/api/**`, `ROLE_ADMIN` for admin paths and admin writes (#559), and module grants in `RoleModuleAuthorizationFilter` (#1683) | Cross-notary access is excluded by single-tenant deployment. Inside the office, object sharing is accepted (SR-11). See [THREAT-MODEL-SYSTEM.md](THREAT-MODEL-SYSTEM.md) |
| Credential leakage via defaults | `ProductionCredentialsGuard` blocks startup on default `.env` values in production | Only catches the literal `"admin"` default, not weak passwords generally — see [ADR-019](../202-ADR/ADR-019-secrets-management.md) |
| API surface reconnaissance | Swagger UI/spec denied in production | Non-production environments remain fully open — see [ADR-020](../202-ADR/ADR-020-openapi-exposure-policy.md) |
| SQL injection | JPA/Hibernate parameterized queries throughout (see [SQL Injection Prevention](SQL-INJECTION-PREVENTION.md)) | None known |
| Tampering with audit trail | `AuditRecordService` records acting user from `SecurityContextHolder` (JWT identity), never a client-supplied header | GETs are not audited (read access to PII is not logged) |

For the two highest-risk subsystems — authentication and the audit trail —
this table is superseded by a formal STRIDE threat model:
[THREAT-MODEL-AUTH-AUDIT.md](THREAT-MODEL-AUTH-AUDIT.md), with numbered
security requirements (`SR-01`..`SR-10`) and an explicit
Mitigated/Partial/Open status per threat. The rest of the system, including
personal data and notarial records, is covered by
[THREAT-MODEL-SYSTEM.md](THREAT-MODEL-SYSTEM.md) (`SR-11` onward).

## Security Features

### Implemented Security Measures

1. **Docker Security**
   - Non-root user execution
   - Minimal base image (Alpine Linux)
   - Read-only file system recommended
   - Security scanning with Trivy

2. **Application Security**
   - Input validation with Spring Boot Validation
   - SQL injection prevention via JPA/Hibernate
   - Secure password storage (bcrypt)
   - CORS configuration

3. **CI/CD Security**
   - Dependency vulnerability scanning (Trivy)
   - SAST scanning (Semgrep, CodeQL, SpotBugs)
   - DAST baseline (OWASP ZAP)
   - Signed images (cosign keyless) with CycloneDX SBOM
   - Docker image scanning
   - SBOM generation

4. **GitHub Security Features**
   - Dependency Graph
   - Dependabot alerts
   - Secret scanning
   - Code scanning alerts

## Security architecture views

Generated from the [LikeC4 model](../../../architecture/likec4/README.md) (ADR-033); interactive on
[GitHub Pages](https://matiaspakua.github.io/notaire/architecture/#/view/security/). The trust-boundary
DFD used by the threat model stays in [`diagrams/trust-boundaries.puml`](diagrams/trust-boundaries.puml).

### Controls along the request path and on stored data

The production ingress forwards only `/actuator/health` (SR-18, [#2487](https://github.com/matiaspakua/notaire/issues/2487)),
and production deployments wire the MFA key, the MFA policy and `COOKIE_SECURE`
([#2488](https://github.com/matiaspakua/notaire/issues/2488)). Red dashed elements are open findings.

<!-- likec4-view: security -->
```mermaid
---
title: "Security controls"
---
flowchart TB
  subgraph _gr1["Browser"]
    notaire_frontend_ui_loginPage["Login<br/><i>src/app/login/page.tsx</i>"]
  end
  subgraph _gr2["Office edge"]
    notaire_frontend_edge_proxy["Route proxy<br/><i>src/proxy.ts</i>"]
    notaire_ingress["Reverse proxy<br/><i>nginx 1.27</i>"]
    notaire_frontend_edge_bff["BFF /api/v1<br/><i>backend-proxy.ts</i>"]
  end
  notary(["Notary"])
  subgraph _gr3["Authenticated API"]
    notaire_backend_security_csrf["CSRF double submit<br/><i>Spring Security CSRF</i>"]
    notaire_backend_security_credentialsGuard["Credentials guard<br/><i>ProductionCredentialsGuard</i>"]
    notaire_backend_outbound_totpCipher["TOTP cipher<br/><i>AES-256-GCM</i>"]
    notaire_backend_security_actuatorChain["Actuator chain<br/><i>HTTP Basic, order 1</i>"]
    notaire_backend_security_jwtFilter["JWT filter<br/><i>JwtAuthenticationFilter, JwtTokenService</i>"]
    notaire_backend_crosscutting_audit["Audit aspect<br/><i>AuditAspect</i>"]
    notaire_backend_security_rateLimit["API quota<br/><i>ApiRateLimitFilter</i>"]
    notaire_backend_security_moduleAuthz["Module permission<br/><i>RoleModuleAuthorizationFilter</i>"]
    notaire_backend_inbound_userController["UserController<br/><i>POST /api/v1/users/login, /login/mfa and /logout</i>"]
    notaire_backend_inbound_web["Other REST controllers<br/><i>Spring MVC</i><br/>24 contexts"]
    notaire_backend_security_authCookie["Session cookie<br/><i>AuthCookieService</i>"]
    notaire_backend_security_tokenRevocation["Revocation<br/><i>TokenRevocationService</i>"]
    notaire_backend_security_mfaGate["MFA gate<br/><i>TokenLoginMfaGate, TOTP</i>"]
    notaire_backend_security_lockout["Login lockout<br/><i>LoginAttemptService</i>"]
  end
  infrastructure_prometheus["Prometheus"]
  subgraph notaire_threats["System threat model"]
    notaire_threats_linddun["LINDDUN<br/><i>LD rows of THREAT-MODEL-SYSTEM.md</i>"]
    notaire_threats_threatDragon["Threat Dragon<br/><i>notaire-system.threat-dragon.json</i>"]
    notaire_threats_stride["STRIDE<br/><i>SR rows of THREAT-MODEL-SYSTEM.md</i>"]
  end
  notaireSecurity_catalog["Case catalog"]
  infrastructure_exporters["Exporters<br/><i>postgres-exporter, node-exporter, cAdvisor</i>"]
  subgraph _gr4["Notarial data"]
    subgraph notaire_database["Notarial database<br/><i>PostgreSQL 16</i><br/>Flyway V56"]
      notaire_database_auditLog["Append-only audit log<br/><i>audit_records, trigger of V47</i>"]
      notaire_database_leastPrivilege["Least-privilege role<br/><i>Flyway V12 and V51</i>"]
    end
  end
  notaire_ingress -- "Forwards only /actuator/health, other actuator paths answer 404" --> notaire_backend_security_actuatorChain
  notaire_frontend_edge_bff -- "Forwards the call and its cookie" --> notaire_backend_security_jwtFilter
  notaire_backend_security_jwtFilter -- "Rejects a revoked JWT" --> notaire_backend_security_tokenRevocation
  notaire_backend_security_jwtFilter -- "Token is valid, or the path is public" --> notaire_backend_security_rateLimit
  notaire_backend_security_rateLimit -- "Within quota" --> notaire_backend_security_moduleAuthz
  notaire_ingress -- "Login, with the MFA key, the MFA policy and COOKIE_SECURE set in production" --> notaire_backend_inbound_userController
  notaire_backend_security_moduleAuthz -- "Module permission held" --> notaire_backend_inbound_userController
  notaire_backend_inbound_userController -- "Sets or clears the session cookie" --> notaire_backend_security_authCookie
  notaire_backend_inbound_userController -- "Revokes the JWT at logout" --> notaire_backend_security_tokenRevocation
  notaire_backend_inbound_userController -- "Asks whether a second factor is due" --> notaire_backend_security_mfaGate
  notaire_backend_inbound_userController -- "Checks and records failed logins" --> notaire_backend_security_lockout
  notaire_backend_security_moduleAuthz -- "Module permission held" --> notaire_backend_inbound_web
  notaire_backend_crosscutting_audit -- "Appends" --> notaire_database_auditLog
  notaire_threats_threatDragon -- "Draws the register" --> notaire_threats_stride
  infrastructure_prometheus -- "Authenticates its scrapes" --> notaire_backend_security_actuatorChain
  infrastructure_prometheus -. "Scrapes" .-> infrastructure_exporters
  infrastructure_exporters -- "Connects as" --> notaire_database_leastPrivilege
  notaire_backend_security_tokenRevocation -- "Reads and adds revoked tokens" --> notaire_database
  notaire_backend_security_rateLimit -- "Counts the window" --> notaire_database
  notaire_backend_security_moduleAuthz -- "Reads the modules granted to the role" --> notaire_database
  notaire_threats_linddun -- "Covers person, folio and document data" --> notaire_database
  notaireSecurity_catalog -- "Requires STRIDE, LINDDUN and the SR rows" --> notaire_threats
  classDef c_primary fill:#dbeafe,stroke:#1d4ed8,color:#0f172a
  classDef c_sky fill:#e0f2fe,stroke:#0369a1,color:#0f172a
  classDef c_green fill:#dcfce7,stroke:#15803d,color:#0f172a
  classDef c_amber fill:#fef3c7,stroke:#b45309,color:#0f172a
  classDef c_red fill:#fee2e2,stroke:#b91c1c,color:#0f172a
  class notary c_green
  class notaire_frontend_ui_loginPage,notaire_frontend_edge_bff,notaire_backend_crosscutting_audit,notaire_backend_inbound_userController,notaire_backend_inbound_web c_sky
  class notaire_frontend_edge_proxy,notaire_backend_security_csrf,notaire_backend_security_credentialsGuard,notaire_backend_outbound_totpCipher,notaire_backend_security_actuatorChain,notaire_backend_security_jwtFilter,notaire_backend_security_rateLimit,notaire_backend_security_moduleAuthz,notaire_backend_security_authCookie,notaire_backend_security_tokenRevocation,notaire_backend_security_mfaGate,notaire_backend_security_lockout,notaire_database_auditLog,notaire_database_leastPrivilege c_red
  class infrastructure_prometheus,notaire_ingress,infrastructure_exporters c_primary
  class notaire_threats_linddun,notaireSecurity_catalog,notaire_threats_threatDragon,notaire_threats_stride c_amber
```
<!-- /likec4-view -->

### Login with MFA

<!-- likec4-view: loginMfa -->
```mermaid
---
title: "Login with MFA"
---
sequenceDiagram
  autonumber
  actor notary as Notary
  participant notaire_frontend_edge_bff as BFF /api/v1
  participant notaire_backend_inbound_userController as UserController
  participant notaire_backend_security_lockout as Login lockout
  participant notaire_backend_security_mfaGate as MFA gate
  participant notaire_backend_application_slices_mfa as MFA
  participant notaire_backend_outbound_totpCipher as TOTP cipher
  notary->>notaire_frontend_edge_bff: POST /api/v1/users/login
  notaire_frontend_edge_bff->>notaire_backend_inbound_userController: Credentials
  notaire_backend_inbound_userController->>notaire_backend_security_lockout: Is the account locked?
  notaire_backend_inbound_userController->>notaire_backend_security_mfaGate: Password valid: is a second factor due?
  notaire_backend_inbound_userController-->>notaire_frontend_edge_bff: MFA challenge (no session yet)
  notary->>notaire_frontend_edge_bff: POST /api/v1/users/login/mfa with the TOTP code
  notaire_frontend_edge_bff->>notaire_backend_inbound_userController: Challenge and code
  notaire_backend_inbound_userController->>notaire_backend_security_mfaGate: Verify the code
  notaire_backend_security_mfaGate->>notaire_backend_application_slices_mfa: VerifySecondFactorUseCase
  notaire_backend_application_slices_mfa->>notaire_backend_outbound_totpCipher: Decrypts the secret
  notaire_backend_inbound_userController-->>notaire_frontend_edge_bff: Set-Cookie: httpOnly JWT
  notaire_frontend_edge_bff-->>notary: Dashboard
```
<!-- /likec4-view -->

### Security scanning

`security/run_gates.py --profile local` runs the case catalog before every PR; the release workflows repeat the
scanners on a version tag and weekly.

<!-- likec4-view: securityPipeline -->
```mermaid
---
title: "Security scanning"
---
flowchart TB
  subgraph delivery_workflows["GitHub Actions workflows"]
    delivery_workflows_ci["CI<br/><i>ci.yml</i>"]
    delivery_workflows_securityWf["Security workflows<br/><i>codeql.yml, dast-zap.yml</i>"]
    delivery_workflows_cd["CD<br/><i>cd.yml</i>"]
  end
  delivery_gates_preflight[["Local preflight<br/><i>workspace/sdlc/preflight.sh</i>"]]
  subgraph delivery_securityScans["Security scanning"]
    delivery_securityScans_sca[["SCA and images<br/><i>Trivy, Dependabot</i>"]]
    delivery_securityScans_sast[["SAST<br/><i>Semgrep, CodeQL</i>"]]
    delivery_securityScans_dast[["DAST<br/><i>OWASP ZAP baseline</i>"]]
    delivery_securityScans_supplyChain[["Signed images and SBOM<br/><i>cosign keyless, CycloneDX</i>"]]
    delivery_securityScans_threatModel[["Threat model<br/><i>STRIDE register, Threat Dragon</i>"]]
  end
  subgraph notaireSecurity["Notaire security"]
    notaireSecurity_secretScan["Secret scan"]
    notaireSecurity_runGates["run_gates.py"]
    notaireSecurity_semgrep["Semgrep"]
    notaireSecurity_ruleset["protect-main"]
    notaireSecurity_catalog["Case catalog"]
  end
  github_ghcr["GHCR"]
  subgraph notaire["Notaire"]
    notaire_threats["System threat model"]
  end
  delivery_workflows_ci -- "Runs" --> delivery_securityScans_sca
  delivery_workflows_securityWf -- "Runs CodeQL" --> delivery_securityScans_sast
  delivery_workflows_securityWf -- "Runs ZAP" --> delivery_securityScans_dast
  delivery_workflows_cd -- "Signs and attaches the SBOM" --> delivery_securityScans_supplyChain
  delivery_securityScans_sast -- "Uses the rules of" --> notaireSecurity_semgrep
  delivery_gates_preflight -- "Precedes the PR" --> notaireSecurity_ruleset
  delivery_securityScans_threatModel -- "Checks" --> notaire_threats
  notaireSecurity_catalog -- "Requires STRIDE, LINDDUN and the SR rows" --> notaire_threats
  delivery_workflows_cd -- "Pushes images" --> github_ghcr
  delivery_gates_preflight -- "Runs the local security gate" --> delivery_securityScans
  delivery_securityScans -- "Is run by" --> notaireSecurity_runGates
  notaireSecurity_runGates -- "Local and release gate" --> notaire
  github_ghcr -- "Provides the backend and frontend images" --> notaire
  classDef c_primary fill:#dbeafe,stroke:#1d4ed8,color:#0f172a
  classDef c_amber fill:#fef3c7,stroke:#b45309,color:#0f172a
  classDef c_slate fill:#e2e8f0,stroke:#334155,color:#0f172a
  classDef c_gray fill:#f1f5f9,stroke:#475569,color:#0f172a
  classDef finding fill:#fee2e2,stroke:#b91c1c,stroke-width:2px,stroke-dasharray:6 3,color:#0f172a
  class delivery_gates_preflight,delivery_securityScans_sca,delivery_securityScans_sast,delivery_securityScans_dast,delivery_securityScans_supplyChain,delivery_securityScans_threatModel,notaireSecurity_catalog,notaire_threats c_amber
  class delivery_workflows_ci,delivery_workflows_securityWf,delivery_workflows_cd c_slate
  class notaireSecurity_secretScan,notaireSecurity_runGates,notaireSecurity_semgrep c_gray
  class github_ghcr c_primary
  class notaireSecurity_ruleset finding
```
<!-- /likec4-view -->

## Dependencies Security

This project uses the following security tools:

- **Trivy**: Vulnerability scanner for containers and dependencies
- **SpotBugs**: Static analysis for Java bytecode
- **Dependabot**: Automated dependency updates
- **GitHub Code Scanning**: SAST integration

## Security Best Practices

When deploying Notaire:

1. **Environment Variables**
   - Never commit secrets to version control
   - Use Docker secrets or environment variables
   - Rotate database credentials regularly

2. **Database**
   - Use strong passwords
   - Enable SSL connections
   - Restrict network access

3. **API Security**
   - JWT authentication on every `/api/**` endpoint (see [API Authentication Guide](API-AUTHENTICATION-GUIDE.md))
   - Login brute-force lockout per username (`LoginAttemptService`, counters in the shared `login_attempts` table)
   - Enable HTTPS in production ([HTTPS-TLS-RUNBOOK.md](./HTTPS-TLS-RUNBOOK.md) (stub → fleet))
   - Run the [installation isolation checklist](./INSTALLATION-ISOLATION-CHECKLIST.md) (stub → fleet) before go-live
   - General API rate limiting is not implemented. Only login attempts are throttled (#2010)

4. **Docker**
   - Run containers as non-root
   - Use read-only volumes where possible
   - Scan images before deployment
