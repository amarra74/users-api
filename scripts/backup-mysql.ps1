param(
    [string]$Container = "users-mysql",
    [string]$Database = "test",
    [string]$User = "root",
    [string]$Password = "root",
    [string]$OutputDir = "backups/mysql"
)

New-Item -ItemType Directory -Force -Path $OutputDir | Out-Null
$timestamp = Get-Date -Format "yyyyMMdd-HHmmss"
$outputFile = Join-Path $OutputDir "mysql-$Database-$timestamp.sql"

Write-Host "Creo backup MySQL: $outputFile"
docker exec $Container sh -c "mysqldump -u$User -p$Password --databases $Database --single-transaction --routines --triggers" > $outputFile

Write-Host "Backup completato: $outputFile"
