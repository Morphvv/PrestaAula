@echo off
setlocal
cd /d "%~dp0"

call buscar-java.bat || (pause & exit /b 1)
echo Java: %JAVA_HOME%
echo.
call gradlew.bat assembleRelease || (pause & exit /b 1)
if not exist "..\apk" mkdir "..\apk"
copy /y "app\build\outputs\apk\release\app-release.apk" "..\apk\PrestaAula.apk" >nul
echo.
echo APK firmado: apk\PrestaAula.apk
echo.
"%JAVA_HOME%\bin\keytool.exe" -printcert -jarfile "..\apk\PrestaAula.apk"
pause
