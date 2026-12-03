param([string]$Gateway = "http://localhost:8081")

$name = "demo-" + (Get-Date -Format "HHmmss")

Write-Host "1. Creating asset: $name"
$asset = Invoke-RestMethod -Method Post `
    -Uri "$Gateway/api/v1/assets" `
    -ContentType "application/json" `
    -Body (@{
        name = $name
        type = "SERVER"
        address = "10.0.0.77"
    } | ConvertTo-Json -Compress)

$asset | Format-List

Write-Host "2. Starting scan"
$scan = Invoke-RestMethod -Method Post `
    -Uri "$Gateway/api/v1/assets/$($asset.id)/scans"

$scan | Format-List

Write-Host "3. Waiting for scan import"
Start-Sleep -Seconds 6

Write-Host "4. Listing vulnerabilities"
Invoke-RestMethod `
    -Uri "$Gateway/api/v1/vulnerabilities?assetId=$($asset.id)" |
    Format-Table cveId, severity, status, ticketStatus

Write-Host "DEMO COMPLETED"
