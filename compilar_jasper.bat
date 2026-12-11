@echo off
setlocal
echo Iniciando extracao e compilacao dos relatorios do JasperServer...
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0compilar_jasper.ps1" %*
if %ERRORLEVEL% NEQ 0 (
    echo.
    echo [ERRO] Falha durante o processo de compilacao dos relatorios!
    pause
    exit /b %ERRORLEVEL%
)
echo.
pause
