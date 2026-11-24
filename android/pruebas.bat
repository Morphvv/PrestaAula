@echo off
setlocal
rem Corre las pruebas de la app. No necesitan el backend ni un emulador.
cd /d "%~dp0"

call buscar-java.bat || (pause & exit /b 1)
echo Java: %JAVA_HOME%
echo.
call gradlew.bat testDebugUnitTest
echo.
echo Informe: app\build\reports\tests\testDebugUnitTest\index.html
pause
