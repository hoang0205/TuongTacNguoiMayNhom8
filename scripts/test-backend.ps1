$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$localMaven = Join-Path $projectRoot '.tools/apache-maven-3.9.9/bin/mvn.cmd'
$backendPath = Join-Path $projectRoot 'backend'
$mavenCommand = if (Test-Path -LiteralPath $localMaven) { $localMaven } else { Join-Path $backendPath 'mvnw.cmd' }
Push-Location $backendPath
try {
    & $mavenCommand "-Dmaven.repo.local=$(Join-Path $projectRoot '.tools/m2')" test
    if ($LASTEXITCODE -ne 0) { throw 'Backend tests failed.' }
} finally { Pop-Location }
