@echo off
setlocal
cd /d "%~dp0"

call buscar-java.bat || (pause & exit /b 1)
echo Java: %JAVA_HOME%
echo.
call gradlew.bat testDebugUnitTest coberturaPruebas
echo.
echo Informe de pruebas:   app\build\reports\tests\testDebugUnitTest\index.html
echo Informe de cobertura: app\build\reports\jacoco\coberturaPruebas\html\index.html
start "" "app\build\reports\jacoco\coberturaPruebas\html\index.html"
pause
