param(
    [string]$AssetId = "asset-1",
    [string]$AssetName = "web-server-01",
    [string]$AssetType = "SERVER"
)

# Uses grpcurl from the PATH, or the winget install location
$grpcurl = (Get-Command grpcurl -ErrorAction SilentlyContinue).Source
if (-not $grpcurl) {
    $grpcurl = Get-ChildItem "$env:LOCALAPPDATA\Microsoft\WinGet\Packages" -Recurse -Filter grpcurl.exe |
        Select-Object -First 1 -ExpandProperty FullName
}

# JSON is sent on stdin (-d @), so there is no quoting problem in PowerShell
@{ assetId = $AssetId; assetName = $AssetName; assetType = $AssetType } | ConvertTo-Json -Compress |
    & $grpcurl -plaintext -import-path contracts -proto scan.proto -d '@' localhost:9090 vulntrack.scan.v1.ScanService/StartScan