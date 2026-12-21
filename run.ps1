param(
    [int]$Port = 8080
)

$ErrorActionPreference = "Stop"

$jdkJava = "C:\Program Files\Java\latest\jdk-21\bin\java.exe"
$java = if (Test-Path $jdkJava) { $jdkJava } else { "java" }

if (-not (Test-Path "out")) {
    & "$PSScriptRoot\build.ps1"
}

Write-Host "Starting Employee Management System on http://localhost:$Port ..." -ForegroundColor Cyan
& $java -cp "out" com.ems.App --port $Port
