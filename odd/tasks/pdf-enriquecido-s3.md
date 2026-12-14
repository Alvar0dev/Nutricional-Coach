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
| T3 | S3 | Cablear `RevisionServiceImpl` (`@Transactional`, `save(pdfUrl)`, `PacienteRepository`) + tests (`Risk: item 3`) | inline | pendiente | Pendiente |
| T4 | S4 | Prueba viva OpenPDF + S3 en `aws-emulator` (`127.0.0.1:9297`) | inline | pendiente | Pendiente |

## Log

- **L1** `[usuario]` `2026-12-14`: `"Haz, T uno y T dos."` (selección previa A1: `"Mergear antes PR #12 en main, crear feat/pdf-enriquecido-s3 desde main y usar Opción A (OpenPDF PdfPTable, 0 dependencias nuevas)"`).
- **L2** `[asistente]` `2026-12-14`: Mergeado PR #12 (`5865d60`), sincronizada `main` (`75/75` verdes), limpiada rama `feat/openapi-recordatorios-historial` en local y remoto, creada rama `feat/pdf-enriquecido-s3`, creado `odd/tasks/pdf-enriquecido-s3.md` con 4 tareas (`T1` cerrada, `T2` en curso) y espejo en Engram.
- **L3** `[asistente]` `2026-12-14` (`T2` cerrado en `e2a7ec8`): Implementado `RevisionPdfGenerator` (`OpenPDF 1.3.27` `PdfPTable`) con ficha de paciente, comparativa biométrica/deltas, bloques de dieta/entreno/comentarios y fallback `"-"`; añadidos 3 tests TDD en `RevisionPdfGeneratorTest` (`PdfReader`/`PdfTextExtractor`, `RED -> GREEN`), `78/78` tests Maven verdes. `Risk: none`.
