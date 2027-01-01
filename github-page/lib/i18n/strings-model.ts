/** Spanish for the LikeC4 architecture model page and views (#2483). Keys come from lib/architecture-model.json. */
import { pair } from "./es";

// Page
pair("Architecture model", "Modelo de arquitectura");
pair(
  "One LikeC4 model, written from the code, draws every architecture view on this site and in the repository docs. A gap found while writing it is a red finding with its GitHub Issue.",
  "Un solo modelo LikeC4, escrito a partir del código, dibuja todas las vistas de arquitectura de este sitio y de la documentación del repositorio. Cada brecha encontrada al escribirlo es un hallazgo en rojo con su Issue de GitHub.",
);
pair(
  "LikeC4 model of the system, every view and the findings.",
  "Modelo LikeC4 del sistema, todas sus vistas y los hallazgos.",
);
pair("Open the interactive model", "Abrir el modelo interactivo");
pair("Open this view in the interactive model", "Abrir esta vista en el modelo interactivo");
pair("Findings", "Hallazgos");
pair(
  "What the code or the deployment still gets wrong, as the model shows it.",
  "Lo que el código o el despliegue todavía hacen mal, tal como lo muestra el modelo.",
);
pair("Finding", "Hallazgo");
pair("Detail", "Detalle");
pair("How the views are made", "Cómo se generan las vistas");
pair("Context and containers", "Contexto y contenedores");
pair("Inside the hexagons", "Dentro de los hexágonos");
pair("Components by module", "Componentes por módulo");
pair("Use cases step by step", "Casos de uso paso a paso");
pair("Testing and delivery", "Pruebas y entrega");
pair("Infrastructure", "Infraestructura");
pair("Views from the architecture model", "Vistas del modelo de arquitectura");
pair(
  "Every view of the architecture model, and its findings",
  "Todas las vistas del modelo de arquitectura y sus hallazgos",
);

// View titles and descriptions
pair("System landscape", "Panorama del sistema");
pair(
  "The repositories around Notaire: product, infrastructure, security, tests, and the factory with RepoLens.",
  "Los repositorios alrededor de Notaire: producto, infraestructura, seguridad, pruebas y la fábrica con RepoLens.",
);
pair("System context", "Contexto del sistema");
pair(
  "Who uses Notaire at run time and which systems it depends on. The factory does not run inside the product.",
  "Quién usa Notaire en ejecución y de qué sistemas depende. La fábrica no corre dentro del producto.",
);
pair("Containers", "Contenedores");
pair(
  "Runtime building blocks of Notaire and the observability stack around them.",
  "Los bloques de ejecución de Notaire y el stack de observabilidad que los rodea.",
);
pair("Backend hexagon", "Hexágono del backend");
pair(
  "Ports and Adapters in backend-api (ADR-030). Amber and red boxes are measured debt with their Issues.",
  "Puertos y adaptadores en backend-api (ADR-030). Las cajas ámbar y rojas son deuda medida con sus Issues.",
);
pair("Components: managements", "Componentes: gestiones");
pair("Complete case, folder and archive. CU02, CU16 and CU85.", "Caso completo, carpeta y archivo. CU02, CU16 y CU85.");
pair("Components: people and users", "Componentes: personas y usuarios");
pair("Person, user, identification and second factor.", "Persona, usuario, identificación y segundo factor.");
pair("Components: documents", "Componentes: documentos");
pair("Submitted documents, copies, items and testimonies.", "Documentos presentados, copias, ítems y testimonios.");
pair("Components: protocol", "Componentes: protocolo");
pair(
  "Deed, folio, notebook, property and registration draft.",
  "Escritura, folio, cuaderno, inmueble y minuta de inscripción.",
);
pair("Components: budget and payment", "Componentes: presupuesto y pago");
pair("Budgets, concepts and payments.", "Presupuestos, conceptos y pagos.");
pair("Components: PDF reports", "Componentes: reportes PDF");
pair(
  "From the button in Reports to PDFBox. CU24 and the rest of GET /api/v1/reports.",
  "Del botón en Reportes a PDFBox. CU24 y el resto de GET /api/v1/reports.",
);
pair("Components: authentication", "Componentes: autenticación");
pair(
  "httpOnly cookie, JWT, quota, second factor and revocation. CU84.",
  "Cookie httpOnly, JWT, cuota, segundo factor y revocación. CU84.",
);
pair("Frontend hexagon", "Hexágono del frontend");
pair(
  "Next.js UI, core, HTTP adapters and the server-side edge (ADR-030).",
  "UI de Next.js, núcleo, adaptadores HTTP y el borde del lado del servidor (ADR-030).",
);
pair("Observability", "Observabilidad");
pair(
  "Metrics, logs, traces, probes and alerts around the application (infra/observability).",
  "Métricas, logs, trazas, sondas y alertas alrededor de la aplicación (infra/observability).",
);
pair("Security controls", "Controles de seguridad");
pair(
  "Controls along the request path and on stored data, by trust area, with the STRIDE, LINDDUN and Threat Dragon artifacts (CU78).",
  "Controles a lo largo del camino de la petición y sobre los datos guardados, por zona de confianza, con los artefactos STRIDE, LINDDUN y Threat Dragon (CU78).",
);
pair("Security scanning", "Escaneo de seguridad");
pair(
  "The local security gate (security/run_gates.py) and the release workflows that repeat it.",
  "La gate de seguridad local (security/run_gates.py) y los workflows de release que la repiten.",
);
pair("Tests", "Pruebas");
pair("Which suite verifies which part of the system (CU76).", "Qué suite verifica qué parte del sistema (CU76).");
pair("AI SDLC factory", "Fábrica AI SDLC");
pair(
  "The kit, the Notaire profile and RepoLens, as they are in the code of the submodules.",
  "El kit, el perfil de Notaire y RepoLens, tal como están en el código de los submódulos.",
);
pair("Architecture findings", "Hallazgos de arquitectura");
pair(
  "Debt and gaps this model shows, each with its Issue.",
  "Deuda y brechas que muestra este modelo, cada una con su Issue.",
);
pair("Request through both hexagons", "Una petición a través de los dos hexágonos");
pair(
  "A clerk saves a payment: page, core, BFF, security chain, use case, persistence.",
  "Un empleado guarda un pago: página, núcleo, BFF, cadena de seguridad, caso de uso, persistencia.",
);
pair("Login, JWT and revocation", "Inicio de sesión, JWT y revocación");
pair(
  "POST /api/v1/users/login is a public path: it crosses the security chain without a session. Then the httpOnly cookie, and the logout that revokes the JWT. CU84.",
  "POST /api/v1/users/login es una ruta pública: cruza la cadena de seguridad sin sesión. Después, la cookie httpOnly y el cierre de sesión que revoca el JWT. CU84.",
);
pair("Login with MFA", "Inicio de sesión con MFA");
pair(
  "POST /api/v1/users/login, then /login/mfa when the role requires TOTP (ADR-032, CU84).",
  "POST /api/v1/users/login y luego /login/mfa cuando el rol exige TOTP (ADR-032, CU84).",
);
pair("Create a management", "Crear una gestión");
pair(
  "The page confirms the complete case: management, procedure and a folder in state Activa. POST /managements without complete-case creates no folder.",
  "La página confirma el caso completo: gestión, trámite y una carpeta en estado Activa. POST /managements sin complete-case no crea carpeta.",
);
pair("Archive with a folder on hold", "Archivar con una carpeta en espera");
pair(
  "Putting a folder on hold is its own request. Archiving without confirmation conflicts while a folder is in state Espera. Confirming archives the management and every folder. Each request crosses the same security chain. CU16 and CU85.",
  "Poner una carpeta en espera es una petición aparte. Archivar sin confirmación da conflicto mientras haya una carpeta en estado Espera. Al confirmar se archivan la gestión y todas sus carpetas. Cada petición cruza la misma cadena de seguridad. CU16 y CU85.",
);
pair("PDF report", "Reporte PDF");
pair(
  "The index book (CU24) takes the same path as the rest of GET /api/v1/reports: ReportService and PDFBox.",
  "El libro índice (CU24) sigue el mismo camino que el resto de GET /api/v1/reports: ReportService y PDFBox.",
);
pair("Intent loop with RepoLens", "Ciclo de un intent con RepoLens");
pair(
  "Issue, Gate 1, lookup with RepoLens, failing test, local preflight and pull request.",
  "Issue, Gate 1, búsqueda con RepoLens, test que falla, preflight local y pull request.",
);
pair("Deployment: development", "Despliegue: desarrollo");
pair("docker-compose.yml plus the observability compose.", "docker-compose.yml más el compose de observabilidad.");
pair("Deployment: production", "Despliegue: producción");
pair(
  "docker-compose.prod.yml: the proxy is the only published port. TLS ends in front of the proxy.",
  "docker-compose.prod.yml: el proxy es el único puerto publicado. TLS termina delante del proxy.",
);
pair("Deployment: staging (Kubernetes)", "Despliegue: staging (Kubernetes)");
pair(
  "Kustomize base and staging overlay, namespace notaire.",
  "Base de Kustomize y overlay de staging, namespace notaire.",
);
pair("Deployment: production on Kubernetes", "Despliegue: producción en Kubernetes");
pair(
  "Kustomize base and production overlay, namespace notaire. TLS ends in front of the proxy.",
  "Base de Kustomize y overlay de producción, namespace notaire. TLS termina delante del proxy.",
);
pair("Deployment: Cursor Cloud", "Despliegue: Cursor Cloud");
pair(
  "docker-compose.cloud.yml: the host network, for nested Docker.",
  "docker-compose.cloud.yml: la red del host, para Docker anidado.",
);
pair("CI/CD and quality gates", "CI/CD y gates de calidad");
pair(
  "From Gate 1 to the release: the local preflight is the pull request gate, the workflows run on release tags.",
  "De la Gate 1 al release: el preflight local es la gate del pull request, los workflows corren en los tags de release.",
);

// Findings
pair("Ports that speak web DTOs", "Puertos que hablan DTO web");
pair(
  "Ports of document and workflow that import com.licensis.notaire.dto (#2350). ArchUnit R8 stops new ones.",
  "Puertos de document y workflow que importan com.licensis.notaire.dto (#2350). ArchUnit R8 impide que aparezcan nuevos.",
);
pair("Contexts without a domain model", "Contextos sin modelo de dominio");
pair(
  "budget, catalog, report and documentcosttemplate: their ports carry view records and the rules sit in the adapters (#2486).",
  "budget, catalog, report y documentcosttemplate: sus puertos llevan records de vista y las reglas están en los adaptadores (#2486).",
);
pair("Legacy JPA model", "Modelo JPA heredado");
pair(
  "Entities and Spring Data repositories that still live outside adapter.out.persistence (#2486).",
  "Entidades y repositorios de Spring Data que todavía viven fuera de adapter.out.persistence (#2486).",
);
pair("Issue #2490, open", "Issue #2490, abierto");
pair(
  "ReportService → Inbound ports: ReportService implements GenerateReportsUseCase",
  "ReportService → Puertos de entrada: ReportService implementa GenerateReportsUseCase",
);
pair(
  "An inbound port implemented inside an outbound adapter (#2486).",
  "Un puerto de entrada implementado dentro de un adaptador de salida (#2486).",
);
pair("Data on emptyDir: lost on every pod restart.", "Datos en emptyDir: se pierden en cada reinicio del pod.");

// How the views are made
pair(
  "The model lives in architecture/likec4 (ADR-033), one file per concern. Its counts and versions are read from the code.",
  "El modelo vive en architecture/likec4 (ADR-033), un archivo por tema. Sus conteos y versiones se leen del código.",
);
pair(
  "npm run generate turns each computed view into Mermaid for the Markdown docs and for this page. npm run check fails when the model, a copy or a finding no longer matches the code.",
  "npm run generate convierte cada vista calculada en Mermaid para los docs en Markdown y para esta página. npm run check falla cuando el modelo, una copia o un hallazgo ya no coincide con el código.",
);
pair(
  "The Pages build publishes the interactive LikeC4 site next to this page.",
  "El build de Pages publica el sitio interactivo de LikeC4 junto a esta página.",
);

// Diagram labels long enough to read as English prose (MermaidDiagram swaps them in Spanish)
pair("Maps to the entity", "Mapea a la entidad");
pair("Forwards with the httpOnly cookie", "Reenvía con la cookie httpOnly");
pair("POST /api/v1/users/login/mfa with the TOTP code", "POST /api/v1/users/login/mfa con el código TOTP");
pair("Proxies /api/v1 with the httpOnly JWT cookie", "Hace de proxy de /api/v1 con la cookie JWT httpOnly");
pair("Reads and writes, Flyway migrates on start", "Lee y escribe, Flyway migra al arrancar");
pair("Runs the suites the branch touches", "Corre las suites que toca la rama");
pair("Manages deeds, protocol and budgets", "Gestiona escrituras, protocolo y presupuestos");
pair("Runs managements, payments and testimonies", "Lleva gestiones, pagos y testimonios");
pair("Administers users, roles, catalogs and audit", "Administra usuarios, roles, catálogos y auditoría");
pair("Would delegate assistant questions", "Delegaría las preguntas del asistente");
pair("Inspects, only in development", "Inspecciona, solo en desarrollo");
pair(
  "Forwards only /actuator/health, other actuator paths answer 404",
  "Reenvía solo /actuator/health, las demás rutas de actuator responden 404",
);
pair(
  "Login, with the MFA key, the MFA policy and COOKIE_SECURE set in production",
  "Inicio de sesión, con la clave MFA, la política de MFA y COOKIE_SECURE definidas en producción",
);
