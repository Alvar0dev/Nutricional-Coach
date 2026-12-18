# Feature: PDF enriquecido + persistencia `pdfUrl` + S3 (`aws-emulator`)
Referencia: `docs/openapi.yaml` (`GET /api/v1/revisiones/{id}/pdf`), `plan.md` (`TODO 4`)
Rama: `feat/pdf-enriquecido-s3` | Motor PDF: `OpenPDF 1.3.27` (`PdfPTable`, 0 dependencias nuevas)

## Specs

- **S1:** Extraer la maquetación fuera de `RevisionServiceImpl` en un componente dedicado (`RevisionPdfGenerator`) usando OpenPDF `1.3.27` (`PdfPTable`, 0 dependencias nuevas).
- **S2:** El PDF generado debe incluir cabecera, datos del paciente (`Paciente`), tabla comparativa de mediciones anterior/actual + deltas, bloques de dieta/entreno/comentarios y fallback limpio (`"-"`) si falta algún dato.
- **S3:** Quitar `@Transactional(readOnly = true)` de `generarPdfRevision` en `RevisionServiceImpl` y persistir `pdfUrl` con `revisionRepository.save(revision)` cuando se almacena el PDF, manteniendo compatibilidad con los constructores legados (`1-arg`, `2-arg`, `4-arg`) e inyectando `PacienteRepository` y `RevisionPdfGenerator`.
- **S4:** Validar subida, persistencia de `pdfUrl` y segunda descarga desde caché real en `aws-emulator` (`https://127.0.0.1:9297`, perfil `local,aws-emulator`).

## Tasks

| ID | Specs | Description | Route | Commit | Status |
|---|---|---|---|---|---|
| T1 | S1-S4 | Crear `odd/tasks/pdf-enriquecido-s3.md` y espejo Engram | inline | `b183eb0` | Hecho |
| T2 | S1, S2 | Implementar `RevisionPdfGenerator` (`OpenPDF PdfPTable`) + `RevisionPdfGeneratorTest` (`PdfReader`) | inline | `e2a7ec8` | Hecho |
| T3 | S3 | Cablear `RevisionServiceImpl` (`@Transactional`, `save(pdfUrl)`, `PacienteRepository`) + tests (`Risk: item 3`) | inline | `449a7e7` | Hecho |
| T4 | S4 | Prueba viva OpenPDF + S3 en `aws-emulator` (`127.0.0.1:9297`) | inline | pendiente | Pendiente |

## Log

- **L1** `[usuario]` `2026-12-14`: `"Haz, T uno y T dos."` (selección previa A1: `"Mergear antes PR #12 en main, crear feat/pdf-enriquecido-s3 desde main y usar Opción A (OpenPDF PdfPTable, 0 dependencias nuevas)"`).
- **L2** `[asistente]` `2026-12-14`: Mergeado PR #12 (`5865d60`), sincronizada `main` (`75/75` verdes), limpiada rama `feat/openapi-recordatorios-historial` en local y remoto, creada rama `feat/pdf-enriquecido-s3`, creado `odd/tasks/pdf-enriquecido-s3.md` con 4 tareas (`T1` cerrada, `T2` en curso) y espejo en Engram.
- **L3** `[asistente]` `2026-12-14` (`T2` cerrado en `e2a7ec8`): Implementado `RevisionPdfGenerator` (`OpenPDF 1.3.27` `PdfPTable`) con ficha de paciente, comparativa biométrica/deltas, bloques de dieta/entreno/comentarios y fallback `"-"`; añadidos 3 tests TDD en `RevisionPdfGeneratorTest` (`PdfReader`/`PdfTextExtractor`, `RED -> GREEN`), `78/78` tests Maven verdes. `Risk: none`.
- **L4** `[usuario]` `2026-12-15`: `"haz t3"`
- **L5** `[asistente]` `2026-12-15` (`T3` cerrado en `449a7e7`): Cableado `RevisionServiceImpl` inyectando `PacienteRepository` y `RevisionPdfGenerator` con compatibilidad de constructores legados (`1-arg`, `2-arg`, `4-arg` y `@Autowired` `6-arg`), eliminado `@Transactional(readOnly = true)` pasando a `@Transactional` con persistencia de `pdfUrl` vía `revisionRepository.save(revision)` cuando se almacena un PDF con URL nueva o distinta, manteniendo retorno directo en cache-hit. Verificado `RED -> GREEN` (`4` fallos esperados -> `82/82` verdes), dictamen independiente **`PASS`** de `odd-verifier` (`S1`–`S3` `met`, `S4` `not implemented`/pendiente `T4`, `0` blockers; advisories menores documentados sobre cache-hit sin resync y sobrescritura al migrar URL hacia S3), agregados 2 tests de regresión del verificador y re-validada la suite completa: **`84/84` verdes (`9.951 s`)**. `Risk: item 3`. Siguiente paso: `T4` (`S4`, prueba viva en `aws-emulator`).
- **L6** `[asistente]` `2026-12-16`: Planificada ejecución de `T4` + estrategia de **PR #13** (`810 insertions, 58 deletions` en `13` archivos sobre `main`, >400 líneas bajo `ask-on-risk`) y detectada release upstream `aws/aws-emulator` `v1.0.1286`. `T4`/`S4` queda **bloqueada** externamente porque Docker Desktop no arranca tras su actualización hoy (`Docker Desktop Installer.exe` `11:44`–`12:41` local, `electron pid 18084 shutdown with exit code 1` en `com.docker.backend.exe.log`, `com.docker.service` y distros WSL2 `docker-desktop`/`docker-desktop-data` en `Stopped`); requiere reiniciar Windows (o iniciar `Docker Desktop Service`). Adelantadas las verificaciones pre-PR independientes de Docker: frontend Angular (`tsc`, `23/23` ChromeHeadless, `npm run build` en `2.588 s`) y backend (`mvn21.cmd clean package`: `84/84` verdes + JAR actualizado en `target/` en `14.609 s`). Pendiente mañana: destrabar Docker, ejecutar `T4` y decidir estrategia de **PR #13**.
- **L7** `[usuario/asistente]` `2026-12-17`: Consultado si se puede continuar sin Docker Desktop (`"se puede continuar de alguna forma sin el docker desktop de momento?"`). Verificado estado real: `\\.\pipe\docker_engine` existe (`True`) con múltiples procesos huérfanos (`com.docker.backend` x2, `Docker Desktop` x4), `com.docker.service` sigue `Stopped`, `docker info` expira por deadlock (`TIMEOUT_DOCKER_INFO` en `6 s`), `wsl -l -v` solo muestra `docker-desktop` (`Stopped`, ya sin `docker-desktop-data`) y no hay `podman`, `aws-emulator` ni distro WSL2 Linux instalada. Documentadas alternativas reales sin Docker: (1) publicar **PR #13** parcial (`T1`–`T3`, `S1`–`S3` verificados) dejando `T4` (`S4`) desacoplada para cuando Docker o WSL2 Linux vuelva a funcionar; (2) desarrollar mejoras de producto sobre `local` H2 (`LocalPdfStorageService`) + Angular `:4200` (ej. mostrar/refrescar `revision.pdfUrl` tras `descargarPdf()` en `RevisionesDetalleComponent`).
