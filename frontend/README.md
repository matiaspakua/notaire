# Notaire — Frontend

Modern web frontend for the Notaire notary management system. Replaces the Java Swing client.

## Stack

| Technology | Version | Purpose |
|------------|---------|---------|
| Next.js | 15 | App Router SSR/CSR |
| TypeScript | 5.x | Type safety |
| Tailwind CSS | 4.x | Styling |
| TanStack React Query | 5.x | Server state / API calls |
| Zustand | 5.x | Client state (auth) |
| Vitest | 2.x | Unit tests |
| Playwright | 1.x | E2E tests |

## Prerequisites

- Node.js 22+
- Backend running at `http://localhost:8080` (see root `workspace/stack/start.sh`)

## Setup

```bash
cd frontend
cp .env.local.example .env.local   # adjust API URL if needed
npm install
npm run dev                         # http://localhost:3000
```

## Available Scripts

```bash
npm run dev         # Development server
npm run build       # Production build
npm run start       # Production server
npm run lint        # ESLint (flat config, zero-warning gate)
npm run typecheck   # TypeScript type-check (tsc --noEmit)
npm run test        # Vitest unit tests
npm run test:watch  # Watch mode
npm run openapi:types        # Regenerate src/types/api.generated.ts from OpenAPI (#1260)
npm run openapi:types:check  # Fail if committed generated types are stale (CI)
```

API types: see [`docs/200-architecture/203-design/FRONTEND-OPENAPI-TYPES.md`](../docs/200-architecture/203-design/FRONTEND-OPENAPI-TYPES.md).

Playwright E2E is maintained in the notaire-testing satellite, not in this module. Clone it and set
`NOTAIRE_TESTING_ROOT`, then run `cd "$NOTAIRE_TESTING_ROOT/e2e" && npm test` (see
[`testing/README.md`](../testing/README.md)).

## Modules Implemented

| Module | CU Coverage | Path |
|--------|-------------|------|
| Login | CU — Auth | `/login` |
| Dashboard | — | `/dashboard` |
| Managements | CU02, CU13–16, CU19, CU53 | `/dashboard/managements` |
| Budgets | CU01, CU39, CU45, CU49, CU55, CU60 | `/dashboard/budgets` |
| People | CU17, CU18, CU21, CU41, CU46, CU48, CU51, CU54, CU61 | `/dashboard/people` |
| Deeds | CU05–08, CU52, CU62 | `/dashboard/deeds` |
| Payments | CU15, CU47 | `/dashboard/payments` |
| Protocol | CU24, CU28, CU63 | `/dashboard/protocol` |
| Administration | — | `/dashboard/administration` |
| → Users | CU20, CU21, CU23 | `/dashboard/administration/users` |
| → Concepts | CU29, CU66 | `/dashboard/administration/concepts` |
| → Document types | CU27, CU65 | `/dashboard/administration/documents` |
| → Folios | CU28, CU40, CU58, CU68 | `/dashboard/administration/folios` |
| → Procedure types | CU26, CU57, CU64 | `/dashboard/administration/procedures` |
| → Management statuses | CU67 | `/dashboard/administration/management-statuses` |
| → Templates | CU39, CU49, CU55 | `/dashboard/administration/templates` |

## API

All API calls go through `src/lib/api-client.ts` — never use `fetch()` directly in components.

The browser always calls same-origin `/api/v1`. The App Router Route Handler
(`src/app/api/v1/[...path]`) proxies to the Spring backend using **server-only**
`BACKEND_URL` at request time (issue #1055). Do not bake Docker-internal hosts
into `NEXT_PUBLIC_*` build args.

Local / Docker examples:

```bash
# Local Next.js (copy frontend/.env.local.example → .env.local)
BACKEND_URL=http://localhost:8080/api/v1

# Compose / container runtime
BACKEND_URL=http://backend:8080/api/v1
```

Browser OpenTelemetry (#1739): set `NEXT_PUBLIC_OTEL_TRACES_ENABLED=true` (Compose
defaults on). The layout passes the flag to a client tracer
(`service.name=notaire-frontend`); the browser posts OTLP to same-origin
`/api/otlp/v1/traces`, which proxies via server-only
`OTEL_EXPORTER_OTLP_TRACES_ENDPOINT` to the collector. Do not point the browser
at Docker collector hostnames.

## Architecture

```text
src/
├── app/            # Next.js App Router pages (+ api/v1 BFF Route Handler)
├── components/
│   ├── ui/         # shadcn/ui primitives
│   ├── layout/     # Sidebar, header
│   └── shared/     # DataTable, ConfirmDialog
├── hooks/          # React Query hooks (one per resource)
├── lib/            # api-client, backend-proxy, query-client, utils
├── store/          # Zustand stores
└── types/          # TypeScript interfaces matching backend DTOs
```

## Docker

```bash
docker build -t notaire-frontend -f frontend/Dockerfile frontend/
docker run --rm -p 3000:3000 \
  -e BACKEND_URL=http://backend:8080/api/v1 \
  notaire-frontend
```

Or use `bash workspace/stack/start.sh` / `docker compose up` from the project root
(compose sets runtime `BACKEND_URL` for the frontend service).
