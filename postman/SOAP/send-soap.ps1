param(
    [string]$Endpoint = "http://localhost:8085/ws",
    [string]$VulnerabilityId = "vuln-demo-001",
    [string]$Title = "Critical flaw on web-server-01",
    [ValidateSet("HIGH", "CRITICAL")]
    [string]$Severity = "CRITICAL",
    [string]$AssetName = "web-server-01"
)

$ErrorActionPreference = "Stop"

function Invoke-SoapRequest {
    param([string]$Body)

    $response = Invoke-WebRequest `
        -Uri $Endpoint `
        -Method Post `
        -ContentType "text/xml; charset=utf-8" `
        -Body $Body `
        -UseBasicParsing

    return [xml]$response.Content
}

$createBody = @"
<?xml version="1.0" encoding="UTF-8"?>
<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/"
                  xmlns:t="http://vulntrack.tn/ticketing">
  <soapenv:Header/>
  <soapenv:Body>
    <t:CreateTicketRequest>
      <t:vulnerabilityId>$([System.Security.SecurityElement]::Escape($VulnerabilityId))</t:vulnerabilityId>
      <t:title>$([System.Security.SecurityElement]::Escape($Title))</t:title>
      <t:severity>$Severity</t:severity>
      <t:assetName>$([System.Security.SecurityElement]::Escape($AssetName))</t:assetName>
    </t:CreateTicketRequest>
  </soapenv:Body>
</soapenv:Envelope>
"@

Write-Host "`n===== 1. CREATE SOAP TICKET =====" -ForegroundColor Cyan

$createResponse = Invoke-SoapRequest -Body $createBody
$ticketId = $createResponse.SelectSingleNode(
    "//*[local-name()='CreateTicketResponse']/*[local-name()='ticketId']"
).InnerText

if ([string]::IsNullOrWhiteSpace($ticketId)) {
    throw "TicketId absent dans la reponse SOAP."
}

$createResponse.OuterXml | Write-Output
Write-Host "Ticket ID : $ticketId" -ForegroundColor Green

$getBody = @"
<?xml version="1.0" encoding="UTF-8"?>
<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/"
                  xmlns:t="http://vulntrack.tn/ticketing">
  <soapenv:Header/>
  <soapenv:Body>
    <t:GetTicketStatusRequest>
      <t:ticketId>$([System.Security.SecurityElement]::Escape($ticketId))</t:ticketId>
    </t:GetTicketStatusRequest>
  </soapenv:Body>
</soapenv:Envelope>
"@

Write-Host "`n===== 2. GET TICKET STATUS =====" -ForegroundColor Cyan

$statusResponse = Invoke-SoapRequest -Body $getBody
$statusResponse.OuterXml | Write-Output

Write-Host "`nSOAP DEMO COMPLETED" -ForegroundColor Green
