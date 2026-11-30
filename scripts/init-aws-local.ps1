<#
.SYNOPSIS
Idempotent initialization for the official local AWS Emulator on Windows (port 9297).

.DESCRIPTION
Starts the official aws-emulator (native binary or Docker container bound strictly to 127.0.0.1:9297),
waits for generated TLS/credentials files, exports isolated AWS_* environment variables into the
current shell (when dot-sourced: `. .\scripts\init-aws-local.ps1`), verifies Account 000000000000,
and idempotently creates the S3 bucket needed by Nutricional Coach.
#>
[CmdletBinding()]
param(
    [int]$Port = 9297,
    [string]$Bucket = "nutricional-coach-pdfs",
    [string]$Image = "aws-emulator"
)

$ErrorActionPreference = "Stop"

$RepoRoot = Split-Path -Parent $PSScriptRoot
$EmulatorParent = Join-Path $env:USERPROFILE ".aws\emulator"
$EmulatorDir = Join-Path $EmulatorParent "$Port"
$Endpoint = "https://127.0.0.1:$Port"

function Clear-AmbientAwsEnv {
    $varsToClear = @(
        "AWS_ACCESS_KEY_ID",
        "AWS_SECRET_ACCESS_KEY",
        "AWS_SESSION_TOKEN",
        "AWS_PROFILE",
        "AWS_DEFAULT_PROFILE",
        "AWS_WEB_IDENTITY_TOKEN_FILE",
        "AWS_ROLE_ARN",
        "AWS_ROLE_SESSION_NAME",
        "AWS_CONTAINER_CREDENTIALS_RELATIVE_URI",
        "AWS_CONTAINER_CREDENTIALS_FULL_URI",
        "AWS_CONTAINER_AUTHORIZATION_TOKEN",
        "AWS_ENDPOINT_URL_S3"
    )
    foreach ($var in $varsToClear) {
        Remove-Item "Env:$var" -ErrorAction SilentlyContinue
    }
}

function Set-EmulatorEnv {
    $env:AWS_REGION = "us-east-1"
    $env:AWS_DEFAULT_REGION = "us-east-1"
    $env:AWS_ENDPOINT_URL = $Endpoint
    $env:AWS_S3_ENDPOINT = $Endpoint
    $env:AWS_CA_BUNDLE = Join-Path $EmulatorDir "ca.pem"
    $env:AWS_SHARED_CREDENTIALS_FILE = Join-Path $EmulatorDir "emulator_credentials"
    $env:AWS_CONFIG_FILE = Join-Path $EmulatorDir "config"
    $env:AWS_EC2_METADATA_DISABLED = "true"
    $env:AWS_DISABLE_HOST_PREFIX_INJECTION = "true"
    $env:AWS_S3_PATH_STYLE_ACCESS = "true"
    $env:AWS_S3_BUCKET = $Bucket
    $env:AWS_S3_TRUST_STORE_PATH = Join-Path $EmulatorDir "truststore.p12"
    $env:AWS_S3_TRUST_STORE_TYPE = "PKCS12"
    # Keep AWS_S3_ENABLED unset here so default offline Maven tests do not require the emulator;
    # Spring Boot activates S3 against the emulator via --spring.profiles.active=aws-emulator.
}

function Test-TcpPort {
    param([int]$TargetPort)
    $client = New-Object System.Net.Sockets.TcpClient
    try {
        $iar = $client.BeginConnect("127.0.0.1", $TargetPort, $null, $null)
        if (-not $iar.AsyncWaitHandle.WaitOne(300, $false)) {
            return $false
        }
        $client.EndConnect($iar)
        return $true
    } catch {
        return $false
    } finally {
        $client.Dispose()
    }
}

function Test-EmulatorReady {
    $requiredFiles = @("ca.pem", "truststore.p12", "emulator_credentials", "config")
    foreach ($f in $requiredFiles) {
        $fullPath = Join-Path $EmulatorDir $f
        if (-not (Test-Path $fullPath) -or ((Get-Item $fullPath).Length -le 0)) {
            return $false
        }
    }
    if (-not (Test-TcpPort -TargetPort $Port)) {
        return $false
    }
    Set-EmulatorEnv
    $prevPref = $ErrorActionPreference
    $ErrorActionPreference = "Continue"
    try {
        $acct = (& aws sts get-caller-identity --endpoint-url $Endpoint --query Account --output text 2>$null | Out-String).Trim()
        return ($LASTEXITCODE -eq 0 -and $acct -eq "000000000000")
    } finally {
        $ErrorActionPreference = $prevPref
    }
}

Clear-AmbientAwsEnv

if (Test-EmulatorReady) {
    Write-Host "[aws-emulator] Ya activo en $Endpoint (Account 000000000000)"
} else {
    New-Item -ItemType Directory -Force -Path $EmulatorParent | Out-Null

    $nativeBinary = Get-Command "aws-emulator" -ErrorAction SilentlyContinue
    if ($nativeBinary) {
        Write-Host "[aws-emulator] Arrancando binario local en 127.0.0.1:$Port..."
        Start-Process -FilePath $nativeBinary.Source -ArgumentList @("-p", "$Port", "--telemetry", "off") -WindowStyle Hidden | Out-Null
    } else {
        if (-not (Get-Command "docker" -ErrorAction SilentlyContinue)) {
            throw "No se encontro 'aws-emulator' ni 'docker' en PATH."
        }
        $prevPref = $ErrorActionPreference
        $ErrorActionPreference = "Continue"
        & docker info *> $null
        $dockerOk = ($LASTEXITCODE -eq 0)
        $ErrorActionPreference = $prevPref
        if (-not $dockerOk) {
            throw "Docker daemon no esta activo. Arranca Docker Desktop antes de inicializar el emulador."
        }

        $prevPref = $ErrorActionPreference
        $ErrorActionPreference = "Continue"
        & docker image inspect $Image *> $null
        $imageExists = ($LASTEXITCODE -eq 0)
        $ErrorActionPreference = $prevPref
        if (-not $imageExists) {
            Write-Host "[aws-emulator] Construyendo imagen Docker '$Image'..."
            & docker build -t $Image (Join-Path $RepoRoot "docker\aws-emulator")
            if ($LASTEXITCODE -ne 0) {
                throw "Fallo 'docker build' para la imagen '$Image'."
            }
        }

        $containerName = "aws-emulator-$Port"
        $runningId = (& docker ps -q --filter "name=^$containerName$" | Out-String).Trim()
        $anyId = (& docker ps -aq --filter "name=^$containerName$" | Out-String).Trim()
        if ($anyId -and -not $runningId) {
            & docker rm -f $containerName *> $null
        }
        if (-not $runningId) {
            Write-Host "[aws-emulator] Arrancando contenedor '$containerName' en 127.0.0.1:$Port..."
            & docker run -d --rm `
                --name $containerName `
                --memory=2g --memory-swap=2g `
                -p "127.0.0.1:${Port}:${Port}" `
                -v "${EmulatorParent}:/home/emulator/.aws/emulator" `
                $Image -p "$Port" --telemetry off | Out-Null
            if ($LASTEXITCODE -ne 0) {
                throw "No se pudo arrancar el contenedor '$containerName'."
            }
        }
    }

    $ready = $false
    for ($i = 0; $i -lt 30; $i++) {
        if (Test-EmulatorReady) {
            $ready = $true
            break
        }
        Start-Sleep -Seconds 1
    }
    if (-not $ready) {
        throw "Timeout esperando a que aws-emulator responda con TLS en $Endpoint."
    }
    Write-Host "[aws-emulator] Listo en $Endpoint (Account 000000000000)"
}

Set-EmulatorEnv

$accountId = (& aws sts get-caller-identity --endpoint-url $Endpoint --query Account --output text | Out-String).Trim()
if ($LASTEXITCODE -ne 0 -or $accountId -ne "000000000000") {
    throw "Seguridad abortada: la cuenta devuelta es '$accountId' en lugar de '000000000000'."
}

$prevPref = $ErrorActionPreference
$ErrorActionPreference = "Continue"
& aws s3api head-bucket --bucket $Bucket --endpoint-url $Endpoint *> $null
$bucketExists = ($LASTEXITCODE -eq 0)
$ErrorActionPreference = $prevPref

if ($bucketExists) {
    Write-Host "[aws-emulator] Bucket S3 ya existe: s3://$Bucket"
} else {
    Write-Host "[aws-emulator] Creando bucket S3: s3://$Bucket..."
    & aws s3api create-bucket --bucket $Bucket --region us-east-1 --endpoint-url $Endpoint | Out-Null
    if ($LASTEXITCODE -ne 0) {
        throw "No se pudo crear el bucket S3 s3://$Bucket."
    }
    Write-Host "[aws-emulator] Bucket S3 creado: s3://$Bucket"
}

if ($MyInvocation.InvocationName -ne ".") {
    Write-Host "[tip] Usa '. .\scripts\init-aws-local.ps1' para mantener las variables AWS_* en tu sesion actual."
}
return
