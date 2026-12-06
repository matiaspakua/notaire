# architecture-as-code Specification

## Purpose
El modelo LikeC4 de Notaire se genera desde el código y falla el chequeo cuando un módulo o un paquete nuevo no está trazado, o cuando falta una vista que la documentación promete.

## Requirements

### Requirement: Model traces every module and package

The architecture model SHALL contain a `// trace:` line for every module path in `workspace/modules.yaml` and for every direct child directory of `backend-api/.../application/usecase`, `backend-api/.../adapter/in/web` and `frontend/src/core`. The drift check MUST exit 1 when one of those paths is absent, and MUST name it.

#### Scenario: A package the model does not trace fails the check

- **WHEN** the drift check is given a model that traces `frontend/src/core/auth` and the required list also contains `frontend/src/core/payment`
- **THEN** the result lists `frontend/src/core/payment` and no other path

#### Scenario: The repository model matches the tree

- **WHEN** the drift check reads `architecture/likec4/src` and the current tree
- **THEN** no required path is missing and every promised view id is declared

### Requirement: Promised views exist

The model SHALL declare the views `index`, `context`, `containers`, `backend`, `frontend`, `modManagement`, `modPeople`, `modDocuments`, `modProtocol`, `modMoney`, `modReports`, `modAuth`, `security`, `testing`, `factory`, `loginJwt`, `createManagement`, `archiveOnHold`, `pdfReport`, `intentLoop`, `dev`, `prod`, `staging` and `cloud`. `likec4 validate` MUST exit 0 on `architecture/likec4`.

#### Scenario: A missing view is reported

- **WHEN** the view scan is given a file that only declares `view index` and the required list also contains `context`
- **THEN** the result lists `context`

### Requirement: Unreadable internals stay marked

An element whose source tree was not available when the model was written SHALL carry the `todo` tag. The drift check MUST report a traced path that is not on disk and MUST NOT fail only because that path is absent.

#### Scenario: A missing submodule path is reported and does not fail the match

- **WHEN** the model traces `framework/ai-sdlc/factory-dashboard` and that directory is not in the checkout
- **THEN** the drift report lists that path as not on disk and the missing-from-model list stays empty if every on-disk required path is traced
