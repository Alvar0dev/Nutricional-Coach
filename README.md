# Nutricional-Coach | Cloud Sports Nutrition & Biometrics API

**Repo:** https://github.com/Alvar0dev/Nutricional-Coach.git

## Stack

- Java 21
- Spring Boot 3.4
- Maven
- Hibernate JPA
- Angular 18
- OpenPDF / Thymeleaf
- AWS Free Tier (EC2, RDS, S3)
- OpenAPI 3.0 (contrato de API)

## Flujo de Negocio

```mermaid
graph LR
    A[1. Alta Paciente] -->|registro y datos| B[2. Medición Biométrica]
    B -->|datos biométricos| C[3. Alertas Recordatorio Seguimiento]
    C -->|recordatorios y alertas| D[4. Revisión Mensual]
    D -->|cálculo de deltas| E[5. Generación Dieta/Entreno PDF]
    E -->|plantilla PDF| F[Entrega al Paciente]
```

## Descripción

Plataforma cloud de nutrición deportiva y biometría que integra alta de pacientes, medición de datos biométricos, generación de alertas de seguimiento mensual y cálculo de deltas para personalización de dietas y planes de entrenamiento, con exportación a PDF mediante plantillas.

## Tecnologías Clave

- **Backend:** Spring Boot 3.4, Java 21, Maven, Hibernate JPA, OpenAPI 3.0 (contrato de API)
- **Frontend:** Angular 18, Thymeleaf, OpenPDF para generación de documentos
- **Cloud:** AWS Free Tier (EC2, RDS, S3) y soporte 100 % local sin facturación vía AWS Emulator (`https://127.0.0.1:9297`)
- **Arquitectura:** Monorepo con módulos Java y Angular

## Entorno AWS Local

Para trabajar 100 % en local con S3 sin riesgo de facturación usando el emulador oficial de AWS (`aws/aws-emulator`, cuenta aislada `000000000000`, endpoint `https://127.0.0.1:9297` y TLS local):

1. Inicializa el emulador (Docker local o binario nativo `--telemetry off`) y crea de forma idempotente el bucket `nutricional-coach-pdfs`:
   - **Windows (PowerShell):**
     ```powershell
     . .\scripts\init-aws-local.ps1
     ```
   - **Linux / macOS / WSL:**
     ```bash
     source scripts/init-aws-local.sh
     ```
2. Verifica el aislamiento local antes de ejecutar operaciones CLI:
   ```bash
   aws sts get-caller-identity
   # Debe devolver "Account": "000000000000"
   ```
3. Arranca el backend con el perfil `aws-emulator` (combinado con `local` si deseas datos semilla H2):
   ```powershell
   mvn spring-boot:run "-Dspring-boot.run.profiles=local,aws-emulator"
   ```
   El perfil `aws-emulator` carga [.env.local.example](.env.local.example) / `.env.local` (ignorado en Git) y configura `https://127.0.0.1:9297`, `us-east-1`, `forcePathStyle = true`, `disableHostPrefixInjection = true`, `truststore.p12` y `emulator_credentials` sin alterar el perfil de producción (`prod`). Los tests automáticos por defecto (`mvn test`) siguen ejecutándose offline sin requerir el emulador.