@echo off
setlocal
cd /d "%~dp0"

call buscar-java.bat || (pause & exit /b 1)
echo Java: %JAVA_HOME%
echo.
call mvnw.cmd test
echo.
echo Cobertura: target\site\jacoco\index.html
pause
