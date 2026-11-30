#!/usr/bin/env bash
# Idempotent initialization for the official local AWS Emulator (port 9297 by default).
# Usage:
#   source scripts/init-aws-local.sh   # keeps AWS_* env vars exported in current shell
#   ./scripts/init-aws-local.sh        # starts emulator + creates buckets cleanly

_IS_SOURCED=0
if [ -n "${BASH_SOURCE[0]:-}" ] && [ "${BASH_SOURCE[0]}" != "$0" ]; then
  _IS_SOURCED=1
fi

_fail() {
  echo "[ERROR] $1" >&2
  if [ "$_IS_SOURCED" -eq 1 ]; then
    return 1
  fi
  exit 1
}

if [ "$_IS_SOURCED" -eq 0 ]; then
  set -euo pipefail
fi

PORT="${AWS_EMULATOR_PORT:-9297}"
BUCKET="${AWS_S3_BUCKET:-nutricional-coach-pdfs}"
IMAGE="${AWS_EMULATOR_IMAGE:-aws-emulator}"

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
EMULATOR_PARENT="${HOME}/.aws/emulator"
_IS_WINDOWS_BASH=0
case "$(uname -s 2>/dev/null || echo Unknown)" in
  MINGW*|MSYS*|CYGWIN*)
    _IS_WINDOWS_BASH=1
    if command -v cygpath >/dev/null 2>&1; then
      EMULATOR_PARENT="$(cygpath -m "${HOME}/.aws/emulator")"
    fi
    ;;
esac
EMULATOR_DIR="${EMULATOR_PARENT}/${PORT}"
ENDPOINT="https://127.0.0.1:${PORT}"

# Unset any ambient real AWS credentials or profile variables to prevent cross-account calls.
unset AWS_ACCESS_KEY_ID AWS_SECRET_ACCESS_KEY AWS_SESSION_TOKEN \
  AWS_PROFILE AWS_DEFAULT_PROFILE AWS_WEB_IDENTITY_TOKEN_FILE \
  AWS_ROLE_ARN AWS_ROLE_SESSION_NAME \
  AWS_CONTAINER_CREDENTIALS_RELATIVE_URI AWS_CONTAINER_CREDENTIALS_FULL_URI \
  AWS_CONTAINER_AUTHORIZATION_TOKEN AWS_ENDPOINT_URL_S3 || true

_set_emulator_env() {
  export AWS_REGION="us-east-1"
  export AWS_DEFAULT_REGION="us-east-1"
  export AWS_ENDPOINT_URL="${ENDPOINT}"
  export AWS_S3_ENDPOINT="${ENDPOINT}"
  export AWS_CA_BUNDLE="${EMULATOR_DIR}/ca.pem"
  export AWS_SHARED_CREDENTIALS_FILE="${EMULATOR_DIR}/emulator_credentials"
  export AWS_CONFIG_FILE="${EMULATOR_DIR}/config"
  export AWS_EC2_METADATA_DISABLED="true"
  export AWS_DISABLE_HOST_PREFIX_INJECTION="true"
  export AWS_S3_PATH_STYLE_ACCESS="true"
  export AWS_S3_BUCKET="${BUCKET}"
  export AWS_S3_TRUST_STORE_PATH="${EMULATOR_DIR}/truststore.p12"
  export AWS_S3_TRUST_STORE_TYPE="PKCS12"
  # Keep AWS_S3_ENABLED unset here so default offline Maven tests do not require the emulator;
  # Spring Boot activates S3 against the emulator via --spring.profiles.active=aws-emulator.
}

_emulator_ready() {
  [ -s "${EMULATOR_DIR}/ca.pem" ] || return 1
  [ -s "${EMULATOR_DIR}/truststore.p12" ] || return 1
  [ -s "${EMULATOR_DIR}/emulator_credentials" ] || return 1
  [ -s "${EMULATOR_DIR}/config" ] || return 1
  _set_emulator_env
  # Skip curl on Windows MSYS/Git Bash (MinGW curl uses SChannel, which rejects IP SANs in --cacert);
  # aws sts below enforces OpenSSL TLS verification via AWS_CA_BUNDLE on all platforms.
  if [ "$_IS_WINDOWS_BASH" -eq 0 ] && command -v curl >/dev/null 2>&1; then
    curl -sf --cacert "${EMULATOR_DIR}/ca.pem" "${ENDPOINT}/__admin/health" >/dev/null 2>&1 || return 1
  fi
  local acct
  acct="$(aws sts get-caller-identity --endpoint-url "${ENDPOINT}" --query Account --output text 2>/dev/null || true)"
  [ "$acct" = "000000000000" ]
}

if _emulator_ready; then
  echo "[aws-emulator] Ya activo en ${ENDPOINT} (Account 000000000000)"
else
  mkdir -p "${EMULATOR_PARENT}"
  if command -v aws-emulator >/dev/null 2>&1; then
    echo "[aws-emulator] Arrancando binario local en 127.0.0.1:${PORT}..."
    nohup aws-emulator -p "${PORT}" --telemetry off >/tmp/aws-emulator-"${PORT}".log 2>&1 &
  else
    command -v docker >/dev/null 2>&1 || _fail "No se encontro 'aws-emulator' ni 'docker'."
    docker info >/dev/null 2>&1 || _fail "Docker daemon no esta activo."

    if ! docker image inspect "${IMAGE}" >/dev/null 2>&1; then
      echo "[aws-emulator] Construyendo imagen Docker '${IMAGE}'..."
      docker build -t "${IMAGE}" "${REPO_ROOT}/docker/aws-emulator" || _fail "Fallo docker build de '${IMAGE}'."
    fi

    CONTAINER_NAME="aws-emulator-${PORT}"
    if [ -n "$(docker ps -aq --filter "name=^${CONTAINER_NAME}$")" ] && [ -z "$(docker ps -q --filter "name=^${CONTAINER_NAME}$")" ]; then
      docker rm -f "${CONTAINER_NAME}" >/dev/null
    fi

    if [ -z "$(docker ps -q --filter "name=^${CONTAINER_NAME}$")" ]; then
      echo "[aws-emulator] Arrancando contenedor '${CONTAINER_NAME}' en 127.0.0.1:${PORT}..."
      MSYS_NO_PATHCONV=1 docker run -d --rm \
        --name "${CONTAINER_NAME}" \
        --memory=2g --memory-swap=2g \
        -p "127.0.0.1:${PORT}:${PORT}" \
        -v "${EMULATOR_PARENT}:/home/emulator/.aws/emulator" \
        "${IMAGE}" -p "${PORT}" --telemetry off >/dev/null || _fail "No se pudo arrancar '${CONTAINER_NAME}'."
    fi
  fi

  _READY=0
  for _ in $(seq 1 30); do
    if _emulator_ready; then
      _READY=1
      break
    fi
    sleep 1
  done
  [ "$_READY" -eq 1 ] || _fail "Timeout esperando a aws-emulator en ${ENDPOINT}."
  echo "[aws-emulator] Listo en ${ENDPOINT} (Account 000000000000)"
fi

_set_emulator_env

ACCOUNT_ID="$(aws sts get-caller-identity --endpoint-url "${ENDPOINT}" --query Account --output text)"
if [ "$ACCOUNT_ID" != "000000000000" ]; then
  _fail "Seguridad abortada: la cuenta detectada es '${ACCOUNT_ID}' en lugar de '000000000000'."
fi

if aws s3api head-bucket --bucket "${BUCKET}" --endpoint-url "${ENDPOINT}" >/dev/null 2>&1; then
  echo "[aws-emulator] Bucket S3 ya existe: s3://${BUCKET}"
else
  echo "[aws-emulator] Creando bucket S3: s3://${BUCKET}..."
  aws s3api create-bucket --bucket "${BUCKET}" --region us-east-1 --endpoint-url "${ENDPOINT}" >/dev/null \
    || _fail "No se pudo crear el bucket s3://${BUCKET}."
  echo "[aws-emulator] Bucket S3 creado: s3://${BUCKET}"
fi

if [ "$_IS_SOURCED" -eq 0 ]; then
  echo "[tip] Ejecuta 'source scripts/init-aws-local.sh' para mantener las variables AWS_* en tu shell actual."
fi
