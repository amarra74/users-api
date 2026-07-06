param(
    [string]$Container = "users-mongo",
    [string]$Database = "users_api_audit",
    [string]$OutputDir = "backups/mongo"
)

New-Item -ItemType Directory -Force -Path $OutputDir | Out-Null
$timestamp = Get-Date -Format "yyyyMMdd-HHmmss"
$outputFile = Join-Path $OutputDir "mongo-$Database-$timestamp.archive.gz"

Write-Host "Creo backup MongoDB: $outputFile"
docker exec $Container sh -c "mongodump --db $Database --archive --gzip" > $outputFile

Write-Host "Backup completato: $outputFile"
