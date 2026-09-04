@echo off
setlocal
echo Executando build e deploy do projeto Impre...
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0build.ps1" %*
if %ERRORLEVEL% NEQ 0 (
    echo.
    echo [ERRO] Falha durante o processo de build!
    pause
    exit /b %ERRORLEVEL%
)
echo.
pause
