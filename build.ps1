param(
    [string]$TomcatPath = "C:\Tomcat7",
    [switch]$NoDeploy
)

$ErrorActionPreference = "Stop"

Write-Host "==========================================" -ForegroundColor Cyan
Write-Host "   Compilando Impre (Java 7 / Tomcat 7)   " -ForegroundColor Cyan
Write-Host "==========================================" -ForegroundColor Cyan

$baseDir = $PSScriptRoot
Set-Location $baseDir

$classesDir = Join-Path $baseDir "WebContent\WEB-INF\classes"
$buildClassesDir = Join-Path $baseDir "build\classes"
$srcDir = Join-Path $baseDir "src"
$webContentDir = Join-Path $baseDir "WebContent"
$warFile = Join-Path $baseDir "Impre.war"
$stagingDir = Join-Path $baseDir "build\war_staging"

# 1. Preparar pastas de saida
Write-Host "[1/5] Preparando diretorios de classes..." -ForegroundColor Yellow
if (-not (Test-Path $classesDir)) { New-Item -ItemType Directory -Path $classesDir -Force | Out-Null }
if (-not (Test-Path $buildClassesDir)) { New-Item -ItemType Directory -Path $buildClassesDir -Force | Out-Null }

# 2. Copiar recursos de src (relatorios .jasper, etc.)
Write-Host "[2/5] Copiando recursos de src..." -ForegroundColor Yellow
Get-ChildItem -Path $srcDir -Recurse -File | Where-Object { 
    $_.Extension -ne ".java" -and 
    $_.FullName -notmatch "\\CVS\\" -and 
    $_.FullName -notmatch "\\lib\\" 
} | ForEach-Object {
    $relativePath = $_.FullName.Substring($srcDir.Length + 1)
    
    # Destino 1: WebContent/WEB-INF/classes
    $dest1 = Join-Path $classesDir $relativePath
    $dDir1 = [System.IO.Path]::GetDirectoryName($dest1)
    if (-not (Test-Path $dDir1)) { New-Item -ItemType Directory -Path $dDir1 -Force | Out-Null }
    Copy-Item $_.FullName -Destination $dest1 -Force
    
    # Destino 2: build/classes (compatibilidade com Eclipse)
    $dest2 = Join-Path $buildClassesDir $relativePath
    $dDir2 = [System.IO.Path]::GetDirectoryName($dest2)
    if (-not (Test-Path $dDir2)) { New-Item -ItemType Directory -Path $dDir2 -Force | Out-Null }
    Copy-Item $_.FullName -Destination $dest2 -Force
}

# 3. Compilar arquivos Java
Write-Host "[3/5] Compilando arquivos Java com javac..." -ForegroundColor Yellow
$jarList = Get-ChildItem -Path (Join-Path $webContentDir "WEB-INF\lib\*.jar"), (Join-Path $srcDir "lib\*.jar") | ForEach-Object { $_.FullName }
$classpath = $jarList -join ";"

$javaFiles = Get-ChildItem -Path $srcDir -Recurse -Filter "*.java" | ForEach-Object { $_.FullName }

javac -encoding ISO-8859-1 -source 1.7 -target 1.7 -cp "$classpath" -d "$classesDir" $javaFiles
if ($LASTEXITCODE -ne 0) {
    Write-Host "Erro na compilacao javac!" -ForegroundColor Red
    exit $LASTEXITCODE
}

# Sincroniza classes tambem para build/classes
Copy-Item "$classesDir\*" -Destination $buildClassesDir -Recurse -Force
Write-Host "   Compilacao concluida com sucesso!" -ForegroundColor Green

# 4. Gerar Impre.war
Write-Host "[4/5] Empacotando Impre.war..." -ForegroundColor Yellow
if (Test-Path $stagingDir) { Remove-Item $stagingDir -Recurse -Force }
New-Item -ItemType Directory -Path $stagingDir -Force | Out-Null

Get-ChildItem -Path $webContentDir -Recurse -File | Where-Object { $_.FullName -notmatch "\\CVS\\" } | ForEach-Object {
    $rel = $_.FullName.Substring($webContentDir.Length + 1)
    $target = Join-Path $stagingDir $rel
    $tDir = [System.IO.Path]::GetDirectoryName($target)
    if (-not (Test-Path $tDir)) { New-Item -ItemType Directory -Path $tDir -Force | Out-Null }
    Copy-Item $_.FullName -Destination $target -Force
}

jar -cf "$warFile" -C "$stagingDir" .
if (Test-Path $stagingDir) { Remove-Item $stagingDir -Recurse -Force }
Write-Host "   Impre.war gerado com sucesso! ($([Math]::Round(((Get-Item $warFile).Length / 1MB), 2)) MB)" -ForegroundColor Green

# 5. Deploy no Tomcat
if (-not $NoDeploy) {
    Write-Host "[5/5] Realizando Deploy no Tomcat ($TomcatPath)..." -ForegroundColor Yellow
    $webappsDir = Join-Path $TomcatPath "webapps"
    if (Test-Path $webappsDir) {
        $destWar = Join-Path $webappsDir "Impre.war"
        Copy-Item -Path "$warFile" -Destination "$destWar" -Force
        Write-Host "   Copiado com sucesso para: $destWar" -ForegroundColor Green
        
        # Se ja existir pasta descompactada no Tomcat, atualiza as classes e relatorios direto para hot-reload
        $tomcatExplodedClasses = Join-Path $webappsDir "Impre\WEB-INF\classes"
        if (Test-Path $tomcatExplodedClasses) {
            Copy-Item -Path "$classesDir\*" -Destination "$tomcatExplodedClasses" -Recurse -Force
            Copy-Item -Path (Join-Path $webContentDir "WEB-INF\web.xml") -Destination (Join-Path $webappsDir "Impre\WEB-INF\web.xml") -Force
            Write-Host "   Classes e web.xml sincronizados na pasta descompactada do Tomcat!" -ForegroundColor Green
        }
        
        $localJasper = Join-Path $webContentDir "jasper"
        $tomcatExplodedJasper = Join-Path $webappsDir "Impre\jasper"
        if (Test-Path $localJasper) {
            if (-not (Test-Path $tomcatExplodedJasper)) { New-Item -ItemType Directory -Path $tomcatExplodedJasper -Force | Out-Null }
            Copy-Item -Path "$localJasper\*" -Destination "$tomcatExplodedJasper" -Recurse -Force
            Write-Host "   Relatorios /jasper sincronizados no Tomcat!" -ForegroundColor Green
        }
        
        Write-Host ""
        Write-Host ">> DEPLOY CONCLUIDO! O Tomcat ira recarregar a aplicacao automaticamente." -ForegroundColor Cyan
        Write-Host ">> URL base: http://localhost:8080/Impre/" -ForegroundColor Cyan
    } else {
        Write-Host "   Aviso: Pasta $webappsDir nao encontrada. O arquivo Impre.war foi gerado na raiz do projeto." -ForegroundColor Yellow
    }
}

Write-Host "==========================================" -ForegroundColor Cyan
Write-Host "              PROCESSO FINALIZADO         " -ForegroundColor Cyan
Write-Host "==========================================" -ForegroundColor Cyan
