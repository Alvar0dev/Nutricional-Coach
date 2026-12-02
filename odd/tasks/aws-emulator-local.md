# Feature: Emulador Oficial de AWS (`aws/aws-emulator`) en Local

Branch: `feat/aws-emulator-local` (desde `main` `b7cace8`)
Risk: `item 2` (configuración TLS `truststore.p12` / credenciales locales) y `item 5` (entorno Docker / scripts de inicialización) — requiere verificación independiente antes de cerrar.

## Specs

- **S1 (FASE 1 — Instalación y arranque):** En Windows AMD64, construir imagen Docker `aws-emulator` basada en `public.ecr.aws/amazonlinux/amazonlinux:2023-minimal` con `https://downloads.aws.com/aws-emulator/packages/aws-emulator/LTS/latest/aws-emulator-x86_64.rpm`, `USER 1000`, `ENV HOME=/home/emulator EMULATOR_BIND_ADDRESS=0.0.0.0`, `ENTRYPOINT ["aws-emulator"]`. Arrancar ligado exclusivamente a `127.0.0.1:9297` montando `~/.aws/emulator` y con `-p 9297 --telemetry off`. Verificar `~/.aws/emulator/9297/` (`ca.pem`, `truststore.p12`, `emulator_credentials`, `config`) y `aws sts get-caller-identity` → `"Account": "000000000000"`. (Opcional: `aws agent-toolkit` skill `aws-emulator`).
- **S2 (FASE 2 — Integración aislada en el proyecto):** Perfil/entorno local dedicado (`.env.local` asegurado en `.gitignore`, `application-aws-emulator.properties`) sin alterar producción: endpoint `https://127.0.0.1:9297` (siempre `127.0.0.1`, nunca `localhost`), `forcePathStyle = true`, región `us-east-1`, `AWS_EC2_METADATA_DISABLED=true`, `AWS_DISABLE_HOST_PREFIX_INJECTION=true`, credenciales desde `~/.aws/emulator/9297/emulator_credentials` y confianza TLS en Java/Spring mediante `truststore.p12` (`TlsTrustManagersProvider` en `S3ClientConfig`).
- **S3 (FASE 3 — Scripts idempotentes):** Crear `scripts/init-aws-local.sh` y `scripts/init-aws-local.ps1` que comprueben si `127.0.0.1:9297` está activo (si no, arranquen `aws-emulator -p 9297 --telemetry off`), exporten variables hacia `~/.aws/emulator/9297/` y creen de forma idempotente los recursos AWS del proyecto (`s3://nutricional-coach-pdfs`).
- **S4 (FASE 4 — Verificación y continuación):** Ejecutar script de inicialización, probar operaciones reales contra `https://127.0.0.1:9297` (sin errores de certificado ni conexión externa), añadir sección `"Entorno AWS Local"` en `README.md` y continuar con el estado/desarrollo pendiente del proyecto.

## Tasks

| ID | Linked S# | Route | Status | Commit |
|----|-----------|-------|--------|--------|
| T1 | S1 | inline | done | `2a3e0a5` |
| T2 | S2 | inline (con verificador independiente) | done | `2a3e0a5` |
| T3 | S3 | inline | done | `2f40c29` |
| T4 | S4 | inline | done | `2f40c29` |

## Log

L1: [usuario] Solicita instalar y configurar el emulador oficial de AWS (`aws/aws-emulator`) en 4 fases (instalación Docker/TLS en `127.0.0.1:9297`, integración aislada en el proyecto, scripts `scripts/init-aws-local.sh` y `.ps1`, verificación real, sección `"Entorno AWS Local"` en `README.md` y continuación del desarrollo).
L2: [asistente] Creado documento ODD `odd/tasks/aws-emulator-local.md` y espejo en Engram; verificados OS Windows 11 AMD64, `aws-cli/2.42.2` (`agent-toolkit` presente), puerto `9297` libre y clases `ApacheHttpClient`/`TlsTrustManagersProvider`/`SdkAdvancedClientOption` en AWS SDK v2 `2.31.78`.
L3: [asistente] T1 completado: construida imagen `aws-emulator` (`1.0.918`) con `docker/aws-emulator/Dockerfile`, arrancado contenedor `aws-emulator-9297` en `127.0.0.1:9297 --telemetry off`, generados `ca.pem`/`truststore.p12`/`emulator_credentials`/`config` en `~/.aws/emulator/9297/`, verificado `aws sts get-caller-identity` → Account `000000000000` e instalada skill `aws-emulator` vía `aws agent-toolkit`.
L4: [asistente] T2 completado (RED→GREEN): actualizados `.gitignore`, `pom.xml` (`apache-client` compile), `application.properties`, `application-aws-emulator.properties`, `.env.local.example`/`.env.local`, `S3ClientConfig.java` (`TlsTrustManagersProvider` PKCS12, `DISABLE_HOST_PREFIX_INJECTION`, `ProfileCredentialsProvider` fail-fast) y `PdfStorageServiceTest.java`; `mvn21.cmd test` → `53/53` verdes.
L5: [asistente] T3 y prueba viva de T4 verificados: creados `scripts/init-aws-local.sh` (`bash -n` OK) y `scripts/init-aws-local.ps1` (ejecutado 2 veces con creación idempotente de `s3://nutricional-coach-pdfs` y verificación Account `000000000000`); probada app real (`local,aws-emulator` en `:18089`) subiendo y recargando `revision-rev-demo-1.pdf` (`1092` bytes `application/pdf`) en `https://127.0.0.1:9297` sin warnings ni errores TLS; añadida sección `"Entorno AWS Local"` en `README.md`.
L6: [asistente] Corregido hallazgo de `odd-verifier`: configurado `maven-surefire-plugin` (`excludedEnvironmentVariables` para `AWS_*` en `pom.xml`) para aislar `mvn test` tras `. .\scripts\init-aws-local.ps1` / `source scripts/init-aws-local.sh`, eliminada propiedad no usada `aws.s3.ec2MetadataDisabled` y añadida compatibilidad Git Bash MSYS (`cygpath -m` + skip de `curl` SChannel) en `scripts/init-aws-local.sh`. Re-verificado `bash -c "source scripts/init-aws-local.sh"` + `. .\scripts\init-aws-local.ps1; mvn21.cmd test` (`53/53` verdes).
L7: [asistente] Re-verificación de `odd-verifier` completada con dictamen **`PASS`** unánime en `S1–S4`. Creados work-unit commits `2a3e0a5` (T1–T2 Docker/TLS/SDK) y `2f40c29` (T3–T4 scripts/`README.md`), y actualizada documentación base ODD del proyecto.
