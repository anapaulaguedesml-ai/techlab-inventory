@echo off
REM ==============================================================
REM  TechLab Inventory & Service Desk - compilar e executar (Windows)
REM  Uso: no terminal do VS Code, digite  .\executar.bat
REM ==============================================================
chcp 65001 > nul
cd /d "%~dp0"

set DRIVER=lib\sqlite-jdbc.jar
set DRIVER_URL=https://repo1.maven.org/maven2/org/xerial/sqlite-jdbc/3.46.1.3/sqlite-jdbc-3.46.1.3.jar

if not exist lib mkdir lib
if not exist %DRIVER% (
    echo Baixando o driver do SQLite ^(somente na primeira vez^)...
    curl -f -L -s -o %DRIVER% %DRIVER_URL%
    if errorlevel 1 (
        echo AVISO: nao foi possivel baixar o driver. O sistema vai usar arquivos CSV.
        if exist %DRIVER% del %DRIVER%
    )
)

echo Compilando...
if exist out rmdir /s /q out
javac -encoding UTF-8 -d out -sourcepath src src\techlab\Main.java
if errorlevel 1 (
    echo.
    echo ERRO na compilacao. Verifique as mensagens acima.
    pause
    exit /b 1
)

java -Dstdout.encoding=UTF-8 -cp "out;%DRIVER%" techlab.Main
