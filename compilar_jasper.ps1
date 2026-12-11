$ErrorActionPreference = "Stop"

Write-Host "==================================================" -ForegroundColor Cyan
Write-Host " Extraindo e Compilando Relatorios do JasperServer" -ForegroundColor Cyan
Write-Host "==================================================" -ForegroundColor Cyan

$baseDir = $PSScriptRoot
Set-Location $baseDir

$jarList = Get-ChildItem -Path "WebContent\WEB-INF\lib\*.jar", "src\lib\*.jar" | ForEach-Object { $_.FullName }
$classpath = ($jarList + "build\classes") -join ";"

if (-not (Test-Path "build\classes")) { New-Item -ItemType Directory -Path "build\classes" -Force | Out-Null }

Write-Host "Compilando classe utilitaria CompilarJrxmls..." -ForegroundColor Yellow
javac -encoding ISO-8859-1 -source 1.7 -target 1.7 -cp "$classpath" -d "build\classes" "src\util\CompilarJrxmls.java"

Write-Host "Executando compilacao dos relatorios da pasta /jasper..." -ForegroundColor Yellow
java -cp "$classpath" util.CompilarJrxmls
