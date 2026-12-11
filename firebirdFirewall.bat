@echo off
setlocal EnableExtensions DisableDelayedExpansion

rem Porta TCP padrao do Firebird. Altere se o servidor usar outra porta.
set "PORTA=3050"
set "REGRA=LojasBB.Firebird.BloqueioEntrada.TCP.%PORTA%"
set "NETSH=%SystemRoot%\System32\netsh.exe"

rem Verifica elevacao sem depender do servico de compartilhamento de arquivos.
"%SystemRoot%\System32\fltmc.exe" >nul 2>&1
if errorlevel 1 (
    echo [ERRO] Execute este arquivo como administrador no servidor do Firebird.
    echo Clique com o botao direito e escolha "Executar como administrador".
    pause
    exit /b 1
)

:menu
echo.
echo ============================================================
echo  FIREBIRD - FIREWALL DO WINDOWS - TCP %PORTA%
echo ============================================================
echo  1 - Bloquear conexoes de entrada
echo  2 - Desbloquear - remover somente a regra deste script
echo  3 - Consultar regra e estado do Firewall
echo  0 - Sair
echo.
echo Bloquear afeta outros computadores, inclusive os da rede local.
echo Desbloquear retoma as permissoes anteriores do Firewall.
echo A regra depende do Firewall habilitado no perfil de rede usado.
echo.
"%SystemRoot%\System32\choice.exe" /c 1230 /n /m "Escolha [1,2,3,0]: "
if errorlevel 255 goto erroMenu
if errorlevel 4 exit /b 0
if errorlevel 3 goto consultar
if errorlevel 2 goto desbloquear
if errorlevel 1 goto bloquear
exit /b 0

:bloquear
rem Atualiza a propria regra, se existir, para nao criar duplicatas.
"%NETSH%" advfirewall firewall set rule name="%REGRA%" dir=in new action=block enable=yes protocol=TCP localport=%PORTA% remoteip=any localip=any profile=any >nul 2>&1
if not errorlevel 1 goto bloqueado

"%NETSH%" advfirewall firewall add rule name="%REGRA%" dir=in action=block enable=yes protocol=TCP localport=%PORTA% remoteip=any localip=any profile=any
if errorlevel 1 goto erro

:bloqueado
echo.
echo [OK] Regra de bloqueio de entrada TCP %PORTA% ativada.
echo O bloqueio inclui todos os IPs remotos e todos os perfis de rede.
echo Confira abaixo se o Firewall esta habilitado nos perfis usados:
"%NETSH%" advfirewall show allprofiles state
if errorlevel 1 goto erro
goto voltar

:desbloquear
rem Nunca cria permissao geral nem remove regras de outros programas.
"%NETSH%" advfirewall firewall delete rule name="%REGRA%" dir=in protocol=TCP localport=%PORTA%
if errorlevel 1 goto erroDesbloquear
echo.
echo [OK] Regra de bloqueio deste script removida.
echo O acesso volta a depender das outras regras do Firewall.
goto voltar

:consultar
echo.
echo Regra administrada por este arquivo: %REGRA%
"%NETSH%" advfirewall firewall show rule name="%REGRA%" verbose
echo.
echo Estado do Firewall nos perfis de rede:
"%NETSH%" advfirewall show allprofiles state
if errorlevel 1 goto erro
goto voltar

:erroDesbloquear
echo.
echo [AVISO] Nao foi possivel remover a regra. Confira a mensagem acima.
echo Se nenhuma regra foi encontrada, nao ha bloqueio deste script para remover.
goto voltar

:erro
echo.
echo [ERRO] A operacao nao foi concluida. Confira a mensagem do Windows acima.
goto voltar

:erroMenu
echo.
echo [ERRO] Nao foi possivel ler a opcao do menu.
pause
exit /b 1

:voltar
echo.
pause
goto menu
