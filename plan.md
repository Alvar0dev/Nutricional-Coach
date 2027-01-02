# Plan de Continuación — Nutricional Coach

> Documento operativo para retomar el trabajo en futuras sesiones sin re-analizar ni re-planificar desde cero.  
> Referencia técnica de infraestructura: [`aws Tutorial.md`](aws%20Tutorial.md) · Mapa documental ODD: [`docs/organizacion-documentacion.md`](docs/organizacion-documentacion.md).

---

## 1. Estado base (verificado 2027-01-02 en `feat/recordatorios-list-search`)

- **Rama actual:** `feat/recordatorios-list-search` (pusheada a `origin`, sobre `main` en `0335029` tras **PR #22**).
- **Entorno objetivo definido:** **Emulador oficial AWS local (`aws/aws-emulator` en `127.0.0.1:9297`, última release detectada `v1.0.1286`)** 100 % aislado (`Account 000000000000`), junto al laboratorio Compose `C:\lab-aws-nutricional\`. El despliegue en **AWS Free Tier real** queda descartado por decisión explícita del usuario (`2026-11-30`).
- **Artefactos vigentes:**
  - Backend: Java 21 con `84/84` tests verdes y JAR en `target/nutricional-coach-1.0.0-SNAPSHOT.jar` (`T1`–`T3` + `odd-verifier` `PASS`), **100 % operativo sin Docker** en perfil `local` (`H2` + `LocalPdfStorageService`).
  - Emulador AWS oficial: `docker/aws-emulator/Dockerfile` + `scripts/init-aws-local.ps1`/`.sh` + `application-aws-emulator.properties` + `.env.local.example` + `README.md`. *(Incidencia vigente: Docker Desktop `4.29.0` con `com.docker.service` `Stopped` y `wsl -l -v` solo `docker-desktop Stopped`, sin distro WSL2 Linux; `T4` diferida).*
  - Frontend Angular 18: `frontend/dist/frontend/` (`API_BASE_URL = '/api/v1'`, `tsc` `app`/`spec` OK + **`86/86` tests Karma `ChromeHeadless`** + `npm run build` `371.17 kB` verificados hoy en `feat/recordatorios-list-search`, operativo sin Docker contra `:8080`).
- **TODO 1 — Validación E2E del Backend `prod` en Emulador Local ($0): COMPLETADO.**
- **TODO 2 — Integración SDK real AWS S3 (`software.amazon.awssdk:s3` `2.31.78`): COMPLETADO Y MERGEADO EN `main` (`PR #7`, `5c35a63`).**
- **TODO 3 — Limpieza y alineación base ODD: COMPLETADO.**
- **AWS Emulator Oficial (`aws/aws-emulator` + scripts idempotentes + TLS): COMPLETADO Y MERGEADO EN `main` (`PR #8`, `3ea86f5`, `odd-verifier` `PASS`).**
- **TODO 2 (Post-PR #8) — Limpieza de ramas y archivo ODD (`odd/tasks/archive/`): COMPLETADO (2026-12-03).** Solo quedan `main` y `origin/main`, y los 5 feature docs históricos están en `odd/tasks/archive/`.
- **TODO 3a/3b — Edición de paciente (`PUT /api/v1/pacientes/{id}`): COMPLETADO Y MERGEADO EN `main` (`PR #9`, `cb5f796`, `odd-verifier` `PASS`).**
- **TODO 3c — Deltas automáticos en servidor + recordatorio mensual idempotente: COMPLETADO Y MERGEADO EN `main` (`PR #10`, `b41fadc`, `69/69`, E2E vivo H2, `odd-verifier` `PASS`).**
- **TODO 2 — Endurecimiento de Revisiones/Recordatorios: COMPLETADO Y MERGEADO EN `main` (`PR #11`, `1c2c0d7`, `73/73`, `odd-verifier` `PASS`).**
- **PR #12 (`feat/openapi-recordatorios-historial` -> `main`): MERGEADO (`5865d60`), `main` sincronizada (`75/75`) y rama eliminada local y remotamente.**
- **PR #13 parcial (`feat/pdf-enriquecido-s3` -> `main`, `T1`–`T3`): MERGEADO (`05f2319`, `single-pr` con `size:exception`), `main` sincronizada (`84/84` verdes + `odd-verifier` `PASS`, `Risk: item 3`) y rama borrada local/remoto. `odd/tasks/pdf-enriquecido-s3.md` sigue abierto con `T4` (`S4`) diferido.**
- **PR #14 (`feat/revision-detalle-pdf-url` -> `main`): MERGEADO (`f130d20`), `main` sincronizada (`84/84` backend + `27/27` frontend) y rama eliminada local y remotamente.**
- **PR #15 (`feat/revisiones-list-pdf-status-specs` -> `main`, `single-pr` `size:exception` `487` líneas): MERGEADO (`144f226`), `main` sincronizada (`84/84` backend + `37/37` frontend) y rama eliminada local y remotamente.**
- **PR #16 (`feat/pacientes-list-search-specs` -> `main`, `single-pr` `356` líneas): MERGEADO (`ebd2938`), `main` sincronizada (`84/84` backend + `43/43` frontend) y rama eliminada local y remotamente.**
- **PR #17 (`feat/mediciones-pages-specs` -> `main`, `single-pr` `358` líneas): MERGEADO (`a4dfcb3`), `main` sincronizada (`84/84` backend + `51/51` frontend) y rama eliminada local y remotamente.**
- **PR #19 (`feat/revisiones-list-filters-specs` -> `main`, `single-pr` `317` líneas): MERGEADO (`eef497c`), `main` sincronizada (`84/84` backend + `62/62` frontend + `odd-verifier` `PASS`, `Risk: item 3`) y rama eliminada local y remotamente.**
- **PR #20 (`feat/frontend-core-shared-specs` -> `main`): MERGEADO (`cc88ce8`, `269` líneas), `main` sincronizada (`84/84` backend + `72/72` frontend) y rama eliminada local y remotamente.**
- **PR #21 (`feat/pacientes-list-pagination` -> `main`): MERGEADO (`0566b19`, `374` líneas), `main` sincronizada (`84/84` backend + `79/79` frontend + `odd-verifier` `PASS`) y rama eliminada local y remotamente.**
- **PR #22 (`feat/pacientes-detalle-resumen` -> `main`): MERGEADO (`0335029`, `395` líneas), `main` sincronizada (`84/84` backend + `82/82` frontend) y rama eliminada local y remotamente.**
- **Opción B3 Día 53 (`feat/recordatorios-list-search` — buscador combinado y limpieza ante error de tab en `RecordatoriosListComponent`): COMPLETADO Y PUSHEADO A `origin` (`b7a25e6`, `86/86` Angular + `tsc` `app`/`spec` + `npm run build` `371.17 kB` + `84/84` backend, `Risk: none`).**

> **Nota operativa al iniciar cualquier nueva sesión:** `docker_engine` queda detenido tras reinicios; abre Docker Desktop, ejecuta `. .\scripts\init-aws-local.ps1` en Windows PowerShell (o `source scripts/init-aws-local.sh` en Linux/WSL/Git Bash) para arrancar `aws-emulator` (`127.0.0.1:9297 --telemetry off`) y recrear en RAM el bucket `s3://nutricional-coach-pdfs`; luego arranca Spring Boot con `-Dspring-boot.run.profiles=local,aws-emulator`. Los tests `mvn21.cmd test` excluyen variables `AWS_*` automáticamente vía Surefire.

---

## 2. Próximos TODOs (orden recomendado)

### TODO 2 — Integrar SDK real de AWS S3 (`software.amazon.awssdk:s3`) `[COMPLETADO Y MERGEADO EN main — PR #7]`
- **Resultado verificado:** `pom.xml` (`2.31.78`), `S3ClientConfig`, `S3PdfStorageService`, `PdfStorageServiceTest`, `51/51` tests verdes, subida/lectura real en LocalStack S3, `odd-verifier` `PASS` (`Risk: item 5`), PR #7 mergeado (`5c35a63`) y `main` sincronizada.

---

### TODO 3 — Limpieza y alineación base ODD (documentación) `[COMPLETADO 2026-11-28]`
- **Resultado:** `PROJECT_INDEX.md` y `odd/task/estado-actual-proyecto.md` actualizados, `PLAN_PENDIENTE_MVP.md` congelado como histórico MVP y `plan.md` añadido al mapa en `docs/organizacion-documentacion.md`.

---

### TODO 4 — Despliegue real en AWS Free Tier `[DESCARTADO POR EL USUARIO — 2026-11-30]`
- El proyecto operará sobre el **emulador AWS local** en Docker (`C:\lab-aws-nutricional\`). La Parte 2 de `aws Tutorial.md` se conserva únicamente como referencia técnica opcional.

---

### Próximos pasos sugeridos para continuar mañana (PR #23 + T4 diferido u Opción B4)
1. **TODO 1 — PR #23 + Sync `main` (`Small`, sin Docker):** publicar y mergear **PR #23** (`feat/recordatorios-list-search` -> `main`, `single-pr` <400 líneas), sincronizar `main`, re-verificar suites (`84/84` + `86/86`) y eliminar la rama en local y remoto.
2. **TODO 2 — Siguiente frente tras PR #23:**
   - *Opción A (si vuelve Docker Desktop o se instala Ubuntu en WSL2 — `T4` diferido):* ejecutar `. .\scripts\init-aws-local.ps1` (opcional `v1.0.1286`), validar PDF enriquecido + subida S3 (`127.0.0.1:9297`) + `pdfUrl` (`s3://...`) + caché hit (`local,aws-emulator`), cerrar y archivar `odd/tasks/pdf-enriquecido-s3.md` en `odd/tasks/archive/`.
   - *Opción B4 (si seguimos offline sobre `local` H2 + Angular):* permitir descarga directa de PDF desde el resumen de `PacientesDetalleComponent` + specs TDD.

---

## 3. Cómo reflejar cada TODO en la documentación

| Documento | Qué registrar exactamente | Cuándo editar |
|---|---|---|
| `todo` | Checklist corto de la sesión actual | En cada cierre de sesión |
| `TODO.md` | Backlog activo post-MVP | Al completar cada TODO |
| `docs/CHANGELOG.md` | Resumen por hito: *Cambios / Dificultades / Por qué / Riesgo* (sin repetir comandos largos) | Al cerrar jornada o PR |
| `aws Tutorial.md` | Solo ajustes técnicos reales (en TODO 2: quitar aviso de S3 en memoria y documentar `AWS_S3_ENDPOINT` + `AWS_S3_PATH_STYLE_ACCESS`) | Cuando cambie un paso o parámetro real |
| `DEV_RUNBOOK.md` | Comandos, nuevas variables de entorno y gotchas vigentes | En TODO 2 (vars S3) y TODO 4 (entorno prod) |
| `PROJECT_INDEX.md` y `odd/task/estado-actual-proyecto.md` | Arquitectura real y estado base ODD | En TODO 3 (limpieza) y tras TODO 2 / TODO 4 |
| `PLAN_PENDIENTE_MVP.md` | Histórico MVP | Congelar en TODO 3 |
| `docs/openapi.yaml` y `README.md` | Contratos REST y bitácora histórica | **No tocar** (no cambian endpoints) |
| **Engram** (`mem_save` + `mem_session_summary`) | Decisiones, gotchas no obvios y resumen de cierre | Tras hitos relevantes y al cerrar cada sesión |

---

## 4. Invariantes y reglas del proyecto (no romper)

- **Archivos intocables:** no modificar ni commitear `opencode.json` ni el submódulo `spring-petclinic/` (Java 17 + Gradle).
- **Java 21 explícito:** usar siempre `C:\Users\alvar\bin\mvn21.cmd` para Maven y `C:\Program Files\Eclipse Adoptium\jdk-21.0.5.11-hotspot\bin\java.exe` para ejecutar el JAR (el `java` del `PATH` apunta a JDK 17).
- **Soft-delete obligatorio:** nunca eliminar físicamente registros en `pacientes` (`activo = false` + `fechaBaja`).
- **LocalStack en Windows:** mantener `localstack/localstack:4.14.0` y mapeo `14566:4566` en `C:\lab-aws-nutricional\docker-compose.yml` para evitar `LOCALSTACK_AUTH_TOKEN` (`exit code 55`) y rangos TCP excluidos de WinNAT.
- **PowerShell 5.1 y Git Bash:** no usar `&&` (usar `$LASTEXITCODE -eq 0`), invocar `"C:\Program Files\Git\bin\bash.exe"` explícitamente (en lugar de `bash`, que puede apuntar a WSL) con `printf` LF para `git credential fill` sin BOM ni imprimir tokens, usar `--body-file -` en `gh pr create`, y validar salidas vacías explícitamente en lugar de `-notmatch` directo.
