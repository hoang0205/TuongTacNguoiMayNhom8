param([switch]$MySql)
$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$backendPath = Join-Path $projectRoot 'backend'
$localMaven = Join-Path $projectRoot '.tools/apache-maven-3.9.9/bin/mvn.cmd'
$mavenCommand = if (Test-Path -LiteralPath $localMaven) { $localMaven } else { Join-Path $backendPath 'mvnw.cmd' }
Write-Host "Backend: http://localhost:$(if ($env:SERVER_PORT) { $env:SERVER_PORT } else { '8081' })/api/health"
Write-Host 'Demo account: parent / demo12345 (or DEMO_PASSWORD environment variable)'
Push-Location $backendPath
try {
    $mavenArgs = @("-Dmaven.repo.local=$(Join-Path $projectRoot '.tools/m2')", 'spring-boot:run')
    if ($MySql) { $mavenArgs += '-Dspring-boot.run.profiles=mysql' }
    & $mavenCommand @mavenArgs
    if ($LASTEXITCODE -ne 0) { throw "Backend stopped with exit code $LASTEXITCODE" }
} finally { Pop-Location }
