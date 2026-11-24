@echo off
rem Conecta un celular por USB al backend del PC, sin depender de la red de la universidad.
rem Requiere la depuracion USB activada en el celular.
setlocal
set "ADB=%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe"
if not exist "%ADB%" set "ADB=adb"
"%ADB%" reverse tcp:9050 tcp:9050 && (
    echo Listo: el celular ya puede usar el backend del PC.
) || (
    echo No se pudo conectar. Revisa el cable y que la depuracion USB este activada.
)
pause
