param(
    [Parameter(Mandatory=$true)]
    [string]$InputFile,
    [string]$Container = "users-mysql",
    [string]$User = "root",
    [string]$Password = "root"
)

if (!(Test-Path $InputFile)) {
    throw "File non trovato: $InputFile"
}

Write-Host "Ripristino MySQL da: $InputFile"
Get-Content $InputFile | docker exec -i $Container sh -c "mysql -u$User -p$Password"
Write-Host "Restore MySQL completato"
