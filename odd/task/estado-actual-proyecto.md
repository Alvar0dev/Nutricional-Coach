# Estado actual del proyecto — Nutricional Coach (ODD)

## Objetivo
Único archivo de definición de estado base ODD del proyecto y punto de partida para nuevas sesiones.

Branch: `feat/pdf-enriquecido-s3` (pusheada a `origin`, sobre `main` en `5865d60`, PR #12 mergeado)
Delivery strategy: `ask-on-risk` (default)
Test runner:
- Backend: `C:\Users\alvar\bin\mvn21.cmd test` (`84/84` verdes tras `T3` + `odd-verifier` `PASS` en `feat/pdf-enriquecido-s3`; `75/75` en `main` tras PR #12)
- Frontend: `npm test -- --watch=false --browsers=ChromeHeadless` en `frontend/` (`23/23` verdes + `tsc` + `npm run build` verificados en PR #12)
- Subproyecto independiente: `./gradlew test` en `spring-petclinic/` (no tocar sin permiso)

## Specs (invariantes)

S1: "Soft-delete obligatorio: nunca `deleteById` físico en pacientes" — ver `docs/constitution.md` §6, `PacienteController.java`, `odd/tasks/archive/delete-paciente.md` S3.
S2: "Spec primero: cualquier endpoint nuevo va antes en `docs/openapi.yaml`, luego en Java" — ver `docs/constitution.md` §3.
S3: "Todo cambio debe tener test que pase" — ver `docs/constitution.md` §4, `DEV_RUNBOOK.md`.

## Resumen de bloques completados

| Bloque | Alcance | Estado | Evidencia / Ref |
|---|---|---|---|
| MVP Backend + Frontend | Endpoints CRUD/PDF/recordatorios + Angular 18 | done | PR #1 (`462393a`) |
| Entrypoint Spring Boot + H2 + `.env` + `local` seed | Arranque vivo `:8080`, `DataInitializer` y `.env.example` | done | PR #2 (`033bb28`) |
| Perfil `prod` PostgreSQL RDS | Driver PostgreSQL + `application-prod.properties` | done | PR #3 (`897831f`) |
| `PdfStorageService` (Local / S3 condicional) | Puerto salida PDF en `RevisionServiceImpl` | done | PR #4 (`197983d`) |
| Empaquetado prod + Guía AWS | `API_BASE_URL='/api/v1'`, JAR + `dist/`, `aws Tutorial.md` | done | PR #5 (`e982e88`), PR #6 (`9e4b203`) |
| Validación E2E emulador local ($0) + `plan.md` | Docker Postgres/Nginx/LocalStack `4.14.0` + `prod` `validate` | done | Día 27/28 (`docs/CHANGELOG.md`, `1340009`) |
| Integración SDK real AWS S3 (`software.amazon.awssdk:s3`) | `S3ClientConfig` + `S3PdfStorageService` + LocalStack S3 vivo + `odd-verifier` PASS | done | PR #7 (`5c35a63`, `51/51`) |
| Despliegue real en AWS Free Tier | Descartado por el usuario (se opera con emulador AWS local en Docker) | skipped | Decisión 2026-11-30 |
| Emulador oficial AWS (`aws/aws-emulator` en local) | `docker/aws-emulator/Dockerfile`, `S3ClientConfig` PKCS12/`ProfileCredentialsProvider`, perfil `aws-emulator`, `scripts/init-aws-local.*`, `README.md`, `53/53` + prueba viva S3 | done | PR #8 (`3ea86f5`) |
| Higiene Git y archivo ODD (TODO 2) | Borradas 10 ramas locales (`-d`) y 9 remotas en `origin` + poda `origin/feature/TFG-1-initial-setup` (solo queda `main`); 5 docs archivados en `odd/tasks/archive/` | done | `7ba7088`, `2492447`, `6a0d4ac` |
| Edición de paciente (`PUT /api/v1/pacientes/{id}`, TODO 3a/3b) | OpenAPI + Spring Boot (`61/61` + E2E vivo) + Angular (`PacienteFormComponent`, `PacientesEditarComponent`, `20/20`) + `odd-verifier` `PASS` | done | PR #9 (`cb5f796`) |
| Deltas automáticos + recordatorio mensual (`TODO 3c` / PR #10 + higiene) | `RevisionServiceImpl` (deltas en servidor + `400`), `RecordatorioService.programarSeguimientoMensual` (`69/69` + E2E vivo H2) + `odd-verifier` `PASS`; borradas local/remoto `feat/update-paciente` y `feat/revision-deltas-recordatorio` (solo queda `main`) | done | PR #10 (`b41fadc`, `16cf93e`) |
| Endurecimiento Revisiones/Recordatorios (`TODO 2` / PR #11) | Protección de alertas futuras ante revisiones retroactivas (`RecordatorioServiceImpl`), rechazo `400` ante mismatch `body.pacienteId` vs `{id}` (`RevisionController`), y `+4` unit tests (`73/73` + `odd-verifier` `PASS`) | done | PR #11 (`1c2c0d7`) |
| Saneamiento `openapi.yaml` + Historial Recordatorios (`TODO 3` / `PR #12`) | Cero claves `get:` duplicadas (`SnakeYAML` estricto `9` paths), `/api/v1/revisiones/{id}`, `?estado=PENDIENTE\|COMPLETADO\|TODOS` en backend (`75/75` + E2E vivo) y Angular (`RecordatoriosListComponent`, `23/23` + build) + `odd-verifier` `PASS` | done | **PR #12** mergeado en `main` (`5865d60`), rama limpia local/remoto |
| PDF enriquecido + S3 — `T1`, `T2` y `T3` (`TODO 4` parcial) | Tracking ODD (`odd/tasks/pdf-enriquecido-s3.md`, Engram `#495`), `RevisionPdfGenerator` (`OpenPDF PdfPTable`, `Locale.US`, `"-"`, `Risk: none`), cableado en `RevisionServiceImpl` (`PacienteRepository`, `RevisionPdfGenerator`, constructores `1/2/4/6-arg`, `@Transactional`, `save(pdfUrl)`) + E2E H2 + `odd-verifier` `PASS` (`84/84`, `Risk: item 3`) | done | `feat/pdf-enriquecido-s3` (`b183eb0`, `e2a7ec8`, `a4472ba`, `60da47f`, `449a7e7`, `299cfe3`) |
| Próximos pasos | **Mañana (`T4` de `odd/tasks/pdf-enriquecido-s3.md` -> `PR #13`):** validar en vivo descarga PDF enriquecido, subida S3, persistencia `pdfUrl` (`s3://...`) y caché contra `aws-emulator` (`127.0.0.1:9297`, perfil `local,aws-emulator`), archivar `odd/tasks/pdf-enriquecido-s3.md`, abrir/mergear **PR #13** (`feat/pdf-enriquecido-s3` -> `main`), sincronizar `main` y limpiar rama | pending | `odd/tasks/pdf-enriquecido-s3.md`, `plan.md`, `TODO.md`, `todo` |

## Log

L1: [usuario] "Aplicar estructura de documentación ODD simplificada en Nutricional Coach, igual que en NutriControl-API"
L2: [asistente] Creado `docs/organizacion-documentacion.md`, `odd/task/estado-actual-proyecto.md` y `todo`.
L3: [asistente] 2026-11-28 (Paso 0 / TODO 3): Alineado `odd/task/estado-actual-proyecto.md` y `PROJECT_INDEX.md` al estado `main` post-MVP tras validar E2E el emulador AWS local (`prod` `update` → `validate`) y crear `plan.md`.
L4: [asistente] 2026-11-28 (TODO 2): Integrado AWS SDK v2 (`software.amazon.awssdk:s3` `2.31.78`) en rama `feat/s3-sdk-integration` con `S3ClientConfig`, `S3PdfStorageService` real, `51/51` tests verdes, subida/lectura real en LocalStack S3 (`1079` bytes) y verificación independiente `PASS` (`Risk: item 5`).
L5: [asistente] 2026-11-30 (Día 29): Mergeado PR #7 (`5c35a63`) en `main`; el usuario confirma que usará únicamente el emulador AWS local y descarta AWS Free Tier. Documentación actualizada en `main`.
L6: [asistente] 2026-11-30 (Día 30): Instalado e integrado el emulador oficial de AWS (`aws/aws-emulator` `1.0.918`) en rama `feat/aws-emulator-local` (`https://127.0.0.1:9297`, `Account 000000000000`), `S3ClientConfig` PKCS12/`ProfileCredentialsProvider`/`DISABLE_HOST_PREFIX_INJECTION`, scripts idempotentes `scripts/init-aws-local.ps1`/`.sh`, aislamiento Surefire `AWS_*` (`53/53` verdes), prueba viva PDF/S3 y `odd-verifier` `PASS`.
L7: [asistente] 2026-12-02: Mergeado PR #8 (`feat/aws-emulator-local` → `main`, `3ea86f5`), sincronizada `main` local (`53/53` verdes) y actualizada documentación base ODD.
L8: [asistente] 2026-12-03 (TODO 2 parcial): Eliminadas con `git branch -d` las 10 ramas locales ya mergeadas en `main`, ejecutado `git fetch --prune` (poda automática de `origin/feature/TFG-1-initial-setup`) y archivados los 5 docs cerrados de `odd/tasks/` en `odd/tasks/archive/`. Pendiente confirmación explícita para borrar las 9 ramas remotas en `origin`.
L9: [asistente] 2026-12-03 (TODO 2 cerrado): Con confirmación explícita del usuario, eliminadas las 9 ramas remotas ya mergeadas en `origin` (`git push origin --delete` + `git fetch --prune`), dejando únicamente `main` / `origin/main`, y cerrado documentalmente (`2492447`, `6a0d4ac`).
L10: [asistente] 2026-12-04 (TODO 3a — `feat/update-paciente`): Implementado `PUT /api/v1/pacientes/{id}` end-to-end en `docs/openapi.yaml`, backend (`61/61` verdes + prueba viva H2 preservando `id`/`fechaAlta`/soft-delete) y Angular (`PacienteService.actualizar`, `PacienteFormComponent` compartido, `PacientesEditarComponent`, `20/20` verdes + `npm run build`), verificado por `odd-verifier` con dictamen `PASS`.
L11: [asistente] 2026-12-06 (TODO 3b): Creado y mergeado PR #9 (`feat/update-paciente` → `main`, `cb5f796`), sincronizada `main` local (`61/61` verdes) y auditados los frentes de `TODO 3c`.
L12: [asistente] 2026-12-06 (TODO 3c — `feat/revision-deltas-recordatorio`): Implementado cálculo automático de deltas en `RevisionServiceImpl` (con validación `400 Bad Request` en `RevisionController` y `docs/openapi.yaml`) y programación mensual automática e idempotente (`RecordatorioService.programarSeguimientoMensual`) al crear paciente o revisión, verificado con `69/69` tests backend, prueba viva Spring Boot H2 y dictamen `PASS` de `odd-verifier`.
L13: [asistente] 2026-12-07 (cierre TODO 3c): Documentadas en `docs/CHANGELOG.md` todas las dificultades técnicas, decisiones de diseño y plan para mañana (`TODO 3d`); rama `feat/revision-deltas-recordatorio` commiteada y pusheada a `origin`.
L14: [asistente] 2026-12-10 (TODO 1 en `main`): Renovada sesión `gh` como `Alvar0dev`, mergeado PR #10 (`feat/revision-deltas-recordatorio` → `main`, `b41fadc`), sincronizada `main` local (`69/69` verdes), eliminadas con `-d` y `git push origin --delete` + `--prune` las ramas ya fusionadas (`feat/update-paciente`, `feat/revision-deltas-recordatorio`, quedando solo `main` y `origin/main`), y documentado el cierre con dificultades, porqué y plan `TODO 2–4` para mañana.
L15: [asistente] 2026-12-11 (TODO 2 en `fix/revision-recordatorio-edge-cases`): Protegidos recordatorios mensuales futuros ante revisiones retroactivas en `RecordatorioServiceImpl`, validado `pacienteId` path/body (`400`) en `RevisionController`, añadidos `+4` tests (`73/73` verdes, `odd-verifier` `PASS`), documentadas dificultades/porqué y pusheada la rama a `origin` lista para PR #11 mañana.
L16: [asistente] 2026-12-12 (PR #11 + TODO 3 en `feat/openapi-recordatorios-historial`): Mergeado PR #11 (`1c2c0d7`), sincronizada `main` (`73/73`) y eliminada la rama; saneadas las claves `get:` duplicadas en `docs/openapi.yaml` (`9` paths estrictos) e implementado `?estado=PENDIENTE|COMPLETADO|TODOS` en `RecordatorioServiceImpl`/`RecordatorioController` (`75/75` + E2E vivo H2) y Angular (`RecordatoriosListComponent`, `23/23` + `tsc` + `npm run build`), con dictamen `PASS` de `odd-verifier`, cierre de dificultades/porqué y push a `origin` listo para PR #12 mañana.
L17: [asistente] 2026-12-14 (PR #12 + TODO 4 T1/T2 en `feat/pdf-enriquecido-s3`): Mergeado PR #12 (`5865d60`), sincronizada `main` (`75/75`) y limpiada `feat/openapi-recordatorios-historial`; creada `feat/pdf-enriquecido-s3` con `T1` (`odd/tasks/pdf-enriquecido-s3.md` + espejo Engram `#495`, `b183eb0`) y `T2` (`RevisionPdfGenerator` con OpenPDF `PdfPTable` + `Locale.US` + `RevisionPdfGeneratorTest` `3/3`, total `78/78` verdes, `Risk: none`, `e2a7ec8`, `a4472ba`), documentado y pusheado a `origin` listo mañana para `T3` (cableado `RevisionServiceImpl` + `pdfUrl`), `T4` (`aws-emulator`) y `PR #13`.
L18: [asistente] 2026-12-15 (TODO 4 T3 en `feat/pdf-enriquecido-s3`): Cableado `RevisionPdfGenerator` y `PacienteRepository` en `RevisionServiceImpl` manteniendo constructores `1/2/4-arg` + `@Autowired` `6-arg`, sustituido `@Transactional(readOnly = true)` por `@Transactional` persistiendo `pdfUrl` vía `revisionRepository.save(revision)` en URLs nuevas/actualizadas y respetando cache-hit (`449a7e7`); verificado `RED -> GREEN`, dictamen `PASS` de `odd-verifier` (`Risk: item 3`, `S1`–`S3` `met`, `S4` pendiente `T4`), añadidos 2 regression probes (`84/84` verdes) y actualizado `odd/tasks/pdf-enriquecido-s3.md` (`299cfe3`) + docs y push a `origin` listo mañana para `T4` (`aws-emulator`) y `PR #13`.
