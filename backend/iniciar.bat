@echo off
setlocal
rem Inicia el backend de PrestaAula en http://localhost:9050
rem Si MySQL (XAMPP) esta encendido lo usa; si no, usa una base local en la carpeta data
cd /d "%~dp0"

call buscar-java.bat || (pause & exit /b 1)
echo Java: %JAVA_HOME%

netstat -an | findstr /r /c:":9050 .*LISTENING" /c:":9050 .*ESCUCHANDO" >nul && (
    echo.
    echo El puerto 9050 ya esta en uso. Cierra la otra ventana del backend y vuelve a intentar.
    echo.
    pause
    exit /b 1
)

set "PERFIL="
netstat -an | findstr /r /c:":3306 .*LISTENING" /c:":3306 .*ESCUCHANDO" >nul && (
    echo MySQL encendido: se usa la base prestaaula.
) || (
    echo MySQL no esta encendido: se usa la base local de la carpeta data.
    set "PERFIL=-Dspring-boot.run.profiles=h2"
)

echo.
echo La primera vez descarga Maven y las librerias, puede tardar unos minutos.
echo Cuando aparezca "Started PrestaAulaApplication" el backend esta listo.
echo Para detenerlo, cierra esta ventana.
echo.
call mvnw.cmd spring-boot:run %PERFIL%
pause
