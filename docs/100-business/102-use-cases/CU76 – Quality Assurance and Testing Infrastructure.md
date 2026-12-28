# CU76 – Aseguramiento de Calidad e Infraestructura de Pruebas (Quality Assurance and Testing Infrastructure)

## Información del Caso de Uso

| Atributo | Detalle |
|---|---|
| **Caso de Uso** | CU76 – Aseguramiento de Calidad e Infraestructura de Pruebas |
| **Actores** | Equipo de QA, Equipo de Desarrollo, Pipeline CI/CD |
| **Propósito** | Proveer una infraestructura integral de pruebas automatizadas (unitarias, integración y E2E Playwright) y validación de estándares de interfaz gráfica para asegurar la calidad y estabilidad de todas las funcionalidades notariales. |
| **Descripción** | Define las prácticas de prueba, estándares visuales de formularios secuenciales y control de calidad requeridos para validar cada caso de uso y requerimiento del sistema. |
| **Tipo** | Soporte / Calidad |
| **Referencias Cruzadas** | RF #74 (Aspecto visual), RF #75 (Diseño de ventanas), RF #76 (Diseño de campos y combos), RF #77 (Especificación de campos a completar), RF #78 (Uso de colores en la GUI), RF #79 (Seguimiento del trabajo sobre ventanas), RF #80 (Identificación de sesión), RF #86 (Java VM), RF #87 (Sistema operativo), RF #90 (Metodología de desarrollo), RF #91 (Modelo de desarrollo), RF #92 (Lenguaje de programación) |
| **GitHub ID** | #1511, #276, #295, #296, #594, #1047, #1042, #1041, #1043, #1050, #1059, #1066, #1146, #1186, #1185, #1191, #1192, #1252, #1593, #2612 |

## Alcance de Calidad e Interfaz

- Pruebas unitarias de servicios y lógica de dominio con JUnit 5 y Mockito.
- Shared PDF design-system tests (metadata, embedded font, structural raster, headers) for issue #1593.
- Pruebas de integración con base de datos real en contenedores (Testcontainers/PostgreSQL).
- Pruebas End-to-End (E2E) con Playwright para validar flujos de usuario completos.
- Validación de accesibilidad, navegación por teclado (Tab) y formularios secuenciales claros.
- Monitoreo continuo de cobertura de código con JaCoCo (meta ≥ 80%).
- Workflow de performance k6 (`performance-test.yml`) con script en
  `infra/performance/k6/load-test.js`, validación de assets en
  `infra/tests/test_performance_test_assets.py`, y publicación del artefacto
  `k6-load-test-results` / `summary.json` (issue #1047; no es gate por PR).
- Publicación CD a GHCR solo en un tag de versión (`v*` / `notaire-v*`) o
  despacho manual. Un merge a `main` no publica imágenes (issue #2001).
  El SHA publicado es `github.sha` del tag; `:latest` se mueve después del
  tag SHA (issue #1042; `workspace/tests/test_cd_pin_tested_sha.py`).
- Publicación CD de **backend y frontend** a GHCR con SBOM CycloneDX, firma
  cosign keyless y attest del SBOM; proceso semver automatizado
  (release-please) que corta tags `v*`, rueda `CHANGELOG.md` `[Unreleased]`
  y deriva versiones Maven/npm del tag (issue #1043;
  `workspace/tests/test_frontend_ghcr_publish.py`,
  `workspace/tests/test_semver_release_process.py`; runbook
  `docs/300-development/RELEASE.md`).
- Informes CI/CD/E2E publicados como artefactos de Actions,
  `$GITHUB_STEP_SUMMARY` y/o GitHub Pages — **nunca** como commits de bot
  en `docs/wiki/cicd-reports/` (issue #1041;
  `workspace/tests/test_no_bot_report_commits.py`).
- Higiene del repositorio: `.gitignore` sin ban global `*.txt`, `.serena/`
  local-only, PDF del Manual de Usuario vía Release `docs-manuals` (no blob
  ordinario), ADR-022 difiere `git filter-repo` (issue #1050;
  `workspace/tests/test_repo_hygiene.py`).
- OpenSpec lifecycle (RF #90 / #91): after merge, archive shipped changes under
  `docs/openspec/changes/archive/` (sync delta specs when present). Process
  Checks fail CLOSED-issue leftovers and unticked implementation task groups
  3–8 via `workspace/sdlc/check-openspec-archive-hygiene.py` (issue #1252;
  Cloud merge-gate: `docs/300-development/304-ai-sdlc-cloud/CI-MERGE-GATE.md`).

## Ciclo de Verificación de Calidad

| Paso | Actor | Sistema |
|---|---|---|
| 1 | El desarrollador implementa pruebas unitarias e integración siguiendo TDD. | Ejecuta la suite de pruebas locales (`mvn test`, `mvn verify`). |
| 2 | Se realiza un cambio en la interfaz gráfica de usuario. | Se ejecutan las pruebas E2E con Playwright simulando la interacción en formularios. |
| 3 | El autor corre `bash workspace/sdlc/preflight.sh --full` antes del PR. GitHub corre la misma suite en un tag de versión, no en cada PR (#2001). | Valida Checkstyle, SpotBugs, cobertura JaCoCo (ratchet), **ESLint del frontend (bloqueante, incl. jsx-a11y; #1048)** y la suite de tests. |
| 4 | El sistema valida la consistencia visual y de sesión. | Verifica que el nombre del usuario y el estado del trámite se visualicen en todo momento en pantalla. |

## Confiabilidad E2E (Playwright) — #1066

| Regla | Detalle |
|---|---|
| Auto-arranque de datos | Suites E2E crean sus fixtures vía helpers API; no `test.skip()` por tablas vacías. |
| Esperas web-first | Prohibido `waitForTimeout` como espera de corrección; assert sobre UI/URL/respuesta. |
| Skips intencionales | Todo `test.skip` por gap de producto cita un issue abierto. Inventario vivo de **14** skips en TS-0014/16/17/20 cita #1146 (higiene de tracker); el producto sigue en el CU dueño — ver `E2E-TEST-MAPPING.md`. Guard en `testing/tests/test_e2e_reliability.py` (movido desde Vitest en #1192). |
| Retries CI | Como máximo **1** retry en CI; triaje vía `trace: on-first-retry` + artefactos. |

## Confiabilidad suite backend (H2 / unit) — #916

| Regla | Detalle |
|---|---|
| Fixtures de pago | ITs que crean pagos H2 arreglan su propio presupuesto; no hardcodear seed `idBudget=1`. |
| Sin debilitar #848 | El guard de sobrepago CU15 permanece; se estabiliza vía fixtures, no deshabilitando tests. |
| Mega-tests unitarios | `SimpleControllersTest` separa happy path de stubs `RuntimeException("x")`. |
| DirtiesContext | Preferir fixtures aisladas frente a `@DirtiesContext(AFTER_EACH)` blanket. |

## Criterios de Aceptación

- [x] Cobertura de código superior al 80% verificada por JaCoCo.
- [x] Pruebas E2E de Playwright implementadas para los flujos críticos de negocio.
- [x] Interfaz gráfica validada con navegación secuencial por teclado y combos predefinidos.
- [x] Verificación de identificación permanente de sesión de usuario en pantalla.
- [x] Suites E2E se auto-abastecen de datos y no ocultan flakiness con sleeps/retries (#1066).
- [x] Skips intencionales por gap de producto en TS-0014/16/17/20 inventariados (14) con
  cita `#issue` (#1146) y trazabilidad al CU dueño en `E2E-TEST-MAPPING.md`.
- [x] Suite backend full (`mvn test -pl backend-api`) estable: ITs de pago con presupuesto propio y `SimpleControllersTest` sin stubs mezclados (#916).
- [x] Controles icon-only del dashboard exponen nombre accesible traducido (`aria-label`) para tecnologías de asistencia y selectores `getByRole` (WCAG 2.1 SC 4.1.2; issue #1057; E2E TS-0096).
- [x] ESLint del frontend es un gate **bloqueante** en `frontend-ci.yml` y en `workspace/sdlc/preflight.sh` (`eslint src --max-warnings=0` / `npm run lint`), con reglas `jsx-a11y` activas vía `eslint-config-next` (issue #1048; #701 cerrado).
- [x] Workflow semanal de carga k6 operativo (script restaurado, umbrales CU74,
  artefacto `summary.json`; issue #1047; schedule + `workflow_dispatch` únicamente).
- [x] CD en `workflow_run` construye y etiqueta la imagen con el SHA probado por
  CI (`head_sha`), mueve `latest` solo tras ese push, y no publica si CI no fue
  `success` (issue #1042).
- [x] Workflows CI/CD/E2E/PR no commitean informes generados al repositorio;
  `docs/wiki/cicd-reports/` está ignorado y sin tracking; jobs de publicación
  de informes no piden `contents: write` (issue #1041).
- [x] Imagen frontend publicada a GHCR con SBOM + cosign (parity con backend) y
  proceso semver documentado/automatizado con versiones Maven/npm derivadas
  del tag (issue #1043).
- [x] Un corte de producto incluye backend (Maven), frontend (npm) y el esquema
  Flyway (id de migración, no el semver). El tag es `vX.Y.Z` (los cortes
  `notaire-v*` siguen disparando CD). El SBOM de producto y el de base de datos
  se adjuntan al GitHub Release junto con los SBOM de imagen. La versión se ve
  en `/actuator/info`, OpenAPI y el shell, y el historial en GitHub Pages.
  Los hitos son trenes, no tags (issue #1571;
  `docs/300-development/305-project-management/RELEASES.md`,
  `docs/300-development/SBOM.md`).
- [x] La identidad de release es **bloqueante** y sin credenciales: el gate
  `python3 workspace/sdlc/check-product-version-coherence.py` corre en
  `preflight.sh`, CI y CD (`release-identity`); valida Maven/npm/manifest,
  registro, Flyway, tag, los cinco assets, identidad GHCR en compose/Kustomize
  y `app.version` empaquetado. OpenTelemetry `service.version` y el campo de
  log `serviceVersion` salen del jar filtrado; CD adjunta exactamente cinco
  assets o falla; release-please despacha `cd.yml` en el tag con `GH_REPO`
  (sin working tree; issue #1599); backfill no destructivo documentado
  (issue #1591; `docs/300-development/RELEASE-BACKFILL.md`).
- [x] Higiene de repo: ignore rules permiten `requirements.txt`, `.serena/` no
  trackeado, CODEOWNERS sin `frontend-swing`, PDF de usuario fuera de blobs
  ordinarios, ADR-022 con decisión de rewrite (issue #1050).
- [x] Swing E2E retired durably: no `e2e-swing.yml`, workflows must not build
  `frontend-swing` / `deprecated-frontend-swing`, `testing/e2e-swing/`
  hard-deprecated (no CI wiring), live docs point to Playwright (issue #811;
  ADR-012).
- [x] Cadenas de UI de páginas gap (workflows, roles, suplencias, reportes,
  items) y leftovers de login resueltas vía next-intl / `messages/{es,en}.json`
  (ADR-015; issue #1059; unit `i18n.test.ts` + TS-0040 EN titles).
