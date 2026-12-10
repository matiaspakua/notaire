# Arquitectura de Notaire (LikeC4)

Modelo único de la arquitectura, escrito desde el código. Los diagramas salen de este modelo: no se dibujan a mano.

Issue [#2531](https://github.com/matiaspakua/notaire/issues/2531), caso de uso CU76. La decisión de usar LikeC4 está en [ADR-033](../../docs/200-architecture/202-ADR/ADR-033-likec4-architecture-model.md). El modelo anterior, en [`docs/200-architecture/210-architecture-model`](../../docs/200-architecture/210-architecture-model/README.md), sigue generando las copias Mermaid de esa decisión. Este directorio es el modelo completo de después del split.

## Qué hay en cada archivo

| Archivo | Contenido |
|---------|-----------|
| `src/spec.c4` | Kinds, tags y tipos de relación |
| `src/landscape.c4` | Personas, el producto y los repos del split |
| `src/backend.c4` | Hexágono del backend y un componente por caso de uso |
| `src/frontend.c4` | Borde, páginas y un componente por contexto de `frontend/src/core` |
| `src/security.c4` | Límites de confianza, STRIDE, LINDDUN y Threat Dragon |
| `src/testing.c4` | Qué suite ejercita qué contenedor |
| `src/factory.c4` | Fábrica AI SDLC y RepoLens |
| `src/deployment.c4` | Desarrollo, producción, staging y Cursor Cloud |
| `src/views.c4` | Vistas, incluidos los flujos dinámicos |

Un elemento existe porque hay código, configuración o un documento que lo nombra. Si el árbol no se pudo leer (los submódulos `draclab/ai_sdlc` y `draclab/repolens` no estuvieron disponibles al escribir esto), el elemento lleva la etiqueta `todo` y el borde punteado. `planned` es algo especificado y no implementado. `finding` es una deuda con Issue.

## Cómo editarlo

1. Cambia el `.c4` que corresponde. No edites un diagrama exportado.
2. Si agregás un módulo en `workspace/modules.yaml`, un paquete en `application/usecase`, un paquete en `adapter/in/web` o un contexto en `frontend/src/core`, agregá una línea `// trace: <ruta>` junto al elemento. El chequeo de deriva falla si falta.
3. Enlazá el elemento al archivo con `link`. `navigateTo <id>` en una relación abre un flujo dinámico (login, alta, archivo, PDF o el bucle de la fábrica).

## Comandos

Desde este directorio. La versión de LikeC4 está fijada en `package.json` (1.60.0, la misma que ya valida el modelo de ADR-033).

```bash
cd architecture/likec4
npm ci
npm run dev            # vista previa: npx likec4 start, en http://localhost:5173
npm run validate       # el modelo no compila: sale 1
npm run drift          # módulos y paquetes del código contra las trazas
npm test               # el chequeo de deriva
npm run check          # validate + test + drift
npm run build          # sitio estático en dist/site
npm run export:png     # dist/png, una imagen por vista
```

`npm run dev` es `likec4 start`. Hace falta Node 22. La exportación PNG abre un navegador: la primera vez LikeC4 descarga Chromium. Esta versión del CLI no exporta SVG (`likec4 export` ofrece png, jpg, json, drawio y markdown).

El preflight corre `npm run drift` siempre (no instala nada) y `npm run validate` cuando el cambio toca el sitio o este directorio.

## Vistas

Paisaje (`index`), contexto, contenedores, backend, frontend, un componente por módulo principal (gestión, personas, documentos, protocolo, dinero, informes, autenticación), seguridad, pruebas, fábrica, cuatro despliegues y cinco flujos:

| Id | Flujo |
|----|--------|
| `loginJwt` | Login, cookie httpOnly, JWT y revocación al salir |
| `createManagement` | Alta completa de una gestión, con carpeta Activa |
| `archiveOnHold` | Carpeta en espera y archivo que pide confirmación |
| `pdfReport` | Libro de índices, el mismo camino que el resto de los PDF |
| `intentLoop` | Issue, OpenSpec, RepoLens, preflight y pull request |

En el sitio publicado, una vista es `/notaire/architecture/#/view/<id>/`.

## Qué no entra acá

Los ciclos de vida del dominio, los casos de uso uno por uno, las secuencias por CU y el modelo de datos siguen en Mermaid ([ADR-027](../../docs/200-architecture/202-ADR/ADR-027-mermaid-diagrams.md)). Los `.puml` de [`docs/200-architecture/204-diagrams`](../../docs/200-architecture/204-diagrams/README.md) son legado.
