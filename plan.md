# Plan de Continuación — Nutricional Coach

> Documento operativo para retomar el trabajo en futuras sesiones sin re-analizar ni re-planificar desde cero.  
> Referencia técnica de infraestructura: [`aws Tutorial.md`](aws%20Tutorial.md) · Mapa documental ODD: [`docs/organizacion-documentacion.md`](docs/organizacion-documentacion.md).

---

## 1. Estado base tras PR #7 (verificado 2026-11-30)

- **Rama actual:** `main` (sincronizada con `origin/main` tras merge de PR #7, commit `5c35a63`).
- **Entorno objetivo definido:** **Emulador AWS local ($0 con Docker)** en `C:\lab-aws-nutricional\`. El despliegue en **AWS Free Tier real** queda descartado por decisión explícita del usuario (`2026-11-30`).
- **Artefactos vigentes:**
  - Backend JAR: `target/nutricional-coach-1.0.0-SNAPSHOT.jar` (Java 21, `51/51` tests verificados en Día 28 con `mvn21.cmd clean package` + `odd-verifier` `PASS`).
  - Frontend Angular 18: `frontend/dist/frontend/browser/` (`API_BASE_URL = '/api/v1'`, `15/15` tests verificados en Día 23).
- **TODO 1 — Validación E2E del Backend `prod` en Emulador Local ($0): COMPLETADO.**
- **TODO 2 — Integración SDK real AWS S3 (`software.amazon.awssdk:s3` `2.31.78`): COMPLETADO Y MERGEADO EN `main` (`PR #7`, `5c35a63`).**
- **TODO 3 — Limpieza y alineación base ODD: COMPLETADO.**

> **Nota operativa al iniciar cualquier nueva sesión:** si hubo reinicio de PC o del servidor de sesión, `//./pipe/docker_engine` puede quedar detenido y LocalStack Community reinicia buckets en memoria. Comprobar primero `docker compose ps` desde `C:\lab-aws-nutricional\`, abrir Docker Desktop si hace falta, ejecutar `docker compose up -d` y verificar/recrear el bucket (`docker exec localstack_s3 awslocal s3 mb s3://nutricional-coach-pdfs --region eu-west-1`).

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

### Próximos pasos sugeridos (opcionales sobre emulador local / producto)
1. **Automatización del arranque local (ergonomía):** script `start-local-aws.ps1` (o servicio `backend` en `docker-compose.yml`) que levante contenedores, cree `s3://nutricional-coach-pdfs` si falta, detecte puertos libres frente a WinNAT y arranque el perfil `prod` en un solo comando.
2. **Higiene Git / Nuevas features:** limpiar ramas antiguas ya mergeadas o implementar nuevas funcionalidades sobre Nutricional Coach.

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
- **PowerShell 5.1:** no usar `&&` (usar `$LASTEXITCODE -eq 0`), usar el pipeline sin comillas en Git Bash para `git credential fill` sin imprimir tokens, y validar salidas vacías explícitamente en lugar de `-notmatch` directo.
