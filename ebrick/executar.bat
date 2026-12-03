@echo off
rem Compila e inicia o sistema. Depois abra http://localhost:7777 no navegador.
chcp 65001 >nul
cd /d "%~dp0"

where javac >nul 2>nul
if errorlevel 1 (
    echo Java JDK 17 ou superior nao encontrado. Instale o JDK e tente de novo.
    pause
    exit /b 1
)

echo Compilando...
if exist bin rmdir /s /q bin
javac -encoding UTF-8 -cp "lib\*" -sourcepath src -d bin src\br\edu\unoesc\ebrick\main\Main.java
if errorlevel 1 (
    echo Falha ao compilar.
    pause
    exit /b 1
)

java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp "bin;lib\*" br.edu.unoesc.ebrick.main.Main
pause
