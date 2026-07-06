param(
    [Parameter(Mandatory=$true)]
    [string]$InputFile,
    [string]$Container = "users-mongo",
    [string]$Database = "users_api_audit"
)

if (!(Test-Path $InputFile)) {
    throw "File non trovato: $InputFile"
}

Write-Host "Ripristino MongoDB da: $InputFile"
Get-Content -Encoding Byte -ReadCount 0 $InputFile | docker exec -i $Container sh -c "mongorestore --archive --gzip --drop --nsInclude '$Database.*'"
Write-Host "Restore MongoDB completato"
