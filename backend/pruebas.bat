@echo off
setlocal
rem Corre las pruebas del backend. Usan una base en memoria, no necesitan MySQL.
cd /d "%~dp0"

call buscar-java.bat || (pause & exit /b 1)
echo Java: %JAVA_HOME%
echo.
call mvnw.cmd test
echo.
echo Cobertura: target\site\jacoco\index.html
pause
