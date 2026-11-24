@echo off
rem Busca un Java entre 17 y 25 y lo deja en JAVA_HOME.
rem Primero el que trae Android Studio, porque esta probado con el proyecto.
rem Despues JAVA_HOME, las carpetas de instalacion tipicas y el PATH.
for %%D in ("%ProgramFiles%\Android\Android Studio\jbr" "%LOCALAPPDATA%\Programs\Android Studio\jbr" "%ProgramFiles%\Android\Android Studio\jre") do (
    call :probar "%%~D" && exit /b 0
)
if defined JAVA_HOME call :probar "%JAVA_HOME%" && exit /b 0
for /d %%D in ("%ProgramFiles%\Java\jdk*" "%ProgramFiles%\Eclipse Adoptium\jdk*" "%ProgramFiles%\Microsoft\jdk*" "%ProgramFiles%\Zulu\zulu*" "%ProgramFiles%\Amazon Corretto\jdk*") do (
    call :probar "%%~D" && exit /b 0
)
for /f "delims=" %%J in ('where java 2^>nul') do (
    call :probar "%%~dpJ.." && exit /b 0
)
echo.
echo No se encontro Java entre 17 y 25.
echo Instala el JDK 21 desde https://adoptium.net o Android Studio, y vuelve a intentar.
echo.
exit /b 1

rem Acepta la carpeta solo si tiene bin\java.exe y la version esta entre 17 y 25
:probar
if not exist "%~1\bin\java.exe" exit /b 1
"%~1\bin\java.exe" -version 2>&1 | findstr /r /c:"version \"1[7-9]" /c:"version \"2[0-5]" >nul || exit /b 1
for %%P in ("%~1") do set "JAVA_HOME=%%~fP"
exit /b 0
