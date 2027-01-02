# TODO — Nutricional Coach (MVP)

## Hasta el MVP

### Backend (HECHO, verificado — 40/40 tests verdes)
- [x] `GET /api/v1/pacientes` — listar solo activos, paginación page/size (suite 40/40 verdes)
- [x] `GET /api/v1/pacientes/{id}` — obtener paciente por ID (200/404)
- [x] `POST /api/v1/pacientes` — alta de paciente (201 Created + Location, 400 sin nombre/email)
- [x] `DELETE /api/v1/pacientes/{id}` — soft-delete (activo=false + fechaBaja, 204/404)
- [x] `POST /api/v1/pacientes/{id}/mediciones` — registrar medición (201 Created + Location)
- [x] `GET /api/v1/pacientes/{id}/mediciones` — listar mediciones de un paciente (200)
- [x] `GET /api/v1/revisiones` y `GET /api/v1/revisiones/{id}` — revisiones mensuales (200/404)
- [x] `POST /api/v1/pacientes/{id}/revisiones` — crear revisión con deltas y ruta alineada con OpenAPI + CORS `:4200` (201 Created + Location)
- [x] `GET /api/v1/revisiones/{id}/pdf` — descargar PDF de plan de dieta/entreno (OpenPDF, 200/404)
- [x] `GET /api/v1/recordatorios` — listar recordatorios pendientes (200 con lista RecordatorioDTO)
- [x] `PATCH /api/v1/recordatorios/{id}` — actualizar feedback del paciente (200/404)

### Frontend Angular 18 (`npm run dev`) — HECHO, verificado (14/14 tests verdes)
- [x] T1: Generar proyecto Angular 18 (carpeta `frontend/`, routing, CSS, npm)
- [x] T2: Servicio HTTP base `http://localhost:8080/api/v1` (`core/api.config.ts`, `core/api.service.ts`, `provideHttpClient()` en `app.config.ts`)
- [x] T3: Páginas de pacientes (alta S1, listar S2, detalle S3)
- [x] T4: Soft-delete de paciente (S4)
- [x] T5: Mediciones biométricas por paciente (S5, S6)
- [x] T6: Revisiones mensuales (listar S7, crear S8, descargar PDF S9)
- [x] T7: Recordatorios pendientes + actualizar feedback (S10, S11)
- [x] T8: Tests que pinchen cada endpoint (200/201/404) (S1-S11)
- [x] T9: Documentar dificultades y comandos en `docs/CHANGELOG.md` (S1-S11)

### Hecho (Día 17 — 2026-11-12)
- [x] **Alinear ruta `POST /api/v1/pacientes/{id}/revisiones` en `RevisionController.java` y habilitar CORS (`http://localhost:4200`):** Ajustado `@RequestMapping("/api/v1")` en `RevisionController`, añadido `@CrossOrigin(origins = "http://localhost:4200")` en los 4 controladores REST y verificado con `MockMvc` (`40/40` tests verdes).

### Hecho (Día 18 — 2026-11-13)
- [x] **Release / PR #1 MVP mergeado en `main`:**
  - Verificadas suites completas: Backend 40/40 tests verdes (`mvn21.cmd test`) y Frontend 14/14 tests Jasmine/Karma verdes en `ChromeHeadless` con `tsc --noEmit` limpio.
  - Creado Pull Request #1 en GitHub (`https://github.com/Alvar0dev/Nutricional-Coach/pull/1`) mediante `gh pr create` con token de Git Credential Manager.
  - Pull Request #1 mergeado en `main` en GitHub (commit `462393a`).
  - Sincronizado `main` local (`git pull origin main`, fast-forward de 16 commits).
  - Creada rama aislada de trabajo `feat/springboot-entrypoint-h2` para el arranque local.
  - Diagnosticada necesidad de `com.h2database:h2` en `pom.xml`, `@SpringBootApplication` y `application.properties`.

### Hecho (Día 19 — 2026-11-14)
- [x] **1. Dependencia H2, punto de entrada `@SpringBootApplication` y `application.properties`:** Agregado `com.h2database:h2` a `pom.xml`, creada `com.nutricionalcoach.NutricionalCoachApplication`, configurado `src/main/resources/application.properties` (`jdbc:h2:mem:nutricionaldb`, `/h2-console`, `ddl-auto=update`), anotadas las 4 entidades JPA (`@Entity`, `@Table`, `@Id`), ajustado `RevisionController.crearRevision` para propagar `@PathVariable id` al DTO cuando no viene en el body, y creado `NutricionalCoachApplicationTest` (suite **41/41 tests verdes**).
- [x] **2. Prueba E2E en vivo (`:4200` ↔ `:8080`):** Levantados backend (`mvn21.cmd spring-boot:run` en `:8080`) y frontend (`npm start` en `:4200`), validando en vivo H2 Console (`200`), alta y listado de pacientes (`201`/`200` + CORS `:4200`), registro y consulta de mediciones (`201`/`200`), creación de revisión mensual y descarga de PDF OpenPDF (`201`/`200 application/pdf`, `1115 bytes`), recordatorios (`200`) y baja lógica soft-delete (`204`).

### Hecho (Día 20 — 2026-11-16)
- [x] **1. Infra / Entorno Cloud (`.env` y `.env.example`):** Creadas la plantilla `.env.example` (versionada) y `.env` local (ignorada por git) con `DB_URL`, `DB_DRIVER`, `DB_USER`, `DB_PASSWORD`, `AWS_REGION`, `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY` y `AWS_S3_BUCKET`, parametrizando `src/main/resources/application.properties` (`spring.config.import=optional:file:.env[.properties]`) con fallback por defecto a H2 en memoria y verificado en `NutricionalCoachApplicationTest.resolvesCloudEnvironmentPlaceholdersWithH2Fallback` (suite **42/42 tests verdes**).
- [x] **3. Datos semilla para Demo (`DataInitializer` en perfil `local`):** Creado `com.nutricionalcoach.config.DataInitializer` (`@Profile("local")`) idempotente que precarga 1 paciente (`pac-demo-1`), 2 mediciones (`med-demo-1`, `med-demo-2`), 1 revisión (`rev-demo-1` con descarga PDF) y 1 recordatorio `PENDIENTE` (`rec-demo-1`), verificado en `DataInitializerTest` con BD H2 aislada (suite **43/43 tests verdes**).
- [x] **2. Pull Request y Merge a `main` (`feat/springboot-entrypoint-h2` → `main`):** PR #2 con punto de entrada Spring Boot, configuración H2, test E2E, entorno Cloud/`.env` y `DataInitializer` demo creado, mergeado en `main` (`033bb28`) y sincronizado localmente.

### Hecho (Día 21 — 2026-11-17)
- [x] **1. Driver PostgreSQL y perfil `prod` para AWS RDS:** Añadida dependencia `org.postgresql:postgresql` (`scope=runtime`) en `pom.xml`, creado `src/main/resources/application-prod.properties` (H2 console deshabilitada, `org.postgresql.Driver`, `DB_URL`/`DB_USER`/`DB_PASSWORD` y `ddl-auto=${PROD_JPA_DDL_AUTO:validate}`) y verificado en `ProdProfileConfigTest` (suite **45/45 tests verdes**).

### Hecho (Día 22 — 2026-11-18)
- [x] **1. Pull Request y Merge a `main` (`feat/aws-rds-prod-profile` → `main`):** Creado y mergeado PR #3 (`https://github.com/Alvar0dev/Nutricional-Coach/pull/3`, commit `897831f`), `main` sincronizada localmente y abierta rama `feat/pdf-storage-service`.
- [x] **2. Almacenamiento de PDFs en AWS S3 / local (`PdfStorageService`):** Extraída interfaz `PdfStorageService` con `LocalPdfStorageService` (por defecto, `aws.s3.enabled=false`) y `S3PdfStorageService` (`aws.s3.enabled=true`, URI `s3://<bucket>/revisiones/revision-<id>.pdf`), conectada en `RevisionServiceImpl` y verificada en `PdfStorageServiceTest` (suite **49/49 tests verdes**).

### Hecho (Día 23 — 2026-11-19)
- [x] **1. Pull Request #4 y Merge a `main` (`feat/pdf-storage-service` → `main`):** Creado y mergeado PR #4 (`https://github.com/Alvar0dev/Nutricional-Coach/pull/4`, commit `197983d`) y sincronizada `main` localmente.
- [x] **2. Empaquetado de producción y guía AWS Free Tier (`aws Tutorial.md`):** Cambiado `API_BASE_URL` a `'/api/v1'` en `frontend/src/app/core/api.config.ts` (compatible con `proxy.conf.json` y Nginx) con test TDD en `api.config.spec.ts`; validados `mvn21.cmd clean package` (**49/49 verdes**, `target/nutricional-coach-1.0.0-SNAPSHOT.jar`), `tsc --noEmit`, `ng test` (**15/15 verdes**) y `npm run build` (`frontend/dist/frontend/`); creada guía `aws Tutorial.md` y actualizado `DEV_RUNBOOK.md`.

### Hecho (Día 24 — 2026-11-20)
- [x] **1. Pull Request #5 y Merge a `main` (`feat/prod-packaging-aws-guide` → `main`):** Creado y mergeado PR #5 (`https://github.com/Alvar0dev/Nutricional-Coach/pull/5`, commit `e982e88`), sincronizada `main` localmente y abierta rama `docs/aws-local-emulator-tutorial`.
- [x] **2. Guía del Emulador AWS Local ($0 con Docker) en `aws Tutorial.md`:** Documentada la Parte 1 completa (`postgres:16-alpine` + `localstack/localstack` S3 + `nginx:alpine`), tabla comparativa local vs AWS real, ruta explícita de Java 21, flujo `PROD_JPA_DDL_AUTO=update` → `validate` y pruebas E2E/S3 locales.

### Hecho (Día 25 — 2026-11-21)
- [x] **1. Pull Request #6 y Merge a `main` (`docs/aws-local-emulator-tutorial` → `main`):** Creado y mergeado PR #6 (`https://github.com/Alvar0dev/Nutricional-Coach/pull/6`, commit `9e4b203`) y sincronizada `main` localmente (`e982e88..9e4b203`).
- [x] **2 (Preparación). Laboratorio Docker en `C:\lab-aws-nutricional\`:** Verificados artefactos compilados (`target/nutricional-coach-1.0.0-SNAPSHOT.jar` y `frontend/dist/frontend/browser/index.html`), binario Java 21 y puertos libres (`80, 4566, 5432, 8080`); creados `C:\lab-aws-nutricional\nginx.conf` y `C:\lab-aws-nutricional\docker-compose.yml` validados offline con `docker compose config --quiet`.

### Hecho (Día 26 — 2026-11-24 / 2026-11-25)
- [x] **1. Arrancar Docker Desktop, levantar emulador AWS local ($0) y crear bucket S3:** Ajustado `C:\lab-aws-nutricional\docker-compose.yml` a `localstack/localstack:4.14.0` (sin token obligatorio) y puerto `14566:4566` (evitando exclusión WinNAT `4484–4583`), levantados y verificados los 3 contenedores (`postgres_rds_mock` healthy `:5432`, `nginx_ec2_mock` HTTP `200` `:80`, `localstack_s3` healthy `14566:4566` con S3 disponible) y creado bucket `s3://nutricional-coach-pdfs` (`eu-west-1`). Actualizada la guía `aws Tutorial.md` con estos hallazgos.

### Hecho (Día 27 — 2026-11-26)
- [x] **Planificación de TODOs 1–4 y matriz documental ODD:** Auditados `pom.xml`, `application-prod.properties`, `S3PdfStorageService.java`, `DEV_RUNBOOK.md`, `PROJECT_INDEX.md` y `docs/organizacion-documentacion.md`; reemplazado gotcha obsoleto en `DEV_RUNBOOK.md`.
- [x] **TODO 1 (Re-arranque y verificación en vivo del emulador AWS local):** Comprobadas exclusiones WinNAT (`14566` libre), arrancado Docker Desktop `26.0.0`, levantados los 3 contenedores en `C:\lab-aws-nutricional\` (`postgres_rds_mock` healthy `:5432`, `nginx_ec2_mock` HTTP `200` `:80`, `localstack_s3` `4.14.0` healthy `14566:4566`) y creado/verificado el bucket `s3://nutricional-coach-pdfs` con `awslocal`.

### Hecho (Día 28 — 2026-11-27 / 2026-11-28)
- [x] **Validación E2E completa del Backend `prod` en emulador local (`http://localhost/`):** Arrancado `target/nutricional-coach-1.0.0-SNAPSHOT.jar` con Java 21 en `PROD_JPA_DDL_AUTO=update` (4 tablas creadas: `pacientes`, `mediciones_biometricas`, `revisiones`, `recordatorios`) → `validate` (`3.253s` y `3.324s`); verificados SPA Angular (`200`), bloqueo `/h2-console` (`404`), alta (`201`), 2 mediciones (`201`), revisión + OpenPDF (`201`/`200`, `1079` bytes `%PDF-`), `GET /recordatorios` (`200 []`), baja lógica (`204`, conservada en `psql` con `activo=f` y `fecha_baja`), persistencia tras reiniciar el JAR en `validate` y subida S3 en LocalStack (`test-s3.txt`).
- [x] **Creación de [`plan.md`](plan.md):** Guardada hoja de ruta reutilizable para continuar sin re-procesar el plan.
- [x] **Paso 0 / TODO 3 (Alineación base ODD):** Sincronizados `PROJECT_INDEX.md` y `odd/task/estado-actual-proyecto.md` al estado post-MVP actual, congelado `PLAN_PENDIENTE_MVP.md` como histórico MVP y registrado `plan.md` en `docs/organizacion-documentacion.md`.
- [x] **TODO 2 — Integración real del SDK de AWS S3 (`software.amazon.awssdk:s3` `2.31.78`, rama `feat/s3-sdk-integration`):** Añadido `software.amazon.awssdk:bom` + `s3` en `pom.xml`, propiedades `aws.s3.endpoint` / `aws.s3.pathStyleAccess` en `application.properties` y `.env.example`, creado `S3ClientConfig` (`StaticCredentialsProvider` para LocalStack + `DefaultCredentialsProvider` para IAM Role), conectado `S3Client` en `S3PdfStorageService`, validados **51/51 tests verdes** (`mvn21.cmd clean package`), verificación en vivo contra LocalStack (`revision-8694689a-03e2-4650-9882-4a5570495198.pdf`, `1079` bytes `application/pdf` + recarga idéntica desde S3) y dictamen `PASS` del verificador independiente (`odd-verifier`).

### Hecho hoy (Día 29 — 2026-11-30)
- [x] **1. Pull Request #7 y Merge a `main` (`feat/s3-sdk-integration` → `main`):** Creado y mergeado PR #7 (`https://github.com/Alvar0dev/Nutricional-Coach/pull/7`, commit `5c35a63`) y sincronizada `main` localmente (`1340009..5c35a63`).
- [x] **2. Consolidación de alcance cloud (solo Emulador AWS Local):** Registrada decisión del usuario de no usar AWS Free Tier real y cerrar documentación con `main` como fuente única de verdad.

### Pendientes para mañana (Emulador Local y Evolución del Proyecto)
- [x] **1. Emulador oficial de AWS (`aws/aws-emulator`) integrado en `main` (`PR #8`, `3ea86f5`, 2026-12-02):** Imagen Docker (`docker/aws-emulator/Dockerfile`, `127.0.0.1:9297`, cuenta `000000000000`), perfil aislado `application-aws-emulator.properties` + `.env.local.example`, `S3ClientConfig` PKCS12/`ProfileCredentialsProvider`/`DISABLE_HOST_PREFIX_INJECTION`, scripts idempotentes `scripts/init-aws-local.ps1`/`.sh`, sección `"Entorno AWS Local"` en `README.md`, aislamiento Surefire `AWS_*` (`53/53` verdes), prueba viva PDF/S3 y `odd-verifier` `PASS`, mergeado a `main` (`PR #8`, `3ea86f5`).
- [x] **2. Limpieza de ramas ya mergeadas y archivo ODD (`odd/tasks/archive/`, 2026-12-03):** Borradas con `git branch -d` las 10 ramas locales ya mergeadas, eliminadas con confirmación explícita las 9 ramas remotas en `origin` + `git fetch --prune` (solo quedan `main` y `origin/main`), y movidos los 5 docs cerrados (`aws-emulator-local.md`, `delete-paciente.md`, `frontend-angular.md`, `handoff-frontend-potente.md`, `medicion-biometrica.md`) a `odd/tasks/archive/`.
- [x] **3a. Edición de paciente `PUT /api/v1/pacientes/{id}` (`feat/update-paciente`, 2026-12-04):** Alineado `docs/openapi.yaml`, implementado en backend (`PacienteController` + `PacienteServiceImpl` preservando `id`/`fechaAlta`/soft-delete, `61/61` verdes + E2E vivo en H2) y frontend Angular (`PacienteService.actualizar`, `PacienteFormComponent` compartido y `PacientesEditarComponent`, `20/20` verdes + `npm run build`), con `odd-verifier` `PASS`.
- [x] **3b. Pull Request #9 y Merge a `main` (`feat/update-paciente` → `main`, `cb5f796`, 2026-12-06):** Creado y mergeado PR #9 y sincronizada `main` local (`61/61` backend + `20/20` frontend).
- [x] **3c. Cálculo automático de deltas + recordatorio mensual automático (`feat/revision-deltas-recordatorio`, 2026-12-06):** Alineado `docs/openapi.yaml` (`400 Bad Request`), implementado cálculo server-side de `deltaPeso`/`deltaGrasa`/`deltaMusculo` en `RevisionServiceImpl` con validación de propiedad de mediciones y helper compartido idempotente `RecordatorioService.programarSeguimientoMensual` al crear paciente o revisión (`69/69` verdes + prueba viva H2 + `odd-verifier` `PASS`).
- [x] **3d. Pull Request #10, Merge a `main` e Higiene Completa (`TODO 1` del plan, `feat/revision-deltas-recordatorio` → `main`, `b41fadc`, 2026-12-10):** Renovado `gh` (`Alvar0dev`), mergeado PR #10, sincronizada `main` (`69/69` verdes) y eliminadas tanto en local (`-d`) como en `origin` (`--delete` + `--prune`) las ramas ya fusionadas `feat/update-paciente` y `feat/revision-deltas-recordatorio` (solo quedan `main` y `origin/main`).
- [x] **4a. (Plan TODO 2) Endurecer Revisiones/Recordatorios (`fix/revision-recordatorio-edge-cases`, 2026-12-11):** Protegidos recordatorios futuros ante revisiones retroactivas en `RecordatorioServiceImpl`, validado `pacienteId` body vs `{id}` de ruta en `RevisionController` (`400`) y cubiertos `Optional.empty()` + `masaMuscularKg == null`/parcial (`73/73` verdes + `odd-verifier` `PASS`, rama pusheada a `origin`).
- [x] **4b. (Plan PR #11 — 2026-12-12):** Creado y mergeado **PR #11** (`fix/revision-recordatorio-edge-cases` → `main`, `1c2c0d7`), sincronizada `main` (`73/73` verdes) y eliminada la rama en local y `origin`.
- [x] **4c. (Plan TODO 3 — 2026-12-12, `feat/openapi-recordatorios-historial`):** Saneadas claves `get:` duplicadas en `docs/openapi.yaml` (`SnakeYAML` estricto `9` paths), separado `/api/v1/revisiones/{id}`, e implementado `GET /api/v1/recordatorios?estado=PENDIENTE|COMPLETADO|TODOS` (default `PENDIENTE`, `400` si inválido) en backend (`75/75` + E2E vivo H2) y Angular (`RecordatoriosListComponent`, `23/23` + `tsc` + `npm run build`), con `odd-verifier` `PASS` (rama pusheada a `origin`).
- [x] **4d. (Plan PR #12 — 2026-12-14):** Publicado y mergeado **PR #12** (`feat/openapi-recordatorios-historial` → `main`, commit `5865d60`), sincronizada `main` (`75/75` verdes) y eliminada la rama en local y en `origin`.
- [x] **4e. (Plan TODO 4 T1 y T2 — 2026-12-14, `feat/pdf-enriquecido-s3`):** Creado `odd/tasks/pdf-enriquecido-s3.md` (`b183eb0`, `a4472ba` + espejo Engram `#495`) e implementado `RevisionPdfGenerator` con `OpenPDF 1.3.27` `PdfPTable` (`Locale.US`, fallbacks `"-"`, `0` nuevas deps) + `RevisionPdfGeneratorTest` (`e2a7ec8`, `78/78` verdes, `Risk: none`).
- [x] **4f. (Plan TODO 4 T3 — 2026-12-15, `feat/pdf-enriquecido-s3`):** Cableado `RevisionPdfGenerator` y `PacienteRepository` en `RevisionServiceImpl.generarPdfRevision` (`1/2/4/6-arg` compatibles), quitado `@Transactional(readOnly = true)` pasando a `@Transactional` para persistir `pdfUrl` vía `revisionRepository.save(revision)` respetando caché hit, verificados `RED -> GREEN`, `odd-verifier` **`PASS`** (`Risk: item 3`, `S1`–`S3` `met`) y suite completa **`84/84`** verdes (`449a7e7`, `299cfe3`).
- [x] **4g. (Plan PR #13 parcial — 2026-12-18, Ruta B TODO 1):** Publicado y mergeado **PR #13** (`feat/pdf-enriquecido-s3` -> `main`, commit `05f2319`, `single-pr` con `size:exception` integrando `T1`–`T3` con `S1`–`S3` `met`, `84/84` verdes en `main`, rama eliminada local y remotamente; `odd/tasks/pdf-enriquecido-s3.md` mantenido abierto sin archivar).
- [x] **4h. (Plan TODO 2 Ruta B — 2026-12-19, `feat/revision-detalle-pdf-url`):** Mostrado y refrescado `revision.pdfUrl` (`pdfUrlTexto` con fallback `'Pendiente de generar'` + `refrescarDetalleTrasDescarga(id)`) tras `descargarPdf()` en `RevisionesDetalleComponent` con `4` tests TDD en `revisiones-detalle.component.spec.ts` (`bd4ad34`, `27/27` Karma `ChromeHeadless` + `tsc` + `npm run build` + prueba viva H2 `:18094`, `Risk: none`, rama pusheada a `origin`).
- [x] **4i. (Plan PR #14 — 2026-12-20):** Publicado y mergeado **PR #14** (`feat/revision-detalle-pdf-url` -> `main`, commit `f130d20`), sincronizada `main` (`84/84` backend + `27/27` frontend) y eliminada la rama en local y en `origin`.
- [x] **4j. (Plan TODO 2 offline — 2026-12-20, `feat/revisiones-list-pdf-status-specs`):** Añadido indicador `PDF` (`Disponible`/`Pendiente`) con refresco silencioso por fila en `RevisionesListComponent` y `10` specs TDD en `revisiones-list.component.spec.ts` (`5`) y `revisiones-nuevo.component.spec.ts` (`5`) (`46e83e4`, `37/37` Karma `ChromeHeadless` + `tsc` + `npm run build` `357.81 kB` + `84/84` backend, `Risk: none`).
- [x] **4k. (Plan PR #15 — 2026-12-21):** Publicado y mergeado **PR #15** (`feat/revisiones-list-pdf-status-specs` -> `main`, `single-pr` con `size:exception` `487` líneas, commit `144f226`), sincronizada `main` (`84/84` backend + `37/37` frontend) y eliminada la rama en local y en `origin`.
- [ ] **4l. (Plan TODO 4 T4 diferido — cuando vuelva Docker Desktop / WSL2 Ubuntu):** Ejecutar `. .\scripts\init-aws-local.ps1` (opcional `v1.0.1286`), validar subida/persistencia S3 (`s3://nutricional-coach-pdfs/...`) y caché con `--spring.profiles.active=local,aws-emulator`, cerrar y archivar `odd/tasks/pdf-enriquecido-s3.md` en `odd/tasks/archive/` en un nuevo PR.
- [x] **4m. (Plan Opción B TODO 1 — 2026-12-22, `feat/pacientes-list-search-specs`):** Añadido filtro de búsqueda sin tildes/mayúsculas por nombre, apellidos o email en `PacientesListComponent` (`pacientesFiltrados`, `limpiarBusqueda`, `normalizarTexto`) con estados vacíos diferenciados y `6` specs TDD (`0356b8f`, `43/43` Karma + `tsc` + `npm run build` `359.49 kB` + `84/84` backend, `Risk: none`, rama pusheada a `origin`).
- [x] **4n. (Plan PR #16 — 2026-12-23):** Publicado y mergeado **PR #16** (`feat/pacientes-list-search-specs` -> `main`, `single-pr` `356` líneas sin `size:exception`, commit `ebd2938`), sincronizada `main` (`84/84` backend + `43/43` frontend) y eliminada la rama en local y en `origin`.
- [x] **4o. (Plan TODO 1 Día 48 — 2026-12-28, `feat/mediciones-pages-specs`):** Añadido guard/trim de `pacienteId` en `MedicionNuevoComponent` (`guardar()` + `volver()`) y `8` specs TDD en `mediciones-list.component.spec.ts` (`4`) y `medicion-nuevo.component.spec.ts` (`4`) (`d19c4ba`, `51/51` Karma + `tsc` + `npm run build` `359.65 kB` + `84/84` backend, `Risk: none`, rama pusheada a `origin`).
- [x] **4p. (Plan PR #17 — 2026-12-29):** Publicado y mergeado **PR #17** (`feat/mediciones-pages-specs` -> `main`, `single-pr` `358` líneas sin `size:exception`, commit `a4dfcb3`), sincronizada `main` (`84/84` backend + `51/51` frontend) y eliminada la rama en local y en `origin`.
- [x] **4q. (Plan TODO 2 Día 49 — 2026-12-29, `feat/pacientes-detalle-nuevo-specs`):** Añadido `.trim()` a `:id` en `PacientesDetalleComponent` y `8` specs TDD en `pacientes-detalle.component.spec.ts` (`5`) y `pacientes-nuevo.component.spec.ts` (`3`) (`4855a2f`, `10/10` páginas enrutadas cubiertas, `59/59` Karma + `tsc` + `npm run build` `359.65 kB` + `84/84` backend, `Risk: none`, rama pusheada a `origin`).
- [x] **4r. (Plan PR #18 — 2026-12-30):** Publicado y mergeado **PR #18** (`feat/pacientes-detalle-nuevo-specs` -> `main`, `single-pr` `359` líneas sin `size:exception`, commit `48677c0`), sincronizada `main` (`84/84` backend + `59/59` frontend) y eliminada la rama en local y en `origin`.
- [x] **4s. (Plan Opción B Día 50 — 2026-12-30, `feat/revisiones-list-filters-specs`):** Extraído `normalizarTextoBusqueda` en `core/utils/texto.utils.ts` (reutilizado en `PacientesListComponent` y `RevisionesListComponent`), añadidos filtros de texto y PDF (`TODOS|DISPONIBLE|PENDIENTE`) + `3` specs TDD en `revisiones-list.component.spec.ts` (`1c937b0`, `62/62` Karma + `tsc` + `npm run build` `361.89 kB` + `84/84` backend + `odd-verifier` `PASS`, `Risk: item 3`).
- [x] **4t. (Plan PR #19 — 2026-12-30):** Publicado y mergeado **PR #19** (`feat/revisiones-list-filters-specs` -> `main`, `single-pr` `317` líneas sin `size:exception`, commit `eef497c`), sincronizada `main` (`84/84` backend + `62/62` frontend) y eliminada la rama en local y en `origin`.
- [x] **4u. (Plan TODO 2 offline — 2026-12-30, `feat/frontend-core-shared-specs`):** Añadidos `10` specs para `ApiService` (`4`), `texto.utils.ts` (`3`) y `PacienteFormComponent` (`3`) cerrando el `100 %` de módulos ejecutables Angular (`c99cbea`, `72/72` Karma + `tsc` `app`/`spec` + `npm run build` `361.89 kB` + `84/84` backend, `Risk: none`, rama pusheada a `origin`).
- [x] **4v. (Plan PR #20 — 2026-12-31):** Publicado y mergeado **PR #20** (`feat/frontend-core-shared-specs` -> `main`, `single-pr` `269` líneas sin `size:exception`, commit `cc88ce8`), sincronizada `main` (`84/84` backend + `72/72` frontend) y eliminada la rama en local y en `origin`.
- [x] **4w. (Plan Opción B1 offline — 2026-12-31, `feat/pacientes-list-pagination`):** Alineado `PacienteService.listar(page = 1, size = 10)` al backend 1-based, añadida paginación interactiva en `PacientesListComponent` (`Anterior`/`Siguiente`/`#tamanoPagina`, limpieza ante error en `page > 1`, retroceso tras borrar última fila) y `+7` specs/probes TDD (`1f29355`, `79/79` Karma + `tsc` + `npm run build` `364.09 kB` + `84/84` backend + `odd-verifier` `PASS`, `Risk: item 3`).
- [x] **4x. (Plan PR #21 — 2027-01-01):** Publicado y mergeado **PR #21** (`feat/pacientes-list-pagination` -> `main`, `single-pr` `374` líneas sin `size:exception`, commit `0566b19`), sincronizada `main` (`84/84` backend + `79/79` frontend) y eliminada la rama en local y en `origin`.
- [x] **4y. (Plan Opción B2 offline — 2027-01-01, `feat/pacientes-detalle-resumen`):** Añadido resumen cronológico de las `3` últimas mediciones y `3` últimas revisiones en `PacientesDetalleComponent` (`7b5ddaa`, `cargaSeq`, `ordenarPorFechaDesc`, `formatearDelta`, degradación independiente, `82/82` Karma + `tsc` + `npm run build` `369.39 kB` + `84/84` backend, `Risk: none`).
- [x] **4z. (Plan PR #22 — 2027-01-02):** Publicado y mergeado **PR #22** (`feat/pacientes-detalle-resumen` -> `main`, `single-pr` `395` líneas sin `size:exception`, commit `0335029`), sincronizada `main` (`84/84` backend + `82/82` frontend) y eliminada la rama en local y en `origin`.
- [x] **5a. (Plan Opción B3 offline — 2027-01-02, `feat/recordatorios-list-search`):** Añadido buscador `#busquedaRecordatorios` (`normalizarTextoBusqueda`) combinado con tabs, `cargaSeq`, vaciado/guard `!error` en tabla y `+4` specs TDD (`b7a25e6`, `86/86` Karma + `tsc` + `npm run build` `371.17 kB` + `84/84` backend, `Risk: none`).
- [ ] **5b. (Plan PR #23 + siguiente frente — mañana):** Publicar y mergear **PR #23** (`feat/recordatorios-list-search` -> `main`, `single-pr` <400 líneas), sincronizar `main`, limpiar rama y continuar con `T4` (`aws-emulator` si vuelve Docker Desktop / WSL2 Linux) u **Opción B4** offline (descarga directa de PDF desde el resumen de `PacientesDetalleComponent`).
- *(Descartado por decisión del usuario: despliegue real en AWS Free Tier — Parte 2 de `aws Tutorial.md` queda solo como referencia opcional).*

## Comandos clave (terminal integrada de VS Code)
```
# Backend
mvn21.cmd clean compile   # compilar
mvn21.cmd test            # tests (84/84 verdes en main; aislados de AWS_*)
mvn21.cmd spring-boot:run # ejecutar backend en http://localhost:8080
mvn21.cmd spring-boot:run -Dspring-boot.run.profiles=local # ejecutar backend con datos semilla de demo
mvn21.cmd spring-boot:run "-Dspring-boot.run.profiles=local,aws-emulator" # con S3 local en https://127.0.0.1:9297

# Emulador AWS oficial local
. .\scripts\init-aws-local.ps1   # Windows PowerShell (o: source scripts/init-aws-local.sh)

# Frontend
cd frontend
npm start                 # ng serve en http://localhost:4200
npm test                  # ng test (Karma/Jasmine)
node_modules/.bin/tsc --noEmit -p tsconfig.app.json   # type-check

# Git
git status --short --branch
git log --oneline -5
```

## Reglas del proyecto (no romper)
- Soft-delete obligatorio: nunca `deleteById` físico en pacientes.
- Spec primero: cualquier endpoint nuevo va antes en `docs/openapi.yaml`, luego en Java.
- Todo cambio debe tener test que pase.
- No tocar `opencode.json` (cambio LF/CRLF ajeno) ni `spring-petclinic/` (subproyecto Java 17 + Gradle, sin permiso).
- CORS: cuando el frontend corra en :4200 y el backend en :8080, el backend debe aceptar peticiones desde `http://localhost:4200`.
