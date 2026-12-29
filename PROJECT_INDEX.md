# PROJECT_INDEX.md — Mapa de navegación arquitectónico

## Propósito
Plataforma cloud de nutrición deportiva y biometría. Flujo: alta paciente → medición biométrica → alertas → revisión mensual → PDF (dieta/entreno). Metodología ODD (Organic Driven Development).

## Stack principal
- **Runtime:** Java 21 (`C:\Users\alvar\bin\mvn21.cmd` / `jdk-21.0.5.11-hotspot` para proyecto principal) / Java 17 (subproyecto `spring-petclinic/`)
- **Backend:** Spring Boot `3.4.0` (`pom.xml`), Hibernate JPA, Spring Web, OpenPDF `1.3.27`, AWS SDK v2 S3 (`2.31.78`)
- **Base de datos:** H2 en memoria (perfil por defecto / `local` demo) y PostgreSQL (driver `runtime` + perfil `prod` para RDS / emulador Docker)
- **API:** OpenAPI 3.0 (`docs/openapi.yaml` — fuente de verdad de contratos)
- **Frontend:** Angular 18 (`frontend/`, `API_BASE_URL = '/api/v1'`, `proxy.conf.json` en dev y Nginx en prod)
- **Almacenamiento PDF:** `PdfStorageService` (`LocalPdfStorageService` por defecto; `S3ClientConfig` + `S3PdfStorageService` condicional con `aws.s3.enabled=true` usando `S3Client`)
- **Cloud / Emulador:** Emulador oficial AWS (`aws/aws-emulator` en Docker `docker/aws-emulator/Dockerfile`, `https://127.0.0.1:9297`, perfil `aws-emulator` + `scripts/init-aws-local.*`) y laboratorio Docker Compose (`C:\lab-aws-nutricional\`, Parte 1 de `aws Tutorial.md`)
- **Tests:** JUnit 5 + Mockito + `MockMvc` + `@SpringBootTest` (backend) y Jasmine/Karma en `ChromeHeadless` (frontend)

## Estructura de carpetas (responsabilidad)

- `docs/` — Contratos y trazabilidad (`openapi.yaml`, `CHANGELOG.md`, `constitution.md`, `organizacion-documentacion.md`).
- `docker/aws-emulator/` y `scripts/` — Imagen Docker oficial `aws/aws-emulator` (`Dockerfile`) y scripts idempotentes de arranque local (`init-aws-local.ps1`, `init-aws-local.sh`).
- `odd/` — Estado base ODD (`odd/task/estado-actual-proyecto.md`) y tracking de features (`odd/tasks/`).
- `src/main/java/com/nutricionalcoach/` — Backend Spring Boot (`config/`, `controller/`, `dto/`, `model/`, `repository/`, `service/`, `NutricionalCoachApplication.java`).
- `src/main/resources/` — `application.properties` (H2/fallback + placeholders `.env`), `application-aws-emulator.properties` (perfil aislado `https://127.0.0.1:9297` + `truststore.p12` + `emulator_credentials`) y `application-prod.properties` (PostgreSQL RDS + `h2.console.enabled=false`).
- `src/test/java/com/nutricionalcoach/` — Tests unitarios, `MockMvc` e integración (`NutricionalCoachApplicationTest`, `DataInitializerTest`, `ProdProfileConfigTest`, `PdfStorageServiceTest`, controllers y services).
- `frontend/` — Aplicación Angular 18 (`src/app/core/api.config.ts`, servicios, páginas, specs).
- `spring-petclinic/` — Subproyecto independiente (gitlink, Java 17 + Gradle). **No modificar sin permiso.**
- `AGENTS.md`, `DEV_RUNBOOK.md`, `TODO.md`, `todo`, `plan.md`, `aws Tutorial.md` — Contexto operativo, comandos, checklist y guías de despliegue.

## Puntos de entrada (entry points)

- **Arranque Backend:** `src/main/java/com/nutricionalcoach/NutricionalCoachApplication.java` (`DataInitializer.java` bajo `@Profile("local")`, `S3ClientConfig.java` bajo `@ConditionalOnProperty("aws.s3.enabled")`)
- **Controladores REST (`@RequestMapping` bajo `/api/v1` + CORS `:4200`):**
  - `src/main/java/com/nutricionalcoach/controller/PacienteController.java`
  - `src/main/java/com/nutricionalcoach/controller/MedicionBiometricaController.java`
  - `src/main/java/com/nutricionalcoach/controller/RevisionController.java`
  - `src/main/java/com/nutricionalcoach/controller/RecordatorioController.java`
- **Almacenamiento y generación PDF:** `PdfStorageService.java`, `LocalPdfStorageService.java`, `S3PdfStorageService.java` (`S3Client` AWS SDK v2) y `RevisionPdfGenerator.java` (componente OpenPDF `1.3.27` `PdfPTable`) inyectados en `RevisionServiceImpl.java` (`@Transactional`, con persistencia de `pdfUrl`).
- **Frontend SPA:** `frontend/src/app/core/api.config.ts` (`API_BASE_URL = '/api/v1'`) y build estático en `frontend/dist/frontend/browser/`

## Contratos clave (rutas/firmas representativas)

- `DELETE /api/v1/pacientes/{id}` → `PacienteController.deletePaciente` → `PacienteService.softDeletePaciente` → `204` / `404`
- `GET /api/v1/pacientes` → `PacienteController.listarPacientes` → `PacienteService.listarPacientesActivos` → `200` (paginado)
- `GET /api/v1/pacientes/{id}` → `PacienteController.obtenerPacientePorId` → `200` (`PacienteDTO`) / `404`
- `PUT /api/v1/pacientes/{id}` → `PacienteController.actualizarPaciente` → `200` (`PacienteDTO`) / `400` / `404` (preserva soft-delete e inmutables)
- `POST /api/v1/pacientes` → `PacienteController.crearPaciente` → `201 Created` + `Location` / `400` sin nombre o email (programa `REVISION_MENSUAL` inicial vía `RecordatorioService`)
- `POST /api/v1/pacientes/{id}/mediciones` → `MedicionBiometricaController.registrarMedicion` → `201 Created` + `Location`
- `GET /api/v1/pacientes/{id}/mediciones` → `MedicionBiometricaController.listarMediciones` → `200`
- `GET /api/v1/revisiones` y `GET /api/v1/revisiones/{id}` → `RevisionController` → `200` / `404`
- `POST /api/v1/pacientes/{id}/revisiones` → `RevisionController.crearRevision` → `201 Created` + `Location` / `400` (`RevisionServiceImpl` calcula deltas con `MedicionBiometricaRepository` y reprograma seguimiento mensual)
- `GET /api/v1/revisiones/{id}/pdf` → `RevisionController.descargarPdf` → `200 application/pdf` / `404`
- `GET /api/v1/recordatorios?estado=PENDIENTE|COMPLETADO|TODOS` → `RecordatorioController.listarRecordatorios` → `200` (`RecordatorioDTO[]`, default `PENDIENTE`) / `400` si `estado` inválido
- `PATCH /api/v1/recordatorios/{id}` → `RecordatorioController.actualizarFeedback` → `200` / `404`

## Flujo de datos crítico (request → persistencia)

```text
Client (Angular :4200 en dev / Nginx :80 en prod)
  → /api/v1/* (REST Controllers)
  → Service Layer (*ServiceImpl + PdfStorageService)
  → Spring Data JPA Repositories
  → DB (H2 en memoria local / PostgreSQL RDS en prod)
  → Response DTO / OpenPDF byte[]
```

## Reglas de negocio críticas (referenciadas por archivo, no duplicadas)

- **Soft-delete obligatorio:** ver `docs/constitution.md` §6, `PacienteController.java`, `Paciente.softDelete()`.
- **Alineación spec-código:** ver `docs/constitution.md` §3, `AGENTS.md` apartado límites, `docs/openapi.yaml`.
- **Separación lógica-interfaz:** ver `docs/constitution.md` §2, `AGENTS.md`.
- **Testing obligatorio:** ver `docs/constitution.md` §4 y `DEV_RUNBOOK.md`.

## Estado actual (2026-12-29)
- **Rama activa:** `feat/pacientes-detalle-nuevo-specs` (pusheada a `origin`, sobre `main` en `a4dfcb3` tras PR #1–#17 mergeados).
- **MVP + AWS Emulator + Update Paciente + Auto-Deltas/Recordatorios + Hardening + OpenAPI/Historial + PDF Enriquecido (`T1`–`T3`) + UI `pdfUrl` (`PR #14`–`#15`) + Búsqueda Pacientes (`PR #16`) + Mediciones (`PR #17`) + Pacientes Detalle/Nuevo (`Día 49`):** `84/84` tests backend verdes (`mvn21.cmd test` + `odd-verifier` `PASS`) + `59/59` tests frontend Angular 18 verdes (`10/10` páginas enrutadas con `.spec.ts`, `tsc`, Karma `ChromeHeadless` y `npm run build` `359.65 kB`). Todo el flujo en perfil `local` (`H2` + `LocalPdfStorageService` + Angular `:4200`) funciona al 100 % sin Docker.
- **Emulador AWS Local (100 % aislado):** Integrado `aws/aws-emulator` (`1.0.918`; última release upstream `v1.0.1286`) en `https://127.0.0.1:9297` (`Account 000000000000`, `scripts/init-aws-local.ps1`/`.sh`, `application-aws-emulator.properties`, `S3ClientConfig` con `truststore.p12` y `emulator_credentials`); Docker Desktop `4.29.0` sigue detenido (`com.docker.service` `Stopped`, sin distro WSL2 Linux alternativa), por lo que `T4` (`S4` en `aws-emulator`) continúa diferida tras **PR #13**. Despliegue en AWS Free Tier descartado por decisión del usuario.
- **Próximos pasos:** ver `odd/tasks/pdf-enriquecido-s3.md` (activo sin archivar), `plan.md` y `TODO.md` (**Mañana**: abrir/mergear **PR #18** `feat/pacientes-detalle-nuevo-specs` -> `main`, sincronizar y limpiar rama; luego retomar **T4 diferido** al recuperar Docker Desktop / WSL2 Ubuntu o planificar el siguiente incremento offline sobre H2 + Angular).
