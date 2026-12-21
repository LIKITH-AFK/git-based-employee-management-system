param(
    [switch]$IncludeTests
)

$ErrorActionPreference = "Stop"

# Prefer JDK 21 directly if available to avoid Oracle javapath wrapper quirks
$jdkJavac = "C:\Program Files\Java\latest\jdk-21\bin\javac.exe"
$javac = if (Test-Path $jdkJavac) { $jdkJavac } else { "javac" }

if (Test-Path "out") {
    Remove-Item -Recurse -Force "out"
}
New-Item -ItemType Directory -Force -Path "out" | Out-Null

$sources = Get-ChildItem -Path "src" -Filter "*.java" -Recurse | ForEach-Object { $_.FullName }
if ($IncludeTests -and (Test-Path "test")) {
    $testSources = Get-ChildItem -Path "test" -Filter "*.java" -Recurse | ForEach-Object { $_.FullName }
    $sources = @($sources) + @($testSources)
}

Write-Host "Compiling $($sources.Count) Java source files..." -ForegroundColor Cyan
& $javac --release 21 -encoding UTF-8 -d "out" $sources

if ($LASTEXITCODE -ne 0) {
    throw "Java compilation failed with exit code $LASTEXITCODE."
}

Write-Host "Build succeeded -> out/" -ForegroundColor Green
