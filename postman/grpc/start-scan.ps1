param(
    [string]$AssetId = "asset-1",
    [string]$AssetName = "web-server-01",
    [string]$AssetType = "SERVER"
)

$ErrorActionPreference = "Stop"

# Detect Docker Compose network
$network = docker network ls --format "{{.Name}}" |
    Where-Object { $_ -like "*_vulntrack-net" } |
    Select-Object -First 1

if (-not $network) {
    throw "Reseau Docker vulntrack-net introuvable."
}

# Verify proto contract
$proto = Join-Path $PWD "contracts\scan.proto"

if (-not (Test-Path $proto)) {
    throw "Contrat introuvable : $proto"
}

# Build request payload
$payload = @{
    assetId   = $AssetId
    assetName = $AssetName
    assetType = $AssetType
} | ConvertTo-Json -Compress

Write-Host "===== START SCAN VIA DOCKER GRPCURL ====="
Write-Host "Network : $network"
Write-Host "AssetId : $AssetId"

# Execute grpcurl inside Docker network
$payload | docker run --rm -i `
    --network $network `
    --mount "type=bind,source=$($PWD.Path),target=/workspace,readonly" `
    --workdir /workspace `
    fullstorydev/grpcurl `
    -plaintext `
    -import-path /workspace/contracts `
    -proto scan.proto `
    -d '@' `
    scan-service:9090 `
    vulntrack.scan.v1.ScanService/StartScan

if ($LASTEXITCODE -ne 0) {
    throw "Echec de StartScan (code $LASTEXITCODE)."
}
