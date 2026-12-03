# Loads the variables of .env into the current PowerShell session.
# mvnw spring-boot:run does not read .env (only Docker Compose does).
Get-Content .env | ForEach-Object {
    if ($_ -match '^\s*([^#=\s][^=]*)=(.*)$') {
        Set-Item -Path "Env:$($Matches[1].Trim())" -Value $Matches[2].Trim()
    }
}