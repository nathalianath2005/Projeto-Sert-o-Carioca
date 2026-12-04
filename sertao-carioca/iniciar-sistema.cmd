@echo off
rem ============================================================
rem  Sertao Carioca - liga o sistema (Spring Boot + telas React)
rem  De dois cliques neste arquivo, ou rode "iniciar-sistema.cmd"
rem  no terminal, dentro da pasta do projeto.
rem ============================================================
setlocal
chcp 65001 >nul
set "MVN_VER=3.9.9"
set "MVN_BASE=%USERPROFILE%\.sertao-maven"
set "MVN_HOME=%MVN_BASE%\apache-maven-%MVN_VER%"

where java >nul 2>nul
if errorlevel 1 goto semjava

if exist "%MVN_HOME%\bin\mvn.cmd" goto rodar
echo.
echo   Baixando o Maven - so acontece na primeira vez...
powershell -NoProfile -ExecutionPolicy Bypass -Command "$ProgressPreference='SilentlyContinue'; [Net.ServicePointManager]::SecurityProtocol='Tls12'; New-Item -ItemType Directory -Force -Path '%MVN_BASE%' | Out-Null; Invoke-WebRequest 'https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/%MVN_VER%/apache-maven-%MVN_VER%-bin.zip' -OutFile '%TEMP%\maven-sertao.zip'; Expand-Archive -Force '%TEMP%\maven-sertao.zip' '%MVN_BASE%'"
if not exist "%MVN_HOME%\bin\mvn.cmd" goto semmaven

:rodar
cd /d "%~dp0backend"
echo.
echo   Ligando o sistema. Na primeira vez o Maven baixa as bibliotecas e demora alguns minutos.
call "%MVN_HOME%\bin\mvn.cmd" -q spring-boot:run
goto fim

:semjava
echo.
echo   Falta instalar o Java 17 ou mais novo.
echo   Baixe em https://adoptium.net  - escolha JDK 17 ou 21, Windows, .msi
echo   Na instalacao, marque "Set JAVA_HOME". Depois feche e abra o terminal de novo.
goto fim

:semmaven
echo.
echo   Nao consegui baixar o Maven. Verifique a internet e tente de novo,
echo   ou abra a pasta "backend" no IntelliJ e rode a classe SertaoCariocaApplication.
goto fim

:fim
echo.
pause
